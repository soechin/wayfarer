package wayfarer.client.building;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.placing.Placing;
import wayfarer.client.road.Access;
import wayfarer.client.road.Gathering;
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
import wayfarer.core.building.DugItems;
import wayfarer.core.building.Hold;
import wayfarer.core.building.LevelReport;
import wayfarer.core.building.LevelRules;
import wayfarer.core.building.Stop;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.observe.Box;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Attempts;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.NaturalBlocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Making the ground of an area flat. Like building, it is made of small things: again and again the player digs or places one block, walks to where they get
 * at more, digs a way up into a hill, steps up on a helper block, puts up a torch or picks something up, and then looks at the world as it is by then.
 */
final class LevelWork implements Action {
	/** Design choice: so many of the next blocks are marked on the screen. Cost: with more, one would not see what the player is about to do. */
	private static final int MARKED = 4;
	/** Design choice: what is too high after two roads in vain is not tried with a third one. Cost: that could have led to another part of it. */
	private static final int MAX_ROADS = 2;

	private final LocalPlayer player;
	private final Terrain terrain;
	private final WorkProgress progress = new WorkProgress();
	private final Attempts attempts = new Attempts();
	private final Helpers helpers;
	private final Stands stands;
	private final SmallThings doing = new SmallThings();
	private final Moving moving;
	private final Gathering gathering;
	private final Set<Integer> lying;
	private final Access access;
	private final Torches torches;
	/** The blocks that are dug next. */
	private List<Pos> next = List.of();
	/** Why no further block is begun, or null. */
	private Stop stop;
	/** Whether nothing more can be done, so that only what is there for the work is still to be taken away, and what lies around to be picked up. */
	private boolean over;
	/** What the player got at from nowhere, until something else is done. */
	private final Set<Pos> outOfReach = new HashSet<>();
	/** What the player gets away over, so that it stays. */
	private final Set<Pos> steps = new HashSet<>();
	/** Whether something was done since that was looked at. */
	private boolean changed;
	/** How high the ground reaches that is still to be dug, for each column. */
	private final Map<Pos, Integer> tops = new HashMap<>();
	private int failedRoads;
	/** How many blocks there were to dig when the player began to make a road through them, or -1. */
	private int beforeRoad = -1;
	private boolean arrived;
	private int dug;
	private int placed;
	private final Set<String> with = new LinkedHashSet<>();
	/** How many blocks were still to be dug and placed at the last look. */
	private int left;

