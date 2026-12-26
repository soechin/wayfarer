package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.client.control.SneakInput;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Sight;
import wayfarer.core.building.Air;
import wayfarer.core.building.Clicks;
import wayfarer.core.building.WaysOut;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * From where the player can place which block in one tick, or take away which helper block, also after another block has come, which is not there yet.
 * Helper blocks hide nothing, because they will be gone. Client thread only.
 */
final class Views {
	/**
	 * One look at a side to click on.
	 *
	 * @param feet    where the player stands
	 * @param higher  on how many helper blocks
	 * @param support the block to which the side belongs
	 */
	record View(Pos feet, int higher, Vec3 eye, Vec3 point, Pos support) {
	}

	/**
	 * A view of each place.
	 *
	 * @param now   those on what is there
	 * @param later those on what is still to be placed as well
	 */
	record Found(Map<Pos, View> now, Map<Pos, View> later) {
		Found() {
			this(new HashMap<>(), new HashMap<>());
		}
	}

	/** How far in front of a side to look at, and to go on behind a helper block, in blocks. Any length does that is not lost by rounding. */
	private static final double BEFORE = 0.001;

	private final LocalPlayer player;
	private final Site site;
	private final Helpers helpers;
	private final Grid grid;
	private final Collection<Pos> from;
	private final Set<Pos> lasting;
	private final int highest;
	private final double range;
	private final Found before;
	/** What was looked at already, with null where there is no view. */
	private final Found found = new Found();
	private final Air air;
	private final Map<Pos, Integer> heights = new HashMap<>();
	private final Map<Pos, Map<Pos, Cell>> cells = new HashMap<>();
	private final Map<Pos, List<AABB>> boxes = new HashMap<>();
	private final Map<Pos, Turning> turns = new HashMap<>();

	/**
	 * @param grid    the world in which the player walks
	 * @param from    the places where they can stand
	 * @param lasting those of them to which they still get when the building is finished
	 * @param highest on how many helper blocks they can do so
	 * @param before  what was found last, because it is good for the next tick as a rule. What is found now is added to it
	 */
	Views(LocalPlayer player, Site site, Helpers helpers, Grid grid, Collection<Pos> from, Collection<Pos> lasting, int highest, Found before) {
		this.player = player;
		this.site = site;
		this.helpers = helpers;
		this.grid = grid;
		this.from = from;
		this.lasting = new LinkedHashSet<>(lasting);
		this.highest = highest;
		this.before = before;
		range = player.blockInteractionRange() - Reachable.OFF_MIDDLE;
		air = new Air((block, beside) -> !helpers.has(block) && site.shuts(block, beside), eyes -> from.contains(eyes.down(1)));
	}

	/**
	 * One of a place that needs a block, or that has a helper block, or null.
	 *
	 * @param later whether it is for one that comes later: what is still to be placed beside it counts as if it were there to click on, but is in the way of
	 *              nothing yet, and the player stands where they still get to by then
	 */
	View of(Pos place, boolean later) {
		Map<Pos, View> known = later ? found.later() : found.now();
		if (known.containsKey(place)) return known.get(place);
		Map<Pos, View> last = later ? before.later() : before.now();
		View view = isStillThere(place, last.get(place), later) ? last.get(place) : search(later ? lasting : from, place, null, later, highest, (_, _) -> true);
		known.put(place, view);
		last.put(place, view);
		return view;
	}

	private boolean isStillThere(Pos place, View last, boolean later) {
		return last != null && last.higher() <= highest && (later ? lasting : from).contains(last.feet()) && isSupport(last.support(), later)
			&& height(last.feet()) >= last.higher() && isClear(last.eye(), last.point(), place);
	}

	private boolean isSupport(Pos block, boolean later) {
		return site.isSolid(block) || later && site.has(block);
	}

	/**
	 * Whether there is one when {@code block} has got its block, too.
	 *
	 * @param then where the player can stand by then
	 */
	boolean isLeft(Collection<Pos> then, Pos place, Pos block) {
		return search(then, place, block, false, highest, (_, _) -> true) != null;
	}

	/** Whether there is one of a place that comes later, but no longer when {@code block} has got its block before it. */
	boolean isLostLater(Pos place, Pos block) {
		View view = of(place, true);
		return view != null && isCut(view, block) && search(lasting, place, block, true, highest, (_, _) -> true) == null;
	}

	/**
	 * Whether there is one when a helper block has come to {@code block}. The player does not stand on that one.
	 *
	 * @param may whether the place may get its block from there, on so many helper blocks
	 */
	boolean isHelped(Pos place, Pos block, BiPredicate<Pos, Integer> may) {
		return search(from, place, block, false, highest - 1, may) != null;
	}

	/** Whether {@code block} would be in the way of that one, or of the player there. */
	boolean isCut(View view, Pos block) {
		return isIn(view.feet(), view.higher(), block) || boxes(block).stream().anyMatch(box -> box.clip(view.eye(), view.point()).isPresent());
	}

	/** Whether the block would take the room of a player who stands there on so many helper blocks. */
	private boolean isIn(Pos feet, int higher, Pos block) {
		return cells.computeIfAbsent(block, site::cells).entrySet().stream().anyMatch(taken -> taken.getKey().x() == feet.x() && taken.getKey().z() == feet.z()
			&& taken.getKey().y() >= feet.y() && taken.getKey().y() <= feet.y() + higher + 1 && (higher > 0 || taken.getValue().kind() != Cell.Kind.OPEN));
	}

	private List<AABB> boxes(Pos block) {
		return boxes.computeIfAbsent(block, _ -> site.places(block).stream().map(taken -> {
			BlockPos at = BlockSurroundings.at(taken);
			VoxelShape shape = site.shape(block);
			return shape.isEmpty() || !taken.equals(block) ? new AABB(at) : shape.bounds().move(at);
		}).toList());
	}

