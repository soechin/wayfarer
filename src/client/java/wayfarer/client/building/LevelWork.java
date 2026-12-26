package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Ready;
import wayfarer.client.placing.Placing;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.road.OffLeaves;
import wayfarer.client.road.RoadAim;
import wayfarer.client.road.RoadBlocks;
import wayfarer.client.road.RoadMaking;
import wayfarer.client.road.Torches;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.DigOrder;
import wayfarer.core.building.DugItems;
import wayfarer.core.building.Hold;
import wayfarer.core.building.LevelReport;
import wayfarer.core.building.LevelRules;
import wayfarer.core.building.Stop;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.NaturalBlocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Making the ground of an area flat: besides digging, the player fills the holes, puts up torches, and digs a way up into a hill that is too high. Client
 * thread only.
 */
final class LevelWork extends DigWork {
	/** Design choice: what is too high after two roads in vain is not tried with a third one. Cost: that could have led to another part of it. */
	private static final int MAX_ROADS = 2;

	private final Terrain terrain;
	private final Torches torches;
	/** What there was to do at the last look. */
	private Terrain.Todo todo;
	/** How high the ground reaches that is still to be dug, for each column. */
	private final Map<Pos, Integer> tops = new HashMap<>();
	private int failedRoads;
	/** How many blocks there were to dig when the player began to make a road through them, or -1. */
	private int beforeRoad = -1;
	private int dug;
	private int placed;
	private final Set<String> with = new LinkedHashSet<>();

	/** @param lying as for {@link DigWork} */
	LevelWork(LocalPlayer player, Terrain terrain, Set<Integer> lying) {
		super(player, terrain, ErrorCode.NOT_LEVELED, lying);
		this.terrain = terrain;
		// Higher up, one would stand on a block that is dug next.
		torches = new Torches(player, terrain::isOnTheFloor);
		left = lookAgain();
	}

	@Override
	public String doing() {
		return "leveling the ground at " + terrain.box().text();
	}

	@Override
	public Phrase title() {
		return HudText.LEVELING_GROUND.of();
	}

	@Override
	int done() {
		return dug + placed;
	}

	@Override
	void interrupt(Interruption why) {
		super.interrupt(why);
		roadEnded();
	}

	@Override
	int lookAgain() {
		todo = terrain.look();
		return todo.size();
	}

	@Override
	Grid blocks(Grid around) {
		return new OffLeaves(player, around);
	}

	/**
	 * What can be done now: the highest layers of what is still to be done, unless it was found to be out of reach. Leaves come after everything else, because
	 * by then many of them have gone by themselves. Measured at 15 places in natural forests: digging leaves took 41 % of the time when that was done on the
	 * way, and 29 % when it is done last.
	 */
	@Override
	List<Task> tasks() {
		Stream<Task> fill = carriesBlocks() ? todo.fill().stream().map(pos -> Task.placing(pos, "")) : Stream.empty();
		List<Task> open = open(Stream.concat(todo.dig().stream().map(Task::digging), fill)).toList();
		List<Task> firm = open.stream().filter(task -> !terrain.isLeaves(task.pos())).toList();
		List<Task> first = firm.isEmpty() ? open : firm;
		tops.clear();
		first.stream().filter(task -> task.digs() && isGround(task.pos())).forEach(task -> tops.merge(column(task.pos()), task.pos().y(), Math::max));
		int highest = first.stream().mapToInt(task -> task.pos().y()).max().orElse(0);
		return first.stream().filter(task -> task.pos().y() >= DigOrder.lowestWith(highest)).toList();
	}

	/** Whether the block is of a hill, not of what grows on it. */
	private boolean isGround(Pos pos) {
		return !terrain.isOfTree(pos) && !terrain.isPlant(pos);
	}

	private static Pos column(Pos pos) {
		return new Pos(pos.x(), 0, pos.z());
	}

	@Override
	boolean mayFrom(int feet, int higher, Task task) {
		Pos pos = task.pos();
		if (!task.digs()) return true;
		return pos.y() >= DigOrder.lowestFrom(feet) && (!isGround(pos) || !DigOrder.isTooHigh(feet + higher, tops.getOrDefault(column(pos), pos.y())));
	}

