package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.SneakInput;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Brink;
import wayfarer.client.world.Sight;
import wayfarer.core.building.Clicks;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Some tasks, and which of them the player can do from where, as far as that is a matter of what they see and reach. They only go through a doorway, and stop
 * in none, because the door closes behind them. Client thread only.
 */
final class Reachable {
	/** Derived: whoever has walked to a place is at most so far off its middle along x and along z ({@code Motion.isInside}: half a block less half the body). */
	static final double OFF_EACH = 0.2;
	/** Derived: that is 0.28 in all. So much nearer than the hand gets has to be what is to be clicked on from there. */
	static final double OFF_MIDDLE = 0.3;

	/** How far below the feet to look for the block that they stand on, in blocks. Any length does that is less than a block and not lost by rounding. */
	private static final double ON = 0.01;

	/** Which of the tasks a player may do from how high up. */
	@FunctionalInterface
	interface Heights {
		/**
		 * @param feet   how high their feet are, or those of the pillar that they stand on
		 * @param higher on how many helper blocks they stand
		 */
		boolean may(int feet, int higher, Task task);
	}

	private record Height(int feet, int higher) {
	}

	private final LocalPlayer player;
	private final Plot plot;
	private final Map<Pos, Task> tasks;
	/** The places where it matters how one clicks. */
	private final Map<Pos, Turning> turned = new HashMap<>();
	/** Whether nothing is to be placed. One stands to dig, and gets a little higher up than one who sneaks to place something. */
	private final boolean onlyOnBlocks;
	private final Clicks clicks;
	private final Heights heights;
	/** Null as long as nobody has asked. */
	private List<Reachable> layers;
	/** Those that may be done from a height, where that makes a difference. */
	private final Map<Height, Clicks> from = new HashMap<>();

	/** Those that can be done with the blocks that are there. */
	Reachable(LocalPlayer player, Plot plot, List<Task> tasks) {
		this(player, plot, tasks, (_, _, _) -> true);
	}

	Reachable(LocalPlayer player, Plot plot, List<Task> tasks, Heights heights) {
		this.player = player;
		this.plot = plot;
		this.heights = heights;
		this.tasks = tasks.stream().collect(Collectors.toMap(Task::pos, task -> task, (one, _) -> one, LinkedHashMap::new));
		onlyOnBlocks = tasks.stream().allMatch(Task::isOnBlock);
		clicks = clicks(this.tasks.values());
	}

	private Clicks clicks(Collection<Task> of) {
		return new Clicks(of.stream().map(Task::pos).toList(), of.stream().filter(Task::isOnBlock).map(Task::pos).collect(Collectors.toSet()), plot::isSolid, this::turning);
	}

	private Turning turning(Pos place) {
		Turning turning = tasks.get(place).builds() ? plot.turning(place) : null;
		if (turning != null) turned.put(place, turning);
		return turning;
	}

	/** Those that a player may do who stands on so many helper blocks at that place. */
	private Clicks clicks(Pos place, int higher) {
		return from.computeIfAbsent(new Height(place.y(), higher), at -> {
			List<Task> some = tasks.values().stream().filter(task -> heights.may(at.feet(), at.higher(), task)).toList();
			return some.size() == tasks.size() ? clicks : clicks(some);
		});
	}

	/** The same tasks, those of each layer by themselves, the lowest layer first. */
	List<Reachable> layers() {
		if (layers == null) {
			SortedMap<Integer, List<Task>> each = tasks.values().stream().collect(Collectors.groupingBy(task -> task.pos().y(), TreeMap::new, Collectors.toList()));
			layers = each.size() == 1 ? List.of(this) : each.values().stream().map(layer -> new Reachable(player, plot, layer, heights)).toList();
		}
		return layers;
	}

	/** Those that the player can do now from where they are, in the order in which that is best. */
	Stream<Task> now() {
		return seen(clicks, null, SneakInput.eyes(player), 0, player.blockInteractionRange(), _ -> true);
	}

	/** The same in another order. */
	Stream<Task> now(Comparator<Task> order) {
		return seen(clicks, order, SneakInput.eyes(player), 0, player.blockInteractionRange(), _ -> true);
	}

	/**
	 * The same for a player in the middle of that place, or on so many helper blocks there.
	 *
	 * @param may which of them are to be done at all. It is asked before looking at them
	 */
	Stream<Task> from(Grid grid, Pos place, int higher, Predicate<Task> may) {
		return grid.isDoorway(place) ? Stream.empty() : seen(clicks(place, higher), null, eye(grid, place, higher), OFF_EACH, player.blockInteractionRange() - OFF_MIDDLE, may);
	}

