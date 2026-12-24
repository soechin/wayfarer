package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.List;

/**
 * An item on its way, at the start of a game tick, to work out where it gets. Vanilla: {@code ItemEntity.tick} and {@code Entity.move}. Cost:
 * bouncing blocks, such as slime, count as others.
 *
 * @param landed whether it lies on the ground, or slides on it
 */
public record ItemFlight(Vec3 at, Vec3 speed, boolean landed) {
	/** Vanilla: {@code ItemEntity.getDefaultGravity}. */
	private static final double GRAVITY = 0.04;
	/** Vanilla: {@code Entity.getAirDrag}. */
	private static final double AIR_DRAG = 0.98;
	/** Vanilla: {@code Entity.getBlockPosBelowThatAffectsMyMovement}. */
	private static final double GROUND = 0.500001;
	/** Vanilla: slower than this it lies still, squared ({@code ItemEntity.tick}). */
	private static final double STILL = 1e-5;
	/** Vanilla: how close to the body of the player it has to be for them to pick it up, sideways and up or down ({@code Player.aiStep}). */
	private static final double PICKUP = 1;
	private static final double PICKUP_UP = 0.5;

	/** One that starts there. */
	public static ItemFlight from(Vec3 at, Vec3 speed) {
		return new ItemFlight(at, speed, false);
	}

	/** Where an item has to be for the player to pick it up. */
	public static AABB pickup(LocalPlayer player) {
		return player.getBoundingBox().inflate(PICKUP, PICKUP_UP, PICKUP);
	}

	/** The same item a tick later. */
	public ItemFlight next(Level level) {
		Vec3 falling = speed.add(0, -GRAVITY, 0);
		Vec3 moved = Entity.collideBoundingBox(CollisionContext.empty(), falling, box(), level, List.of());
		Vec3 there = at.add(moved);
		boolean lands = falling.y < 0 && moved.y != falling.y;
		double drag = lands ? AIR_DRAG * level.getBlockState(BlockPos.containing(there.subtract(0, GROUND, 0))).getBlock().getFriction() : AIR_DRAG;
		return new ItemFlight(there, new Vec3(moved.x == falling.x ? falling.x * drag : 0, moved.y == falling.y ? falling.y * AIR_DRAG : 0,
			moved.z == falling.z ? falling.z * drag : 0), lands);
	}

	/** Whether it has come to rest on the ground. */
	public boolean lies() {
		return landed && speed.horizontalDistanceSqr() < STILL;
	}

	/** Whether it is in water or lava. */
	public boolean inFluid(Level level) {
		BlockPos pos = BlockPos.containing(at);
		FluidState fluid = level.getFluidState(pos);
		return at.y < pos.getY() + fluid.getHeight(level, pos);
	}

	public AABB box() {
		return EntityTypes.ITEM.getDimensions().makeBoundingBox(at);
	}
}