	/** @param lying the numbers of the items that an earlier call has left there, see {@link Gathering#leaveOthers}; at the end it is those that this one leaves */
	LevelWork(LocalPlayer player, Terrain terrain, Set<Integer> lying) {
		this.player = player;
		this.terrain = terrain;
		helpers = new Helpers(player, terrain);
		stands = new Stands(player, helpers);
		moving = new Moving(player, doing, helpers, stands, progress);
		Box box = terrain.box();
		gathering = new Gathering(player, _ -> true, List.of(new Pos(box.x1(), box.y1(), box.z1()), new Pos(box.x2(), box.y2(), box.z2())));
		gathering.leaveOthers(lying);
		this.lying = lying;
		access = new Access(player, _ -> false);
		// Higher up, one would stand on a block that is dug next.
		torches = new Torches(player, terrain::isOnTheFloor);
		left = terrain.look().size();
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
	public Way way() {
		return doing.running() == null ? null : doing.running().way();
	}

	@Override
	public String howFar() {
		return dug + placed + "/" + (dug + placed + left);
	}

	@Override
	public Work work() {
		Work now = doing.running() == null ? null : doing.running().work();
		if (now == null || now.dig().isEmpty()) return now;
		return new Work(Stream.concat(now.dig().stream(), next.stream()).toList(), now.place(), now.block(), now.use());
	}

	@Override
	public ClientInput input() {
		return doing.input();
	}

	@Override
	public int maxTicks() {
		return WorkProgress.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		boolean last = progress.tick();
		doing.goOn();
		ToolResult reply = doing.running() == null ? next() : null;
		if (reply != null || !last) return reply;
		interrupt(Interruption.CANCELLED);
		if (stop == null) stop = Stop.TIME_UP;
		return report();
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		interrupt(why);
		return report(terrain.look(), null).addTo(why.reply(doing(), ErrorCode.NOT_LEVELED));
	}

	private void interrupt(Interruption why) {
		doing.interrupt(why);
		roadEnded();
	}

	/** Looks at the world and begins the next small thing, or waits; answers the reply when the work is over. */
	private ToolResult next() {
		next = List.of();
		Terrain.Todo todo = terrain.look();
		left = todo.size();
		helpers.leave(List.of());
		progress.hasTimeFor(helpers.ticks());
		Look look = look();
		if (look.grid.swims(look.place)) return ashore(look);
		if (moving.comesDown()) return null;
		List<Task> tasks = tasks(todo);
		if (stop == null) stop = progress.stop(null);
		over |= stop != null;
		Reachable reachable = reachable(todo, tasks);
		if (!over && act(look, reachable) || light(look)) return null;
		if (helpers.hold(look.place)) {
			boolean higher = !over && stands.higherHere(look, reachable, Stage.ANY, (task, place, blocks) -> may(look, task, place, blocks)) > 0;
			moving.climb(look, higher, Stage.ANY);
			return null;
		}
		Predicate<Pos> none = _ -> false;
		return moving.clearHere(look, none) || !over && goOn(look, todo, reachable) || moving.clear(look, none) || gather(look) ? null : report();
	}

	private Look look() {
		return new Look(player, terrain, helpers, new OffLeaves(player, Walking.around(player).withoutDoorways()));
	}

	/** Begins to swim to the shore from which the area seems soonest reached; answers the reply when the player gets to none. */
	private ToolResult ashore(Look look) {
		if (stop == null) stop = progress.stop(null);
		if (stop != null) return report();
		Box box = terrain.box();
		return moving.ashore(look, new Pos(box.x1(), 0, box.z1())) ? null : report(terrain.look(), null).addTo(Walking.noShore(""));
	}

	/**
	 * What can be done now: the highest layers of what is still to be done, unless it was found to be out of reach. Leaves come after everything else, because
	 * by then many of them have gone by themselves. Measured at 15 places in natural forests: digging leaves took 41 % of the time when that was done on the
	 * way, and 29 % when it is done last.
	 */
	private List<Task> tasks(Terrain.Todo todo) {
		Stream<Task> fill = carriesBlocks() ? todo.fill().stream().map(pos -> Task.placing(pos, "")) : Stream.empty();
		List<Task> open = Stream.concat(todo.dig().stream().map(Task::digging), fill)
			.filter(task -> isOpen(task.pos()) && !outOfReach.contains(task.pos()) && progress.isDue(task.pos())).toList();
		List<Task> firm = open.stream().filter(task -> !terrain.isLeaves(task.pos())).toList();
		List<Task> first = firm.isEmpty() ? open : firm;
		tops.clear();
		first.stream().filter(task -> task.digs() && isGround(task.pos())).forEach(task -> tops.merge(column(task.pos()), task.pos().y(), Math::max));
		int highest = first.stream().mapToInt(task -> task.pos().y()).max().orElse(0);
		return first.stream().filter(task -> task.pos().y() >= LevelRules.lowestWith(highest)).toList();
	}

	/** Whether the block is of a hill, not of what grows on it. */
	private boolean isGround(Pos pos) {
		return !terrain.isOfTree(pos) && !terrain.isPlant(pos);
	}

	private static Pos column(Pos pos) {
		return new Pos(pos.x(), 0, pos.z());
	}

	/** Whether the player may do that from so high up, wherever they stand. */
	private boolean mayFrom(int feet, int higher, Task task) {
		Pos pos = task.pos();
		if (!task.digs()) return true;
		return pos.y() >= LevelRules.lowestFrom(feet) && (!isGround(pos) || !LevelRules.isTooHigh(feet + higher, tops.getOrDefault(column(pos), pos.y())));
	}

	private boolean isOpen(Pos pos) {
		return attempts.isOpen(pos) && !helpers.has(pos);
	}

	/** Whether the player has anything to fill holes with. */
	private boolean carriesBlocks() {
		return FloorBlocks.ALL.stream().anyMatch(id -> Carried.count(player, Carried.item(id)) > 0);
	}

	/** Without the plants on what is dug, because they come off with it, unless there is nothing else to do. */
	private Reachable reachable(Terrain.Todo todo, List<Task> tasks) {
		List<Task> others = tasks.stream().filter(task -> !(todo.dig().contains(task.pos().down(1)) && todo.dig().contains(task.pos()) && terrain.isPlant(task.pos()))).toList();
		return new Reachable(player, others.isEmpty() ? tasks : others, terrain::isSolid, this::mayFrom);
	}

	/** Begins with the first block that the player can dig or place from where they are; answers whether there is one, or they have to wait for a moment. */
	private boolean act(Look look, Reachable reachable) {
		Pos foot = helpers.foot(look.place);
		int higher = look.place.y() - foot.y();
		Iterator<Task> now = inOrder(look, reachable, foot, higher).iterator();
		while (now.hasNext()) {
			Task task = now.next();
			if (!begin(look, task)) continue;
			for (next = new ArrayList<>(); next.size() < MARKED && now.hasNext();) {
				Task then = now.next();
				if (then.digs()) next.add(then.pos());
			}
			return true;
		}
		if (higher > 0) return false;
		for (Task task : reachable.overEdge(look.grid, look.place).toList()) {
			if (!stands.mayOverEdge(task.pos(), look.place) || !may(look, task, look.place, 0)) continue;
			if (begin(look, task)) return true;
			stands.failedOverEdge(task.pos(), look.place);
		}
		return false;
	}

	/** What the player may do from there now, the best first. */
	private Stream<Task> inOrder(Look look, Reachable reachable, Pos foot, int higher) {
		return reachable.now(Comparator.comparing(Task::pos, LevelRules.order(look.place))).filter(task -> may(look, task, foot, higher));
	}

	/** Whether the player may do that from there: it has not failed from there, leaves no hole in front of them, and they still get away from the area. */
	private boolean may(Look look, Task task, Pos place, int higher) {
		Pos pos = task.pos();
		if (!attempts.mayTry(pos, place.up(higher)) || !mayFrom(place.y(), higher, task) || task.digs() && !LevelRules.mayDigFrom(place, pos)) return false;
		if (!look.closes(pos) || look.leavesWayOut(helpers.foot(place), pos)) return true;
		steps.add(pos);
		return false;
	}

	/** Begins with one block; answers whether that is possible from here, or there is no more time or room for it. */
	private boolean begin(Look look, Task task) {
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

	/** @param done what to do once it is dug or placed */
	private boolean begin(Look look, Pos pos, Ready ready, Runnable done) {
		if (ready.action() == null) {
			// What cannot be seen from exactly here can be from the next place, and what is not allowed only from some.
			if (ready.answer().code() != ErrorCode.CANNOT_REACH) attempts.failed(pos, look.place, ready.answer().reason());
			return false;
		}
		doing.begin(ready, result -> {
			if (!result.ok()) {
				attempts.failed(pos, look.place, result.reason());
				progress.failed(pos);
				return;
			}
			done.run();
			gathering.expect();
			worked();
		});
		return true;
	}

	private void worked() {
		moving.worked();
		failedRoads = 0;
		arrived = true;
		changed = true;
	}

	/** Begins to put up a torch if the place needs one; answers whether it does. */
	private boolean light(Look look) {
		Ready torch = over || helpers.hold(look.place) ? null : torches.ready(look.place);
		if (torch == null) return false;
		doing.begin(torch, torches::ended);
		return true;
	}

	/** Goes to where the player can do something; answers whether there is anything left to do or to wait for. */
	private boolean goOn(Look look, Terrain.Todo todo, Reachable reachable) {
		List<Task> tasks = tasks(todo);
		// What is behind leaves can be in reach now that some of them are gone.
		if (changed && !outOfReach.isEmpty() && tasks.stream().allMatch(task -> terrain.isLeaves(task.pos()))) return tryAgain();
		Stands.May may = (task, place, higher) -> may(look, task, place, higher);
		if (moving.go(look, reachable, Stage.ANY, may, arrived, 0) || moving.clear(look, _ -> false) || waits(todo) || road(look, todo)
			|| moving.go(look, reachable, Stage.ANY, may, arrived, helpers.growth())) return true;
		// What is below can be in reach although the highest layers are not, and what is dug there can open a way to these.
		tasks.forEach(task -> outOfReach.add(task.pos()));
		if (!tasks.isEmpty()) return true;
		if (changed) return tryAgain();
		if (!carriesBlocks() && todo.fill().stream().anyMatch(this::isOpen)) {
			// Among what lies around there can be blocks for the holes.
			if (gather(look)) return true;
			stop = Stop.NO_BLOCKS;
		}
		over = true;
		return false;
	}

	/** Looks once more at what was out of reach, because something was done since. */
	private boolean tryAgain() {
		outOfReach.clear();
		steps.clear();
		stands.worked();
		failedRoads = 0;
		changed = false;
		return true;
	}

	/** Whether something is in the way that may go away. */
	private boolean waits(Terrain.Todo todo) {
		return todo.fill().stream().anyMatch(place -> isOpen(place) && !progress.isDue(place));
	}

	/** Begins to dig a way up into the ground that is too high, inside of what gets free; answers whether there is something to try. */
	private boolean road(Look look, Terrain.Todo todo) {
		if (failedRoads == MAX_ROADS) return false;
		Pos high = tasks(todo).stream().filter(Task::digs).map(Task::pos).filter(this::isGround)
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
			else changed = true;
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
		Look look = look();
		Terrain.Todo todo = terrain.look();
		return inOrder(look, reachable(todo, tasks(todo)), look.place, 0).findAny().isPresent();
	}

	/** Counts what a road has dug, if there was one; answers whether that is anything. */
	private boolean roadEnded() {
		int gone = beforeRoad < 0 ? 0 : Math.max(0, beforeRoad - terrain.look().dig().size());
		beforeRoad = -1;
		dug += gone;
		return gone > 0;
	}

	/** Waits for what has dropped, or goes to where it lies; answers whether there is anything to do for it. */
	private boolean gather(Look look) {
		if (gathering.waits()) return true;
		ItemEntity item = gathering.next();
		if (item == null) return false;
		PathFinder.Result route = access.way(look.grid, look.place, item);
		if (route.found()) {
			gathering.goesFor(item);
			moving.walk(look.grid, look.place, route.steps());
		} else {
			gathering.giveUp(item);
		}
		return true;
	}

	private ToolResult report() {
		return report(terrain.look(), look()).told(stop, new LevelReport.Scene(BlockSurroundings.text(player.blockPosition()), terrain.above(), torches.placed(), gathering.got(),
			gathering.lying()));
	}

	/** @param look for the reasons, or null when nobody can look around any more */
	private LevelReport report(Terrain.Todo todo, Look look) {
		lying.clear();
		lying.addAll(gathering.numbers());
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
	private String why(Pos pos, boolean digs, Look look) {
		// What went wrong with it is why the call has stopped, too.
		if (!attempts.isOpen(pos) || stop == Stop.STUCK) return attempts.why(pos);
		if (stop != null || look == null) return null;
		if (attempts.why(pos) != null) return attempts.why(pos);
		if (steps.contains(pos)) return LevelRules.lastWayOut();
		if (terrain.goesByItself(pos)) return LevelRules.leaves();
		return digs || Hold.touches(pos, terrain::isSolid) ? LevelRules.outOfReach(helpers.most()) : LevelRules.touchesNothing();
	}
}
