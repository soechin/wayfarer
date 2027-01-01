package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ItemFlight;
import wayfarer.client.world.Sight;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Closer;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.Around;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** What the player gets at from where they stand, or would stand, and the way to such a place. Client thread only. */
public final class Access {
	/**
	 * Design choice: a place counts as beside a block when it is not farther away than a corner of it (derived: the square root of 2 is 1.41). What drops
	 * comes to the player there, so such places are looked for first. Cost: a longer way than to the next place from which the block is in reach.
	 */
	public static final double BESIDE = 1.5;
	/**
	 * Derived: whoever is inside a place with the whole body, as {@link Motion#isInside} tells, is at most so far off its middle to each side, 0.2. What is
	 * reached from the middle although it is so much smaller on each side is reached from everywhere in the place.
	 */
	public static final double OFF_MIDDLE = 0.5 - Body.HALF_WIDTH;
	/** Design choice: how many blocks one behind the other are looked at to find the one to begin with. Cost: with more in front, a block counts as hidden. */
	private static final int IN_FRONT = 4;
	/**
	 * Design choice: how far away a block is at first, seen from above, for one search to look at as many places as for {@code goto}. For a nearer one it looks
	 * at fewer, because it is done again and again. Cost: a longer way around than {@link #FEW_PLACES} shows is not found, so that {@code mine} digs a road,
	 * or leaves a log.
	 */
	private static final int FAR = 8;
	/** Measured for {@link PathFinder#MAX_VISITED}: half of all targets within 64 blocks are found within 1,000 places. Design choice: five times that. */
	private static final int FEW_PLACES = 5_000;

	private final LocalPlayer player;
	private final Predicate<BlockPos> mayDig;

	/** @param mayDig which blocks may be dug when they are in front of another one */
	public Access(LocalPlayer player, Predicate<BlockPos> mayDig) {
		this.player = player;
		this.mayDig = mayDig;
	}

	/** Where the eyes are when the player stands in the middle of that place, or on so many blocks there. Where the floor burns they sneak, which lowers the eyes. */
	public Vec3 eyes(Grid grid, Pos place, int higher) {
		return feet(grid, place).add(0, higher + eyeHeight(grid, place, higher), 0);
	}

	/** The same for a player who is in that place, from where they are. */
	public Vec3 eyes(Grid grid, Pos place) {
		return player.position().add(0, eyeHeight(grid, place, 0), 0);
	}

	/** The same for a place that may still have to be dug, with a whole block below it. */
	public Vec3 eyesOnceDug(Pos place) {
		return new Vec3(place.x() + 0.5, place.y() + player.getEyeHeight(Pose.STANDING), place.z() + 0.5);
	}

	private double eyeHeight(Grid grid, Pos place, int higher) {
		return player.getEyeHeight(higher == 0 && grid.burns(place) ? Pose.CROUCHING : Pose.STANDING);
	}

	/** Where the feet are in the middle of that place. */
	public static Vec3 feet(Grid grid, Pos place) {
		return new Vec3(place.x() + 0.5, grid.floor(place), place.z() + 0.5);
	}

	/** Whether the hand gets so far for sure, whatever is in between. Much faster than to look. */
	public boolean reaches(Vec3 eye, Pos block) {
		return new AABB(BlockSurroundings.at(block)).inflate(-OFF_MIDDLE, 0, -OFF_MIDDLE).distanceToSqr(eye) < Mth.square(player.blockInteractionRange());
	}

	/**
	 * What to dig next to get at a block with the eyes there: the block itself when it can be seen, or one in front of it that may be dug. Null when it
	 * cannot be got at like that.
	 *
	 * @param floor what the player stands on, which is neither of the two
	 */
	public BlockPos toDig(Vec3 eye, Pos block, Pos floor) {
		BlockPos dig = BlockSurroundings.at(block);
		for (int i = 0; i <= IN_FRONT && dig != null; i++) {
			if (dig.equals(BlockSurroundings.at(floor)) || i > 0 && !mayDig.test(dig)) return null;
			Sight sight = Sight.from(player, eye, dig);
			if (sight.aim() != null) return dig;
			dig = sight.blocker();
		}
		return null;
	}

	/** The way from {@code place} to the nearest one that {@code fits} to get at the block. */
	public PathFinder.Result way(Grid grid, Pos place, Pos block, Predicate<Pos> fits) {
		return PathFinder.search(grid, place, new Around(block, player.blockInteractionRange(), fits),
			place.distance(block) > FAR ? PathFinder.MAX_VISITED : FEW_PLACES);
	}

	/** The way from {@code place} to the nearest one where the item comes to the player, at the latest once they have gone {@link #closer}. */
	public PathFinder.Result way(Grid grid, Pos place, ItemEntity item) {
		return way(grid, place, List.of(item));
	}

	/** The same where one of these items does. */
	private PathFinder.Result way(Grid grid, Pos place, List<ItemEntity> items) {
		List<Pos> middles = items.stream().map(item -> BlockSurroundings.pos(item.blockPosition())).distinct().toList();
		return PathFinder.search(grid, place, new Around(middles, BESIDE, p -> items.stream().anyMatch(item -> picksUp(p, grid.floor(p), item))), FEW_PLACES);
	}

	/**
	 * The item to go for next, or null: the one that the player gets to soonest on foot. As the crow flies, another one can be nearer that lies behind a wall,
	 * and with items on both sides of it they would go around its end for each of them.
	 *
	 * @param lying those to choose from, the nearest first
	 */
	public ItemEntity next(Grid grid, Pos place, Stream<ItemEntity> lying) {
		List<ItemEntity> items = lying.toList();
		ItemEntity soonest = soonest(grid, place, items);
		return soonest == null && !items.isEmpty() ? items.getFirst() : soonest;
	}

	/** The one of these items that the player gets to soonest on foot, or null when none is near enough to find that out. */
	public ItemEntity soonest(Grid grid, Pos place, List<ItemEntity> items) {
		if (items.size() <= 1) return items.isEmpty() ? null : items.getFirst();
		PathFinder.Result way = way(grid, place, items);
		Pos end = way.steps().isEmpty() ? place : way.steps().getLast();
		return way.found() ? items.stream().filter(item -> picksUp(end, grid.floor(end), item)).findFirst().orElse(null) : null;
	}

	/** Whether the item comes to a player in that place, which may still have to be dug and has a whole block below it. */
	public boolean picksUpOnceDug(Pos place, ItemEntity item) {
		return picksUp(place, place.y(), item);
	}

	private boolean picksUp(Pos place, double floor, ItemEntity item) {
		Vec3 middle = item.getBoundingBox().getCenter();
		Vec3 closest = new Vec3(Closer.closest(place.x(), middle.x), floor, Closer.closest(place.z(), middle.z));
		AABB body = player.getDimensions(Pose.STANDING).makeBoundingBox(closest);
		return ItemFlight.pickup(body.inflate(-Closer.SHORT, 0, -Closer.SHORT)).intersects(item.getBoundingBox());
	}

	/** What to do at the end of that way when the item has not come yet: a step closer to it. Null for a player who still has to walk there. */
	public Action closer(Pos place, PathFinder.Result way, ItemEntity item) {
		return way.steps().isEmpty() ? new StepCloser(player, place, item) : null;
	}
}