	/** Whether the player can take away the helper block that has come to {@code place} when {@code block} has got its block. */
	boolean isRid(Pos place, Pos block) {
		return search(from, place, outside(place), null, block, 0, (_, _) -> true) != null;
	}

	/** Whether the player can place something there, whichever way it stands then. */
	boolean isReached(Pos place) {
		return search(from, place, around(place, null, false), null, null, highest, (_, _) -> true) != null;
	}

	private View search(Collection<Pos> from, Pos place, Pos block, boolean later, int highest, BiPredicate<Pos, Integer> may) {
		if (helpers.has(place)) return search(from, place, outside(place), null, block, 0, may);
		Turning turn = turns.computeIfAbsent(place, site::turning);
		return search(from, place, around(place, block, later).stream().filter(side -> turn == null || turn.canCome(side)).toList(), turn, block, highest, may);
	}

	/** The sides of what is in that place itself. */
	private static List<Clicks.Side> outside(Pos place) {
		return sides(_ -> place);
	}

	/** Those of the blocks around it that face to it, and of {@code block}, too, unless that is null. */
	private List<Clicks.Side> around(Pos place, Pos block, boolean later) {
		return sides(way -> place.offset(-way.x(), -way.y(), -way.z())).stream().filter(side -> isSupport(side.block(), later) || side.block().equals(block)).toList();
	}

	/**
	 * Looks for a view.
	 *
	 * @param sides   on which the player can click
	 * @param turn    or null when it is all the same how
	 * @param block   what is there then, too, or null
	 * @param highest on how many helper blocks they can stand
	 * @param may     whether it can be from there, on so many of them
	 */
	private View search(Collection<Pos> from, Pos place, List<Clicks.Side> sides, Turning turn, Pos block, int highest, BiPredicate<Pos, Integer> may) {
		if (sides.isEmpty()) return null;
		List<AABB> between = block == null ? List.of() : boxes(block);
		Grid world = block == null ? grid : WaysOut.with(grid, cells.computeIfAbsent(block, site::cells));
		for (Pos feet : from) {
			if (Math.hypot(feet.x() - place.x(), feet.z() - place.z()) > range) continue;
			// With the block there, nobody stands in its place any more.
			double floor = world.floor(feet);
			if (Double.isNaN(floor)) continue;
			if (!air.leadsFrom(place)) return null;
			Vec3 low = SneakInput.eyes(player, new Vec3(feet.x() + 0.5, floor, feet.z() + 0.5));
			int most = highest == 0 ? 0 : Math.min(highest, height(feet));
			for (int higher = 0; higher <= most && (block == null || !isIn(feet, higher, block)); higher++) {
				Vec3 eye = low.add(0, higher, 0);
				if (new Clicks.Eye(eye.x, eye.y, eye.z).isAbove(place)) break;
				for (Clicks.Side side : sides) {
					List<Vec3> points = points(side);
					// As for Clicks, the hand gets anywhere on the side when it gets to the middle of it, and only then.
					if (!points.getFirst().closerThan(eye, range)) continue;
					for (Vec3 point : points) {
						Vec3 look = point.subtract(eye);
						if (look.x * side.way().x() + look.y * side.way().y() + look.z * side.way().z() >= 0) continue;
						if (turn != null && !turn.comes(side, point.y > place.y() + 0.5, look.x, look.y, look.z)) continue;
						if (between.stream().noneMatch(box -> box.clip(eye, point).isPresent()) && isClear(eye, point, place) && may.test(feet, higher)) {
							return new View(feet, higher, eye, point, side.block());
						}
					}
				}
			}
		}
		return null;
	}

	/** The sides that face in each way, of the block that is there for it. */
	private static List<Clicks.Side> sides(UnaryOperator<Pos> block) {
		return Stream.of(Direction.values()).map(way -> new Pos(way.getStepX(), way.getStepY(), way.getStepZ())).map(way -> new Clicks.Side(block.apply(way), way)).toList();
	}

	/** On how many helper blocks the player can stand there. */
	private int height(Pos feet) {
		return heights.computeIfAbsent(feet, _ -> {
			int higher = 0;
			while (higher < highest && helpers.fit(grid, feet, higher + 1)) higher++;
			return higher;
		});
	}

	/** Points right in front of that side. */
	private static List<Vec3> points(Clicks.Side side) {
		Vec3 out = new Vec3(side.way().x(), side.way().y(), side.way().z());
		Vec3 middle = Vec3.atCenterOf(BlockSurroundings.at(side.block())).add(out.scale(0.5 + BEFORE));
		List<Vec3> points = new ArrayList<>(List.of(middle));
		for (Direction.Axis axis : Direction.Axis.values()) {
			if (out.get(axis) != 0) continue;
			points.add(middle.with(axis, middle.get(axis) - Sight.ASIDE));
			points.add(middle.with(axis, middle.get(axis) + Sight.ASIDE));
		}
		return points;
	}

	/** Whether no block is between these points, other than one in {@code place}. */
	private boolean isClear(Vec3 from, Vec3 to, Pos place) {
		BlockHitResult hit = player.level().clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		if (hit.getType() == HitResult.Type.MISS || BlockSurroundings.pos(hit.getBlockPos()).equals(place)) return true;
		if (!helpers.has(BlockSurroundings.pos(hit.getBlockPos()))) return false;
		Vec3 behind = new AABB(hit.getBlockPos()).clip(to, from).orElse(null);
		return behind == null || isClear(behind.add(to.subtract(from).normalize().scale(BEFORE)), to, place);
	}
}
