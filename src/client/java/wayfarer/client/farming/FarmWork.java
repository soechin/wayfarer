package wayfarer.client.farming;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SneakInput;
import wayfarer.client.nav.Walking;
import wayfarer.client.placing.Placing;
import wayfarer.client.road.Access;
import wayfarer.client.road.Gathering;
import wayfarer.client.road.SmallSteps;
import wayfarer.client.using.Using;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemFlight;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.PlayerMotion;
import wayfarer.client.world.Sight;
import wayfarer.core.building.Stop;
import wayfarer.core.farming.Crop;
import wayfarer.core.farming.FarmReport;
import wayfarer.core.farming.Field;
import wayfarer.core.farming.FieldArea;
import wayfarer.core.farming.FieldRules;
import wayfarer.core.farming.Lanes;
import wayfarer.core.farming.Tally;
import wayfarer.core.farming.Wish;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Around;
import wayfarer.core.road.CallProgress;
import wayfarer.core.road.CallTime;
import wayfarer.core.road.RoadProgress;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Looking after a field: harvesting what is ripe, tilling and planting, where wild grass goes first. The player goes over it in {@link Lanes} and does all that is
 * right beside them from one place, so that what drops comes to them. It takes as long as a call to make a road.
 */
final class FarmWork extends SmallSteps {
	private final CallProgress progress;
	private final FieldArea area;
	private final Wish wish;
	private final FieldLook look;
	private final Unfinished unfinished;
	private final Gathering gathering;
	private final Pack pack;
	private final Access access;
	private final Lanes lanes;
	private final Tally done = new Tally();
	/** As it was when the player looked last. */
	private Field field;
	/** In how many places there was something to do at first. */
	private final int all;
	/** Whether the last thing that the player began to do to the field was to break a crop or grass, which can drop something. */
	private boolean breaking;
	/** Why nothing more is begun, or null. */
	private Stop stop;

	/** @param unfinished what this call goes on with, and keeps for the next one */
	FarmWork(LocalPlayer player, FieldArea area, Wish wish, Unfinished unfinished) {
		this(player, area, wish, unfinished, new CallProgress(new CallTime(RoadProgress.WORK_TICKS, RoadProgress.MAX_TICKS)));
	}

	private FarmWork(LocalPlayer player, FieldArea area, Wish wish, Unfinished unfinished, CallProgress progress) {
		super(player, progress, ErrorCode.NOT_FARMED);
		this.progress = progress;
		this.area = area;
		this.wish = wish;
		this.unfinished = unfinished;
		look = new FieldLook(player, wish, unfinished.owed());
		AABB crops = area.crops().blocks().map(pos -> new AABB(BlockSurroundings.at(pos))).reduce(AABB::minmax).orElseThrow();
		gathering = new Gathering(player, () -> ItemsAround.area(crops), item -> Crop.gives(Carried.id(item.getItem().getItem())));
		gathering.leaveOthers(unfinished.takeOver(player, gathering.numbers()));
		pack = new Pack(player, gathering);
		access = new Access(player, _ -> false);
		lanes = new Lanes(area.ground(), BlockSurroundings.pos(player.blockPosition()));
		field = lookAt(area.ground().y1());
		all = field.left().size();
	}

	/** The blocks that the client knows, for one who walks around in a field: around doors, and only where they can walk back. */
	static Grid around(LocalPlayer player) {
		return around(player, Map.of());
	}

	/** The same with these blocks. */
	private static Grid around(LocalPlayer player, Map<Pos, Cell> cells) {
		return Walking.around(player).withoutDoorways().with(cells).andBack();
	}

	/** The field as it would be with its ground at that height. */
	Field lookAt(int y) {
		return look.at(area.ground().moved(0, y - area.ground().y1(), 0), pack, attempts::isOpen);
	}

	Field field() {
		return field;
	}

	@Override
	public String doing() {
		return "farming at " + area.ground().text();
	}

	@Override
	public Phrase title() {
		return HudText.FARMING.of();
	}

	@Override
	public String howFar() {
		return all == 0 ? null : Math.max(0, all - field.left().size()) + "/" + all;
	}

	@Override
	public int maxTicks() {
		return RoadProgress.MAX_TICKS;
	}

	@Override
	protected Grid around() {
		return around(player);
	}

	@Override
	protected Pos middle() {
		return new Lanes.Patch(area.ground()).middle();
	}

	@Override
	protected void timeIsUp() {
		if (stop == null) stop = Stop.TIME_UP;
	}

	@Override
	protected void isStuck() {
		stop = Stop.STUCK;
	}

	@Override
	protected boolean goOn(Grid grid, Pos place) {
		field = lookAt(area.ground().y1());
		List<Field.Place> open = open();
		if (work(place, open)) return true;
		Lanes.Patch patch = open.isEmpty() ? null : lanes.next(next -> open.stream().anyMatch(one -> next.has(one.ground())), place);
		if (!isLater(patch, place) && fetch(grid, place, access, gathering)) return true;
		if (patch == null) return false;
		approach(grid, place, patch, open);
		return true;
	}

