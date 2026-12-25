package wayfarer.client.fishing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ItemFlight;
import wayfarer.core.fishing.Bobber;
import wayfarer.core.fishing.FishRules;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.DoubleStream;

/** Finds water into which a cast gets from where the player stands. */
final class Waters {
	/**
	 * How the player has to look for the cast.
	 *
	 * @param look     how far down and which way, or null if there is no water for it
	 * @param treasure whether treasure can be caught there
	 * @param answer   why there is no water, or null
	 */
	record Found(Vec2 look, boolean treasure, ToolResult answer) {
		private static Found none(ToolResult answer) {
			return new Found(null, false, answer);
		}
	}

	/** Vanilla: the speed at which a catch comes, for each block of the way to the player, and up ({@code FishingHook.retrieve}). */
	private static final double PULL = 0.1;
	private static final double LIFT = 0.08;
	/**
	 * How far below the surface a catch starts, in blocks: what bites pulls the bobber down. Measured on the server, 60 times: 0.3 to 0.5 in its
	 * first tick, 0.6 to 0.8 in the second, in which a server on the same computer hears of the click, and 1.0 on average in the fourth.
	 * Design choice: from any depth up to that after 0.2 seconds the catch has to get to the player. It has farther to go from below, but is
	 * faster, too. Cost: some water near a bank is passed over that would do on such a server.
	 */
	private static final List<Double> DEPTHS = List.of(0.3, 0.6, 1.0);
	/**
	 * Measured: a catch is with the player after 11 ticks at most. Design choice: one that is not there after 2 seconds does not come any more.
	 * Cost: none.
	 */
	private static final int CATCH_TICKS = 40;
	/**
	 * Vanilla: treasure is only where the bobber is in open water, which is 2 blocks to each side of it, 1 below and 2 above
	 * ({@code FishingHook.calculateOpenWater}).
	 */
	private static final int ASIDE = 2;
	private static final int ABOVE = 2;
	/**
	 * Derived: what bites pulls the bobber up to 1 block down before it is reeled in, see {@link #DEPTHS}, and the server looks again in every
	 * tick. Cost: water that is only 2 blocks deep counts as without treasure, though a server that is near could still bring some. For one that
	 * hears of the click after more than 0.2 seconds, 3 blocks can be too few.
	 */
	private static final int BELOW = 2;

	private final Level level;
	private final Vec3 eyes;
	private final Vec3 feet;
	private final AABB pickup;

	private Waters(LocalPlayer player) {
		level = player.level();
		eyes = player.getEyePosition();
		feet = player.position();
		pickup = ItemFlight.pickup(player);
	}

	/**
	 * The nearest water that the bobber gets into, whatever chance does to its speed, and from which a catch gets to the player. Where treasure
	 * can be caught comes first. Measured: of 588 catches from rivers and ponds of 2 to 12 blocks, with the player up to 7 blocks above the water,
	 * 581 did. It took 1.5 milliseconds, and 11 at most. Cost: there is no fishing from where a catch would only sometimes get past the bank.
	 */
	static Found find(LocalPlayer player) {
		if (!player.isPassenger() && !BlockSurroundings.stands(player) || player.isUnderWater()) return Found.none(FishRules.noFooting());
		Waters waters = new Waters(player);
		List<BlockPos> near = waters.near();
		if (near.isEmpty()) return Found.none(FishRules.noWater());
		return near.stream().filter(waters::hasTreasure).map(waters::look).filter(look -> waters.isGood(look, waters::hasTreasure)).findFirst()
			.map(look -> new Found(look, true, null))
			.or(() -> near.stream().map(waters::look).filter(look -> waters.isGood(look, _ -> true)).findFirst().map(look -> new Found(look, false, null)))
			.orElseGet(() -> Found.none(FishRules.noWay(BlockSurroundings.text(near.getFirst()))));
	}

	/** All water in reach whose surface is no higher than the eyes, the nearest first. */
	private List<BlockPos> near() {
		BlockPos head = BlockPos.containing(eyes);
		int reach = Bobber.REACH;
		return BlockPos.betweenClosedStream(head.offset(-reach, -reach, -reach), head.offset(reach, 0, reach)).filter(this::isSurface).map(BlockPos::immutable)
			.filter(pos -> way(pos).horizontalDistance() <= reach && way(pos).y <= 0).sorted(Comparator.comparingDouble(pos -> way(pos).lengthSqr())).toList();
	}