	/** Whether the player has anything to fill holes with. */
	private boolean carriesBlocks() {
		return FloorBlocks.ALL.stream().anyMatch(id -> Carried.count(player, Carried.item(id)) > 0);
	}

	/** Without the plants on what is dug, because they come off with it, unless there is nothing else to do. */
	@Override
	Reachable reachable(List<Task> tasks) {
		List<Task> others = tasks.stream().filter(task -> !(todo.dig().contains(task.pos().down(1)) && todo.dig().contains(task.pos()) && terrain.isPlant(task.pos()))).toList();
		return super.reachable(others.isEmpty() ? tasks : others);
	}

	@Override
	boolean begin(Look look, Task task) {
		return task.digs() ? dig(look, task.pos()) : fill(look, task.pos());
	}

	private boolean dig(Look look, Pos pos) {
		if (!moving.isUpright()) return true;
		BlockPos at = BlockSurroundings.at(pos);
		BlockState state = player.level().getBlockState(at);
		String carries = NaturalDigging.carries(player, at, NaturalDigging::isNatural);
		if (carries != null) {
			attempts.giveUp(pos, carries);
			return false;
		}
		if (!hasRoomFor(state)) return true;
		if (!progress.hasTimeFor(Tools.ticks(player, state, at).orElse(0) + helpers.ticks())) return true;
		return begin(look, pos, NaturalDigging.ready(player, at, NaturalDigging::isNatural), () -> dug++);
	}

	/** Whether what such a block drops still fits into the inventory; otherwise nothing more is dug. */
	private boolean hasRoomFor(BlockState state) {
		Optional<String> item = DugItems.of(BlockSurroundings.id(state));
		boolean room = item.isPresent() ? gathering.hasRoom(item.get()) : gathering.hasRoomForAny();
		if (!room) stop = Stop.INVENTORY_FULL;
		return room;
	}

	private boolean fill(Look look, Pos pos) {
		BlockPos at = BlockSurroundings.at(pos);
		if (player.getBoundingBox().intersects(new AABB(at))) return false;
		if (terrain.isOccupied(pos)) {
			if (!progress.postpone(pos)) attempts.giveUp(pos, LevelRules.inTheWay());
			return false;
		}
		Optional<String> block = RoadBlocks.at(player, look.blocks, pos);
		if (block.isEmpty()) return false;
		return begin(look, pos, Placing.ready(player, at, new WantedBlock(block.get(), Map.of())), () -> {
			placed++;
			with.add(block.get());
		});
	}

	@Override
	void worked() {
		super.worked();
		failedRoads = 0;
	}

	/** Puts up a torch if the place needs one. */
	@Override
	boolean doBesides(Look look) {
		Ready torch = helpers.hold(look.place) ? null : torches.ready(look.place);
		if (torch == null) return false;
		doing.begin(torch, torches::ended);
		return true;
	}

	@Override
	boolean goOn(Look look, List<Task> tasks, Reachable reachable) {
		// What is behind leaves can be in reach now that some of them are gone.
		if (isWorthAnotherTry() && tasks.stream().allMatch(task -> terrain.isLeaves(task.pos()))) return tryAgain();
		if (go(look, reachable, 0) || moving.clear(look, _ -> false) || waits() || road(look, tasks) || go(look, reachable, helpers.growth())) return true;
		// What is below can be in reach although the highest layers are not, and what is dug there can open a way to these.
		if (leave(tasks) || tryAgain()) return true;
		if (!carriesBlocks() && todo.fill().stream().anyMatch(this::isOpen)) {
			// Among what lies around there can be blocks for the holes.
			if (gather(look)) return true;
			stop = Stop.NO_BLOCKS;
		}
		end();
		return false;
	}

	@Override
	boolean tryAgain() {
		if (!super.tryAgain()) return false;
		failedRoads = 0;
		return true;
	}

	/** Whether something is in the way that may go away. */
	private boolean waits() {
		return todo.fill().stream().anyMatch(place -> isOpen(place) && !progress.isDue(place));
	}