	/** What the player can do now, or nothing when nothing more is to be begun. */
	private List<Field.Place> open() {
		List<Field.Place> open = field.todo().stream().filter(one -> attempts.isOpen(one.ground())).toList();
		if (stop == null && !open.isEmpty()) stop = progress.isStuck() ? Stop.STUCK : progress.hasTimeFor(0) ? null : progress.windsUp() ? Stop.EVENT : Stop.TIME_UP;
		return stop == null ? open : List.of();
	}

	/**
	 * Begins with the next thing right beside the player; answers whether there is one. All that is ripe there is harvested before anything is planted, so that
	 * what drops brings the seeds.
	 */
	private boolean work(Pos place, List<Field.Place> open) {
		Vec3 feet = player.position();
		List<Field.Place> near = open.stream().filter(one -> isAt(one, place, feet))
			.sorted(Comparator.comparing((Field.Place one) -> one.plan().work()).thenComparing(one -> one.ground().distance(place))).toList();
		for (Field.Place one : near) {
			Ready ready = ready(one, feet);
			if (ready.action() == null) {
				attempts.failed(one.ground(), place, ready.answer().reason());
				continue;
			}
			wanted = null;
			boolean harvests = one.plan().work() == FieldRules.Work.HARVEST;
			breaking = harvests || one.isOvergrown();
			// Not only once the server has confirmed it: when something ends the work before that, the crop breaks all the same.
			if (harvests && wish.again()) unfinished.owed().put(one.ground(), one.plan().crop());
			begin(ready, result -> ended(one, place, result));
			return true;
		}
		return false;
	}

	private Ready ready(Field.Place one, Vec3 feet) {
		BlockPos ground = BlockSurroundings.at(one.ground());
		if (one.isOvergrown()) return Breaking.ready(player, grass(one, feet));
		return switch (one.plan().work()) {
			case HARVEST -> Breaking.ready(player, ground.above());
			case TILL -> Using.onPlace(player, pack::toTill, ground);
			default -> Placing.ready(player, ground.above(), new WantedBlock(one.plan().crop().seed(), Map.of()));
		};
	}

	private void ended(Field.Place one, Pos place, ToolResult result) {
		if (!result.ok()) {
			attempts.failed(one.ground(), place, result.reason());
			progress.failed();
			return;
		}
		progress.worked();
		if (one.isOvergrown()) {
			gathering.expect();
			return;
		}
		Crop crop = one.plan().crop();
		switch (one.plan().work()) {
			case HARVEST -> {
				done.harvested(crop);
				gathering.expect();
			}
			case TILL -> done.tilled();
			default -> {
				done.planted(crop);
				unfinished.owed().remove(one.ground());
			}
		}
	}

	/** Whether the player gets at it with the feet there, and is so near that what drops there comes to them. */
	private boolean isAt(Field.Place one, Pos place, Vec3 feet) {
		if (one.ground().distance(place) > Access.BESIDE || !attempts.mayTry(one.ground(), place) || !getsDrops(one, feet)) return false;
		if (one.isOvergrown()) return isAbove(one, feet) && grass(one, feet) != null;
		BlockPos block = BlockSurroundings.at(one.block());
		if (one.plan().work() == FieldRules.Work.HARVEST) return (!wish.again() || isAbove(one, feet)) && sees(feet, block);
		return !Sight.side(player, SneakInput.eyes(player, feet), block, Direction.UP).isEmpty();
	}

	/** Whether the player who stands upright with the feet there sees that block, and reaches it. */
	private boolean sees(Vec3 feet, BlockPos block) {
		return Sight.from(player, feet.add(0, player.getEyeHeight(Pose.STANDING), 0), block).aim() != null;
	}

	/**
	 * The block of the wild grass in that place that the player with the feet there sees, or null. Tall grass has two, of which one goes with the other, and who
	 * stands in it sees only the upper one.
	 */
	private BlockPos grass(Field.Place one, Vec3 feet) {
		BlockPos low = BlockSurroundings.at(one.ground()).above();
		return Stream.of(low, low.above()).filter(pos -> BlockSurroundings.id(player.level().getBlockState(pos)).equals(one.soil().on()) && sees(feet, pos))
			.findFirst().orElse(null);
	}

	/** Whether the player with the feet there gets to see the top of the ground once the plant on it is gone. Otherwise they could break it, but plant nothing there. */
	private boolean isAbove(Field.Place one, Vec3 feet) {
		return SneakInput.eyes(player, feet).y > one.ground().up(1).y();
	}