	/** How many they can do from there one after the other, as far as that can be told without looking what is in between. */
	int count(Grid grid, Pos place, int higher) {
		return grid.isDoorway(place) ? 0 : clicks(place, higher).count(eye(eye(grid, place, higher), OFF_EACH), player.blockInteractionRange() - OFF_MIDDLE);
	}

	/**
	 * Those that a player in the middle of that place can do when they lean out over an edge there: whatever they see from there, such as the side of the
	 * block they stand on, or the next step of a gable.
	 *
	 * @param may as for {@link #from}
	 */
	Stream<Task> overEdge(Grid grid, Pos place, Predicate<Task> may) {
		double floor = grid.floor(place);
		if (Double.isNaN(floor) || grid.isDoorway(place)) return Stream.empty();
		Vec3 feet = new Vec3(place.x() + 0.5, floor, place.z() + 0.5);
		return Direction.Plane.HORIZONTAL.stream().filter(out -> grid.isEdge(place, new Pos(out.getStepX(), 0, out.getStepZ())))
			.map(out -> BlockSurroundings.atEdge(player, feet, new Brink(BlockPos.containing(feet.add(0, -ON, 0)), out))).filter(Objects::nonNull)
			.flatMap(body -> seenOver(clicks(place, 0), body, may))
			.filter(task -> !task.isOnBlock()).distinct();
	}

	/** Those with something to place them against, which can be out of sight. */
	Stream<Task> touching() {
		return tasks.values().stream().filter(task -> clicks.touches(task.pos()));
	}

	/** The others. */
	Stream<Task> touchingNothing() {
		return tasks.values().stream().filter(task -> !clicks.touches(task.pos()));
	}

	/**
	 * @param order in which to look at them, or null for the usual one
	 * @param off   how far off that the player can be along x and along z
	 */
	private Stream<Task> seenOver(Clicks among, AABB body, Predicate<Task> may) {
		Vec3 eye = SneakInput.eyes(player, body.getBottomCenter());
		double range = player.blockInteractionRange();
		return among.from(new Clicks.Eye(eye.x, eye.y, eye.z, 0, body.minY), range).stream().map(tasks::get).filter(may).filter(task -> isSeen(eye, 0, task, range));
	}

	private Stream<Task> seen(Clicks among, Comparator<Task> order, Vec3 eye, double off, double range, Predicate<Task> may) {
		Stream<Task> near = among.from(eye(eye, off), range).stream().map(tasks::get).filter(may);
		return (order == null ? near : near.sorted(order)).filter(task -> isSeen(eye, off, task, range));
	}

	private Vec3 eye(Grid grid, Pos place, int higher) {
		return SneakInput.eyes(player, new Vec3(place.x() + 0.5, grid.floor(place) + higher, place.z() + 0.5));
	}

	/** @param sneaking where the eyes of the player are when they sneak there */
	private Clicks.Eye eye(Vec3 sneaking, double off) {
		Vec3 eye = onlyOnBlocks ? upright(sneaking) : sneaking;
		return new Clicks.Eye(eye.x, eye.y, eye.z, off);
	}

	/** The eyes of a player who stands where they would sneak with the eyes at {@code eye}. One sneaks to place a block, and stands to dig one. */
	private Vec3 upright(Vec3 eye) {
		return eye.add(0, player.getEyeHeight(Pose.STANDING) - player.getEyeHeight(Pose.CROUCHING), 0);
	}

	private boolean isSeen(Vec3 eye, double off, Task task, double range) {
		BlockPos at = BlockSurroundings.at(task.pos());
		if (task.isOnBlock()) return Sight.from(player, upright(eye), at).aim() != null;
		Turning turning = turned.get(task.pos());
		if (turning != null) return clicks.sides(task.pos(), eye(eye, off), range).stream().anyMatch(side -> isSeen(eye, turning, side, range));
		return Stream.of(Direction.values()).anyMatch(way -> isSeen(eye, at, way, range)
			|| plot.isSolid(BlockSurroundings.pos(at.relative(way))) && isSeen(eye, at.relative(way), way.getOpposite(), range));
	}

	/** Whether the player sees a point on that side from where they are, and a click on it brings the block there as it is to stand. */
	private boolean isSeen(Vec3 eye, Turning turning, Clicks.Side side, double range) {
		Pos way = side.way();
		return Sight.side(player, eye, BlockSurroundings.at(side.block()), Direction.getNearest(way.x(), way.y(), way.z(), Direction.UP)).stream()
			.anyMatch(hit -> hit.getLocation().closerThan(eye, range) && turning.brings(eye, hit));
	}

	private boolean isSeen(Vec3 eye, BlockPos block, Direction side, double range) {
		List<BlockHitResult> hits = Sight.side(player, eye, block, side);
		return hits.stream().anyMatch(hit -> hit.getLocation().closerThan(eye, range));
	}
}