	/** From the eyes to where the bobber gets into the water there. Vanilla: that begins at the top of its block ({@code FishingHook.tick}). */
	private Vec3 way(BlockPos water) {
		return Vec3.atBottomCenterOf(water.above()).subtract(eyes);
	}

	private Vec2 look(BlockPos water) {
		Vec3 way = way(water);
		return new Vec2(Bobber.pitch(way.horizontalDistance(), -way.y), way.rotation().y);
	}

	/**
	 * Whether a bobber can come to rest in the block: a source of water with nothing on it. Flowing water would carry it away, and on a lily pad
	 * it lies.
	 */
	private boolean isSurface(BlockPos pos) {
		FluidState fluid = level.getFluidState(pos);
		return fluid.isSourceOfType(Fluids.WATER) && level.getFluidState(pos.above()).isEmpty() && isOpen(pos) && isOpen(pos.above());
	}

	/**
	 * Whether the water there carries along what floats in it, such as to a bank that holds back the catch. Vanilla: a source does so, too, with lower
	 * water beside it ({@code FlowingFluid.getFlow}).
	 */
	private boolean flows(BlockPos water) {
		return level.getFluidState(water).getFlow(level, water).lengthSqr() > 0;
	}

	private boolean isOpen(BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	/** Whether the player can have treasure from there, when the bobber floats in the block. */
	private boolean hasTreasure(BlockPos water) {
		return BlockPos.betweenClosedStream(water.offset(-ASIDE, -BELOW, -ASIDE), water.offset(ASIDE, 0, ASIDE))
			.allMatch(pos -> level.getFluidState(pos).isSourceOfType(Fluids.WATER) && isOpen(pos))
			&& BlockPos.betweenClosedStream(water.offset(-ASIDE, 1, -ASIDE), water.offset(ASIDE, ABOVE, ASIDE))
			.allMatch(pos -> level.isEmptyBlock(pos) || level.getBlockState(pos).is(Blocks.LILY_PAD));
	}

	private boolean isGood(Vec2 look, Predicate<BlockPos> water) {
		return DoubleStream.of(-Bobber.CHANCE, 0, Bobber.CHANCE).mapToObj(chance -> rest(look, chance))
			.allMatch(rest -> rest != null && water.test(BlockPos.containing(rest)) && brings(rest));
	}

	/** Where the bobber comes to rest in water, or null if it does not. */
	private Vec3 rest(Vec2 look, double chance) {
		Vec3 ahead = Vec3.directionFromRotation(0, look.y);
		Bobber bobber = Bobber.cast(look.x, chance);
		Vec3 at = place(ahead, bobber.along(), bobber.up());
		if (!level.noCollision(box(at))) return null;
		while (at.y > level.getMinY()) {
			BlockPos in = BlockPos.containing(at);
			if (level.getFluidState(in).is(Fluids.WATER)) {
				// The bank may stop it.
				Vec3 rest = at.add(moved(at, place(ahead, bobber.rest(), bobber.up())));
				BlockPos water = BlockPos.containing(rest);
				if (flows(in) || flows(water) || !isSurface(water)) return null;
				return rest.with(Direction.Axis.Y, water.getY() + level.getFluidState(water).getOwnHeight());
			}
			bobber = bobber.next();
			Vec3 to = place(ahead, bobber.along(), bobber.up());
			if (!moved(at, to).equals(to.subtract(at))) return null;
			at = to;
		}
		return null;
	}

	/** Whether a catch gets to the player from below the bobber when that rests there. */
	private boolean brings(Vec3 bobber) {
		return DEPTHS.stream().map(depth -> bobber.add(moved(bobber, bobber.subtract(0, depth, 0)))).allMatch(this::comes);
	}

	private boolean comes(Vec3 from) {
		Vec3 way = feet.subtract(from);
		ItemFlight item = ItemFlight.from(from, way.scale(PULL).add(0, Math.sqrt(way.length()) * LIFT, 0));
		for (int tick = 0; tick < CATCH_TICKS; tick++) {
			if (item.box().intersects(pickup)) return true;
			item = item.next(level);
		}
		return false;
	}

	private Vec3 place(Vec3 ahead, double along, double up) {
		return eyes.add(ahead.scale(along)).add(0, up, 0);
	}

	/** How far the bobber gets on the way from one place to the other, until a block stops it. */
	private Vec3 moved(Vec3 from, Vec3 to) {
		return Entity.collideBoundingBox(CollisionContext.empty(), to.subtract(from), box(from), level, List.of());
	}

	private static AABB box(Vec3 at) {
		return EntityTypes.FISHING_BOBBER.getDimensions().makeBoundingBox(at);
	}
}
