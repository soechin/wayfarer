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
import wayfarer.core.building.Clicks;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * From where the player can place which block in one tick, also after another block has come, which is not there yet. Helper blocks hide nothing, because
 * they will be gone. Client thread only.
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

	/** Design choice: how far from the middle of a side to look at it, too, as {@code Sight} does. Cost: a narrower strip counts as hidden. */
	private static final double ASIDE = 0.375;
	/** How far in front of a side to look at, and to go on behind a helper block, in blocks. Any length does that is not lost by rounding. */
	private static final double BEFORE = 0.001;

	private final LocalPlayer player;
	private final Site site;
	private final Helpers helpers;
	private final Grid grid;
	private final int highest;
	private final double range;
	private final Map<Pos, View> found;
	private final Map<Pos, Integer> heights = new HashMap<>();
	private final Map<Pos, Turning> turns = new HashMap<>();

	/**
	 * @param grid    the world in which the player walks
	 * @param highest on how many helper blocks they can stand
	 * @param found   the view that was found last for each place, because it is good for the next tick as a rule
	 */
	Views(LocalPlayer player, Site site, Helpers helpers, Grid grid, int highest, Map<Pos, View> found) {
		this.player = player;
		this.site = site;
		this.helpers = helpers;
		this.grid = grid;
		this.highest = highest;
		this.found = found;
		range = player.blockInteractionRange() - Reachable.OFF_MIDDLE;
	}

	/** One of a place that needs a block from the places in {@code from}, or null. */
	View of(Collection<Pos> from, Pos place) {
		View last = found.get(place);
		if (last != null && last.higher() <= highest && from.contains(last.feet()) && site.isSolid(last.support()) && height(last.feet()) >= last.higher()
			&& isClear(last.eye(), last.point(), place)) return last;
		View next = search(from, place, null);
		found.put(place, next);
		return next;
	}

	/** Whether there is one when {@code block} has got its block, too. */
	boolean isLeft(Collection<Pos> from, Pos place, Pos block) {
		return search(from, place, block) != null;
	}

	/** Whether {@code block} would be in the way of that one, or of the player there. */
	boolean isCut(View view, Pos block) {
		return isIn(view.feet(), view.higher(), block) || boxes(block).stream().anyMatch(box -> box.clip(view.eye(), view.point()).isPresent());
	}

	/** Whether the block would take the room of a player who stands there on so many helper blocks. */
	private boolean isIn(Pos feet, int higher, Pos block) {
		return site.cells(block).entrySet().stream().anyMatch(taken -> taken.getKey().x() == feet.x() && taken.getKey().z() == feet.z()
			&& taken.getKey().y() >= feet.y() && taken.getKey().y() <= feet.y() + higher + 1 && (higher > 0 || taken.getValue().kind() != Cell.Kind.OPEN));
	}

	private List<AABB> boxes(Pos block) {
		return site.places(block).stream().map(taken -> {
			BlockPos at = BlockSurroundings.at(taken);
			VoxelShape shape = site.kind(block).placed.getShape(player.level(), at);
			return shape.isEmpty() || !taken.equals(block) ? new AABB(at) : shape.bounds().move(at);
		}).toList();
	}

	private View search(Collection<Pos> from, Pos place, Pos block) {
		Turning turn = turns.computeIfAbsent(place, site::turning);
		List<Clicks.Side> sides = Stream.of(Direction.values()).map(way -> new Pos(way.getStepX(), way.getStepY(), way.getStepZ()))
			.map(way -> new Clicks.Side(place.offset(-way.x(), -way.y(), -way.z()), way))
			.filter(side -> (site.isSolid(side.block()) || side.block().equals(block)) && (turn == null || turn.canCome(side))).toList();
		if (sides.isEmpty()) return null;
		List<AABB> between = block == null ? List.of() : boxes(block);
		for (Pos feet : from) {
			if (Math.hypot(feet.x() - place.x(), feet.z() - place.z()) > range) continue;
			Vec3 low = SneakInput.eyes(player, new Vec3(feet.x() + 0.5, grid.floor(feet), feet.z() + 0.5));
			for (int higher = 0; higher <= height(feet) && (block == null || !isIn(feet, higher, block)); higher++) {
				Vec3 eye = low.add(0, higher, 0);
				for (Clicks.Side side : sides) {
					for (Vec3 point : points(place, side.way())) {
						Vec3 look = point.subtract(eye);
						if (look.lengthSqr() > range * range || look.x * side.way().x() + look.y * side.way().y() + look.z * side.way().z() >= 0) continue;
						if (turn != null && !turn.comes(side, point.y > place.y() + 0.5, look.x, look.y, look.z)) continue;
						if (between.stream().noneMatch(box -> box.clip(eye, point).isPresent()) && isClear(eye, point, place)) return new View(feet, higher, eye, point, side.block());
					}
				}
			}
		}
		return null;
	}

	/** On how many helper blocks the player can stand there. */
	private int height(Pos feet) {
		return heights.computeIfAbsent(feet, _ -> {
			int higher = 0;
			while (higher < highest && helpers.fit(grid, feet, higher + 1)) higher++;
			return higher;
		});
	}

	/** Points right in front of the side that faces that way into the place. */
	private static List<Vec3> points(Pos place, Pos way) {
		Vec3 out = new Vec3(way.x(), way.y(), way.z());
		Vec3 middle = Vec3.atCenterOf(BlockSurroundings.at(place)).add(out.scale(BEFORE - 0.5));
		List<Vec3> points = new ArrayList<>(List.of(middle));
		for (Direction.Axis axis : Direction.Axis.values()) {
			if (out.get(axis) != 0) continue;
			points.add(middle.with(axis, middle.get(axis) - ASIDE));
			points.add(middle.with(axis, middle.get(axis) + ASIDE));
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