	/** Begins to dig a way up into the ground that is too high, inside of what gets free; answers whether there is something to try. */
	private boolean road(Look look, List<Task> tasks) {
		if (failedRoads == MAX_ROADS) return false;
		Pos high = tasks.stream().filter(Task::digs).map(Task::pos).filter(this::isGround)
			.min(Comparator.comparingDouble(look.place::distance)).orElse(null);
		if (high == null) return false;
		BlockState ground = terrain.state(high);
		if (!hasRoomFor(ground)) return true;
		while (todo.dig().contains(high.up(1))) high = high.up(1);
		// On top of it, or, below a ceiling, with the head in its place.
		Pos target = terrain.isPlant(high.up(1)) ? high.up(1) : high.down(1);
		beforeRoad = todo.dig().size();
		RoadAim aim = new RoadAim("level_ground", false, this::mayRoad, place -> !terrain.frees(place), torches,
			() -> !progress.hasTimeFor(0) || !hasRoomFor(ground) || hasRoadLedFarEnough());
		doing.begin(RoadMaking.toward(player, target, aim), result -> {
			// One that has not led to anything to do was in vain, too.
			boolean gone = roadEnded();
			if (!result.ok() || !gone) failedRoads++;
			else hasChanged();
		});
		return true;
	}

	/** Whether a road may be dug through such a block. */
	private boolean mayRoad(BlockState state) {
		return NaturalDigging.isNatural(state) && NaturalDigging.outcome(player, state) == ToolChoice.Outcome.DROPS
			&& !NaturalBlocks.LOGS.contains(BlockSurroundings.id(state));
	}

	/** Whether there is something to do from where the player is by now. */
	private boolean hasRoadLedFarEnough() {
		lookAgain();
		Look look = look();
		return inOrder(look, reachable(tasks()), look.place, 0).findAny().isPresent();
	}

	/** Counts what a road has dug, if there was one; answers whether that is anything. */
	private boolean roadEnded() {
		int gone = beforeRoad < 0 ? 0 : Math.max(0, beforeRoad - terrain.look().dig().size());
		beforeRoad = -1;
		dug += gone;
		return gone > 0;
	}

	@Override
	ToolResult report() {
		return report(look()).told(stop, new LevelReport.Scene(BlockSurroundings.text(player.blockPosition()), terrain.above(), torches.placed(), gathering.got(), gathering.lying()));
	}

	@Override
	ToolResult addTo(ToolResult error) {
		return report(null).addTo(error);
	}

	/** @param look for the reasons, or null when nobody can look around any more */
	private LevelReport report(Look look) {
		tellWhatLies();
		lookAgain();
		List<BlockLines.Block> all = new ArrayList<>();
		Map<Boolean, List<Pos>> dig = todo.dig().stream().filter(pos -> !helpers.has(pos)).collect(Collectors.partitioningBy(terrain::isLeaves));
		dig.get(false).forEach(pos -> all.add(new BlockLines.Block(pos, terrain.there(pos), why(pos, true, look))));
		todo.fill().forEach(pos -> all.add(new BlockLines.Block(pos, "floor", why(pos, false, look))));
		todo.stay().stream().filter(block -> !helpers.has(block.pos())).forEach(all::add);
		// The next step is that for the first one, and for leaves there is hardly any.
		dig.get(true).forEach(pos -> all.add(new BlockLines.Block(pos, terrain.there(pos), why(pos, true, look))));
		return new LevelReport(dug, placed, List.copyOf(with), all, helpers.told());
	}

	/** What keeps the place as it is, or null when it was not its turn yet. */
	private String why(Pos place, boolean digs, Look look) {
		return why(place, look, LevelRules.lastWayOut(), pos -> {
			if (terrain.goesByItself(pos)) return LevelRules.leaves();
			String fluid = digs ? null : terrain.fluidOn(pos);
			if (fluid != null) return LevelRules.below(fluid);
			return digs || Hold.touches(pos, terrain::isSolid) ? LevelRules.outOfReach(helpers.most()) : LevelRules.touchesNothing();
		});
	}
}
