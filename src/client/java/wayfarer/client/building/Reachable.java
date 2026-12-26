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

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Some tasks, and which of them the player can do from where, as far as that is a matter of what they see and reach. Client thread only. */
final class Reachable {
	/**
	 * Derived: whoever has walked to a place is at most 0.2 off its middle along x and along z ({@code Motion.isInside}: half a block less half the body),
	 * which is 0.28 in all. So much nearer than the hand gets has to be what is to be clicked on from there.
	 */
	static final double OFF_MIDDLE = 0.3;

	private final LocalPlayer player;
	private final Site site;
	private final Predicate<Pos> solid;
	private final Map<Pos, Task> tasks;
	/** The places where it matters how one clicks. */
	private final Set<Pos> turned = new HashSet<>();
	private final Clicks clicks;

	/** Those that can be done with the blocks that are there. */
	Reachable(LocalPlayer player, Site site, List<Task> tasks) {
		this(player, site, tasks, site::isSolid);
	}

	/** @param solid whether there is a block to place others against */
	Reachable(LocalPlayer player, Site site, List<Task> tasks, Predicate<Pos> solid) {
		this.player = player;
		this.site = site;
		this.solid = solid;
		this.tasks = tasks.stream().collect(Collectors.toMap(Task::pos, task -> task, (one, _) -> one, LinkedHashMap::new));
		clicks = new Clicks(this.tasks.keySet(), tasks.stream().filter(Task::digs).map(Task::pos).collect(Collectors.toSet()), solid, this::turning);
	}

	private Turning turning(Pos place) {
		Turning turning = tasks.get(place).target() == null ? site.turning(place) : null;
		if (turning != null) turned.add(place);
		return turning;
	}

	/** Those that the player can do now from where they are, in the order in which that is best. */
	Stream<Task> now() {
		return seen(SneakInput.eyes(player), player.blockInteractionRange(), _ -> true);
	}

	/**
	 * The same for a player in the middle of that place, or on so many helper blocks there.
	 *
	 * @param may which of them are to be done at all. It is asked before looking at them, which takes longer as a rule
	 */
	Stream<Task> from(Grid grid, Pos place, int higher, Predicate<Task> may) {
		return seen(eye(grid, place, higher), player.blockInteractionRange() - OFF_MIDDLE, may);
	}

	/** How many they can do from there one after the other, as far as that can be told without looking what is in between. */
	int count(Grid grid, Pos place, int higher) {
		return clicks.count(eye(eye(grid, place, higher)), player.blockInteractionRange() - OFF_MIDDLE);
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

	private Stream<Task> seen(Vec3 eye, double range, Predicate<Task> may) {
		return clicks.from(eye(eye), range).stream().map(tasks::get).filter(may).filter(task -> isSeen(eye, task, range));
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
		if (turned.contains(task.pos())) return clicks.sides(task.pos(), eye(eye), range).stream().anyMatch(side -> isSeen(eye, task.pos(), side, range));
		return Stream.of(Direction.values()).anyMatch(way -> isSeen(eye, at, way, range)
			|| solid.test(BlockSurroundings.pos(at.relative(way))) && isSeen(eye, at.relative(way), way.getOpposite(), range));
	}

	/** Whether the player sees a point on that side from where they are, and a click on it brings the block there as it is to stand. */
	private boolean isSeen(Vec3 eye, Pos place, Clicks.Side side, double range) {
		Pos way = side.way();
		return Sight.side(player, eye, BlockSurroundings.at(side.block()), Direction.getNearest(way.x(), way.y(), way.z(), Direction.UP)).stream()
			.anyMatch(hit -> hit.getLocation().closerThan(eye, range) && site.brings(place, eye, hit));
	}

	private boolean isSeen(Vec3 eye, BlockPos block, Direction side, double range) {
		List<BlockHitResult> hits = Sight.side(player, eye, block, side);
		return hits.stream().anyMatch(hit -> hit.getLocation().closerThan(eye, range));
	}
}
