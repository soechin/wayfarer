package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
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
	/** Vanilla: {@code ItemEntity.getBlockPosBelowThatAffectsMyMovement}. */
	private static final double GROUND = 0.999999;
	/**
	 * Vanilla: deeper than this in water, it does not fall but rises slowly, and loses speed ({@code ItemEntity.setUnderwaterMovement}). Cost: in
	 * lava it is taken to do the same.
	 */
	private static final double FLOATS = 0.1;
	private static final double BUOYANCY = 5e-4;
	private static final double RISING = 0.06;
	private static final double WATER_DRAG = 0.99;
	/** Vanilla: slower than this it lies still, squared ({@code ItemEntity.tick}). */
	private static final double STILL = 1e-5;
	/** Vanilla: how close to the body of the player it has to be for them to pick it up, sideways and up or down ({@code Player.aiStep}). */
	private static final double PICKUP = 1;
	private static final double PICKUP_UP = 0.5;

	/** One that starts there. */
	public static ItemFlight from(Vec3 at, Vec3 speed) {
		return new ItemFlight(at, speed, false);
	}

	/** One that is in the world. */
	public static ItemFlight of(ItemEntity item) {
		return new ItemFlight(item.position(), item.getDeltaMovement(), item.onGround());
	}

	/**
	 * Where an item has to be for the player to pick it up. Vanilla: one who rides reaches around what they ride, too, but no farther up or down
	 * ({@code Player.aiStep}).
	 */
	public static AABB pickup(LocalPlayer player) {
		return pickup(player, player.getBoundingBox());
	}

	private static AABB pickup(LocalPlayer player, AABB body) {
		Entity ridden = player.getVehicle();
		return ridden == null || ridden.isRemoved() ? pickup(body) : body.minmax(ridden.getBoundingBox()).inflate(PICKUP, 0, PICKUP);
	}

	/** The same for a player on foot whose body is there. */
	public static AABB pickup(AABB body) {
		return body.inflate(PICKUP, PICKUP_UP, PICKUP);
	}

	/**
	 * Whether the item is where the player picks it up, or gone. Who sneaks does not reach so high up, but stands upright again as soon as they have nothing
	 * else to do. Cost: who has no room for that waits for it in vain.
	 */
	public static boolean comesTo(LocalPlayer player, ItemEntity item) {
		AABB upright = player.getDimensions(Pose.STANDING).makeBoundingBox(player.position());
		return item.isRemoved() || pickup(player, upright).intersects(item.getBoundingBox());
	}

	/** The same item a tick later. */
	public ItemFlight next(Level level) {
		Vec3 falling = depth(level) > FLOATS ? new Vec3(speed.x * WATER_DRAG, speed.y + (speed.y < RISING ? BUOYANCY : 0), speed.z * WATER_DRAG)
			: speed.add(0, -GRAVITY, 0);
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
		return depth(level) > 0;
	}

	/** Whether it has come up to the surface of water or lava, around which it goes up and down from then on. What falls in is faster. */
	public boolean floats(Level level) {
		return inFluid(level) && depth(level) <= FLOATS && speed.y > -GRAVITY;
	}

	/** How far it is below the surface of water or lava; 0 or less when it is not in any. */
	private double depth(Level level) {
		BlockPos pos = BlockPos.containing(at);
		if (level.getFluidState(pos).isEmpty()) return 0;
		while (!level.getFluidState(pos.above()).isEmpty()) pos = pos.above();
		return pos.getY() + level.getFluidState(pos).getHeight(level, pos) - at.y;
	}

	public AABB box() {
		return EntityTypes.ITEM.getDimensions().makeBoundingBox(at);
	}
}