	/**
	 * Whether what a crop drops there lies high enough for a player with the feet there to pick it up. From the edge of a field that is a block deeper it does
	 * not: that would stay below, where they do not go, because whoever drops onto farmland can trample it.
	 */
	private boolean getsDrops(Field.Place one, Vec3 feet) {
		AABB item = ItemFlight.from(Vec3.atBottomCenterOf(BlockSurroundings.at(one.ground().up(1))), Vec3.ZERO).box();
		return ItemFlight.pickup(player.getDimensions(Pose.STANDING).makeBoundingBox(feet)).intersects(item);
	}

	/** Whether what has dropped can wait, because the nearest of it is farther away than where the player goes on. So they pick up what is left at the end. */
	private boolean isLater(Lanes.Patch next, Pos place) {
		ItemEntity item = next == null ? null : gathering.next();
		return item != null && BlockSurroundings.pos(item.blockPosition()).distance(place) > next.middle().distance(place);
	}

	/** Goes to where the player gets at something in that patch, if possible to its middle. Without a way there, it is left. */
	private void approach(Grid grid, Pos place, Lanes.Patch patch, List<Field.Place> open) {
		if (!PlayerMotion.of(player).isInside(place)) {
			walk(grid, place, List.of());
			return;
		}
		missed(place, "to work on it");
		List<Field.Place> there = open.stream().filter(one -> patch.has(one.ground())).toList();
		PathFinder.Result way = access.way(grid, place, patch.middle(), p -> atOne(grid, p, there) != null);
		if (!way.found()) {
			leaveOutOfReach(grid, place, patch, open);
			return;
		}
		Pos middle = grid.placeOn(patch.middle());
		if (grid.standable(middle) && atOne(grid, middle, there) != null) {
			PathFinder.Result toMiddle = access.way(grid, place, patch.middle(), middle::equals);
			if (toMiddle.found()) way = toMiddle;
		}
		wanted = atOne(grid, end(place, way.steps()), there);
		walk(grid, place, way.steps());
	}

	/**
	 * Leaves all of the patch to which no way was found, and everything else that the player gets at from nowhere. So the search that finds nothing, which takes
	 * the longest, is not made again for each patch of a field that a fence cuts in two. The patch is left even where this longer search gets to it, so that the
	 * work comes to an end. Cost: the player has to be nearer to it, or on the other side, when farm is called again.
	 */
	private void leaveOutOfReach(Grid grid, Pos place, Lanes.Patch patch, List<Field.Place> open) {
		Set<Pos> within = within(grid, place, patch, open);
		Map<Pos, String> gates = gates(place, patch, open.stream().filter(one -> !within.contains(one.ground())).toList());
		open.stream().map(Field.Place::ground).filter(ground -> patch.has(ground) || !within.contains(ground))
			.forEach(ground -> attempts.nowhereLeft(ground, FieldRules.noWay(gates.get(ground))));
	}

	/**
	 * For those of these places to which a way leads through one closed fence gate: where that is. Cost: one more search for each gate, and of two gates one behind
	 * the other neither is found.
	 */
	private Map<Pos, String> gates(Pos place, Lanes.Patch patch, List<Field.Place> beyond) {
		Map<Pos, String> gates = new HashMap<>();
		for (BlockPos gate : look.gates(area)) {
			List<Field.Place> rest = beyond.stream().filter(one -> !gates.containsKey(one.ground())).toList();
			if (rest.isEmpty()) break;
			Grid open = around(player, Map.of(BlockSurroundings.pos(gate), Cell.OPEN));
			within(open, place, patch, rest).forEach(ground -> gates.put(ground, BlockSurroundings.text(gate)));
		}
		return gates;
	}

	/** The ground of those that the player gets at from somewhere. */
	private Set<Pos> within(Grid grid, Pos place, Lanes.Patch patch, List<Field.Place> open) {
		Set<Pos> within = new HashSet<>();
		PathFinder.search(grid, place, new Around(patch.middle(), 0, p -> {
			if (area.isBeside(p)) {
				Vec3 feet = Access.feet(grid, p);
				open.stream().filter(one -> !within.contains(one.ground()) && isAt(one, p, feet)).map(Field.Place::ground).forEach(within::add);
			}
			return false;
		}), PathFinder.MAX_VISITED);
		return within;
	}

	/** The ground of the first of these that the player gets at from the middle of that place, or null. */
	private Pos atOne(Grid grid, Pos place, List<Field.Place> there) {
		if (!area.isBeside(place)) return null;
		Vec3 feet = Access.feet(grid, place);
		return there.stream().filter(one -> isAt(one, place, feet)).findFirst().map(Field.Place::ground).orElse(null);
	}

	@Override
	protected ToolResult report() {
		return end().told(stop, new FarmReport.Scene(BlockSurroundings.text(player.blockPosition()), look.dry(area), gathering.got(), gathering.lying()));
	}

	@Override
	protected ToolResult addTo(ToolResult error) {
		return end().addTo(error);
	}

	private FarmReport end() {
		field = lookAt(area.ground().y1());
		unfinished.end(player, gathering.numbers(), breaking);
		return new FarmReport(done, field, field.left(attempts::why));
	}
}
