package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.SneakInput;
import wayfarer.client.world.BlockSurroundings;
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
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Some tasks, and which of them the player can do from where, as far as that is a matter of what they see and reach. Client thread only. */
final class Reachable {
	/**
	 * Derived: whoever has walked to a place is at most 0.2 off its middle along x and along z ({@code Motion.isInside}: half a block less half the body),
	 * which is 0.28 in all. So much nearer than the hand gets has to be what is to be clicked on from there.
	 */
	private static final double OFF_MIDDLE = 0.3;

	private final LocalPlayer player;
	private final Predicate<Pos> solid;
	private final Map<Pos, Task> tasks;
	private final Clicks clicks;
	/** How low the tasks may be that a player does whose feet are at a height. */
	private final IntUnaryOperator lowest;
	/** Those that are not lower than this. */
	private final Map<Integer, Clicks> from = new HashMap<>();

	/** @param solid whether there is a block to place others against */
	Reachable(LocalPlayer player, List<Task> tasks, Predicate<Pos> solid) {
		this(player, tasks, solid, _ -> Integer.MIN_VALUE);
	}

	/** @param lowest how low the tasks may be that a player does whose feet are at a height. What they do on helper blocks goes by where these stand */
	Reachable(LocalPlayer player, List<Task> tasks, Predicate<Pos> solid, IntUnaryOperator lowest) {
		this.player = player;
		this.solid = solid;
		this.lowest = lowest;
		this.tasks = tasks.stream().collect(Collectors.toMap(Task::pos, task -> task, (one, _) -> one, LinkedHashMap::new));
		clicks = clicks(this.tasks.values());
	}

	private Clicks clicks(Collection<Task> of) {
		return new Clicks(of.stream().map(Task::pos).toList(), of.stream().filter(Task::digs).map(Task::pos).collect(Collectors.toSet()), solid);
	}

	/** Those that a player may do who stands at that place. */
	private Clicks clicks(Pos place) {
		int least = lowest.applyAsInt(place.y());
		return from.computeIfAbsent(least, _ -> tasks.keySet().stream().allMatch(pos -> pos.y() >= least) ? clicks
			: clicks(tasks.values().stream().filter(task -> task.pos().y() >= least).toList()));
	}

	/** Those that the player can do now from where they are, in the order in which that is best. */
	Stream<Task> now() {
		return seen(clicks, null, SneakInput.eyes(player), player.blockInteractionRange());
	}

	/** The same in another order. */
	Stream<Task> now(Comparator<Task> order) {
		return seen(clicks, order, SneakInput.eyes(player), player.blockInteractionRange());
	}

	/** The same for a player in the middle of that place, or on so many helper blocks there. */
	Stream<Task> from(Grid grid, Pos place, int higher) {
		return seen(clicks(place), null, eye(grid, place, higher), player.blockInteractionRange() - OFF_MIDDLE);
	}

	/** How many they can do from there one after the other, as far as that can be told without looking what is in between. */
	int count(Grid grid, Pos place, int higher) {
		return clicks(place).count(eye(eye(grid, place, higher)), player.blockInteractionRange() - OFF_MIDDLE);
	}

	/** Those that a player at that place can do when they lean out over the edge of the block that they stand on. */
	Stream<Task> overEdge(Grid grid, Pos place) {
		if (grid.floor(place) != place.y()) return Stream.empty();
		return place.down(1).beside().stream().map(tasks::get).filter(task -> task != null && !task.digs());
	}

	/** Those with something to place them against, which can be out of sight. */
	Stream<Task> touching() {
		return tasks.values().stream().filter(task -> clicks.touches(task.pos()));
	}

	/** The others. */
	Stream<Task> touchingNothing() {
		return tasks.values().stream().filter(task -> !clicks.touches(task.pos()));
	}

	/** @param order in which to look at them, or null for the usual one */
	private Stream<Task> seen(Clicks among, Comparator<Task> order, Vec3 eye, double range) {
		Stream<Task> near = among.from(eye(eye), range).stream().map(tasks::get);
		return (order == null ? near : near.sorted(order)).filter(task -> isSeen(eye, task, range));
	}

	private Vec3 eye(Grid grid, Pos place, int higher) {
		return SneakInput.eyes(player, new Vec3(place.x() + 0.5, grid.floor(place) + higher, place.z() + 0.5));
	}

	private static Clicks.Eye eye(Vec3 eye) {
		return new Clicks.Eye(eye.x, eye.y, eye.z);
	}

	private boolean isSeen(Vec3 eye, Task task, double range) {
		BlockPos at = BlockSurroundings.at(task.pos());
		if (task.digs()) return Sight.from(player, eye, at).aim() != null;
		return Stream.of(Direction.values()).anyMatch(way -> isSeen(eye, at, way, range)
			|| solid.test(BlockSurroundings.pos(at.relative(way))) && isSeen(eye, at.relative(way), way.getOpposite(), range));
	}

	private boolean isSeen(Vec3 eye, BlockPos block, Direction side, double range) {
		List<BlockHitResult> hits = Sight.side(player, eye, block, side);
		return hits.stream().anyMatch(hit -> hit.getLocation().closerThan(eye, range));
	}
}
