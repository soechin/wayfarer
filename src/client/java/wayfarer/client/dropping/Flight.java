package wayfarer.client.dropping;


import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.List;
import java.util.stream.DoubleStream;

/**
 * Works out where an item comes to rest that the player throws from where they stand. Vanilla: how it starts is in
 * {@code LivingEntity.createItemStackToDrop}, how it goes on in {@code ItemEntity.tick} and {@code Entity.move}.
 *
 * <p>Cost: it ends where it meets water, although it floats on from there, and bouncing blocks, such as slime, count as others.
 */
final class Flight {
	/** Vanilla: {@code createItemStackToDrop}, as are the next two. */
	private static final double BELOW_EYES = 0.3;
	private static final double SPEED = 0.3;
	private static final double LIFT = 0.1;
	/**
	 * Vanilla: up to 0.1 more or less lift, the difference of two random numbers, so mostly little. Design choice: counts on up to 0.05, with
	 * which the player can still throw something up a stairway that they have dug. Derived: 0.5 * 0.5 / 2 = 12.5% of all throws have less
	 * lift than that. Cost: those can fall short of an edge or a step and come back. The push to the side, of 0.02 at most, is left out.
	 */
	private static final double CHANCE = 0.05;
	/** Vanilla: {@code ItemEntity.getDefaultGravity}. */
	private static final double GRAVITY = 0.04;
	/** Vanilla: {@code Entity.getAirDrag}. */
	private static final double AIR_DRAG = 0.98;
	/** Vanilla: {@code Entity.getBlockPosBelowThatAffectsMyMovement}. */
	private static final double GROUND = 0.500001;
	/** Vanilla: slower than this it lies still, squared ({@code ItemEntity.tick}). */
	private static final double STILL = 1e-5;
	/** Vanilla: the player can pick it up after 40 ticks ({@code createItemStackToDrop}). What still moves then has fallen far or slides on ice. */
	private static final int MAX_TICKS = 40;
	/** Vanilla: how close to the body of the player it has to be for them to pick it up, sideways and up or down ({@code Player.aiStep}). */
	private static final double PICKUP = 1;
	private static final double PICKUP_UP = 0.5;
	/**
	 * Design choice: a quarter of a block more, for the push to the side and because the player hardly ever stands quite still. Cost:
	 * refuses some places that would do. Half a block would refuse a stairway.
	 */
	private static final double MARGIN = 0.25;

	private final Level level;
	private final Vec3 hand;
	private final AABB pickup;

	Flight(LocalPlayer player) {
		level = player.level();
		hand = player.getEyePosition().subtract(0, BELOW_EYES, 0);
		pickup = player.getBoundingBox().inflate(PICKUP + MARGIN, PICKUP_UP, PICKUP + MARGIN);
	}

	/** The point from which it is thrown. */
	Vec3 hand() {
		return hand;
	}

	/** Where it comes to rest without any chance in it. */
	Vec3 end(Vec3 look) {
		return end(look, 0);
	}

	/** Whether the player would pick it up again. What falls into lava burns before that. */
	boolean comesBack(Vec3 look) {
		return DoubleStream.of(-CHANCE, 0, CHANCE).mapToObj(chance -> end(look, chance))
			.anyMatch(end -> box(end).intersects(pickup) && !level.getBlockState(BlockPos.containing(end)).is(Blocks.LAVA));
	}

	private Vec3 end(Vec3 look, double chance) {
		Vec3 at = hand;
		Vec3 speed = look.scale(SPEED).add(0, LIFT + chance, 0);
		for (int tick = 0; tick < MAX_TICKS; tick++) {
			speed = speed.add(0, -GRAVITY, 0);
			Vec3 moved = Entity.collideBoundingBox(CollisionContext.empty(), speed, box(at), level, List.of());
			at = at.add(moved);
			if (inFluid(at)) return at;
			boolean landed = speed.y < 0 && moved.y != speed.y;
			double drag = landed ? AIR_DRAG * level.getBlockState(BlockPos.containing(at.subtract(0, GROUND, 0))).getBlock().getFriction() : AIR_DRAG;
			speed = new Vec3(moved.x == speed.x ? speed.x * drag : 0, moved.y == speed.y ? speed.y * AIR_DRAG : 0, moved.z == speed.z ? speed.z * drag : 0);
			if (landed && speed.horizontalDistanceSqr() < STILL) return at;
		}
		return at;
	}

	private boolean inFluid(Vec3 at) {
		BlockPos pos = BlockPos.containing(at);
		FluidState fluid = level.getFluidState(pos);
		return at.y < pos.getY() + fluid.getHeight(level, pos);
	}

	private static AABB box(Vec3 at) {
		return EntityTypes.ITEM.getDimensions().makeBoundingBox(at);
	}
}
