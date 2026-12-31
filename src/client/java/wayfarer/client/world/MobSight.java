package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.observe.SeenMob;
import wayfarer.core.observe.TameAnimal;

import java.util.stream.Stream;

/**
 * What the player sees of a mob from where they stand.
 *
 * @param aim      a point of it that the crosshair can meet and the hand can reach, or null
 * @param distance from the eyes to the nearest point of it that they can look at, in blocks
 * @param blocker  what is in front of it when it is near enough, such as {@code oak_fence at 1,2,3}; otherwise null
 */
public record MobSight(Vec3 aim, double distance, String blocker) {
	/** Looks at the middle of its body first, then at points to the sides, and last at the nearest one, which is in reach the longest. */
	public static MobSight of(LocalPlayer player, Entity mob) {
		return of(player, player.getEyePosition(), player.entityInteractionRange(), mob);
	}

	/** The same for a player who has their eyes there and reaches so far. */
	public static MobSight of(LocalPlayer player, Vec3 eye, double reach, Entity mob) {
		AABB body = mob.getBoundingBox();
		AABB inside = inside(mob);
		Vec3 nearest = new Vec3(Math.clamp(eye.x, inside.minX, inside.maxX), Math.clamp(eye.y, inside.minY, inside.maxY),
			Math.clamp(eye.z, inside.minZ, inside.maxZ));
		double distance = nearest.distanceTo(eye);
		if (distance >= reach) return new MobSight(null, distance, null);
		String blocker = null;
		for (Vec3 point : Stream.concat(points(body), Stream.of(nearest)).toList()) {
			Vec3 end = eye.add(point.subtract(eye).normalize().scale(reach));
			// As vanilla finds what is in the crosshair (LocalPlayer.pick): the nearest entity up to the first block.
			BlockHitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
			Vec3 until = block.getLocation();
			Entity met = Obstacle.between(player, eye, until);
			if (met == mob) return new MobSight(point, distance, null);
			if (blocker == null) blocker = met != null ? Obstacle.name(met) : block.getType() == HitResult.Type.MISS ? null
				: BlockSurroundings.name(player.level(), block.getBlockPos());
		}
		return new MobSight(null, distance, blocker);
	}

	private static Stream<Vec3> points(AABB body) {
		Vec3 size = new Vec3(body.getXsize(), body.getYsize(), body.getZsize());
		return Sight.POINTS.stream().map(part -> body.getCenter().add(part.multiply(size)));
	}

	/** Whether a player who has their eyes there sees any of it past the blocks in between, however far away it is. */
	public static boolean isOpen(LocalPlayer player, Vec3 eye, Entity mob) {
		return points(mob.getBoundingBox()).anyMatch(point ->
			player.level().clip(new ClipContext(eye, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS);
	}

	/** The part of its body that the player aims at, which leaves out the rim. */
	public static AABB inside(Entity mob) {
		AABB body = mob.getBoundingBox();
		return AABB.ofSize(body.getCenter(), 2 * Sight.ASIDE * body.getXsize(), 2 * Sight.ASIDE * body.getYsize(), 2 * Sight.ASIDE * body.getZsize());
	}

	/**
	 * How far the player reaches level with the ground to something as high up as the mob; 0 when it is too far above or below them.
	 *
	 * @param higher how much higher than now they are then
	 */
	public static double reachBeside(LocalPlayer player, Entity mob, double higher) {
		AABB inside = inside(mob);
		double eyes = player.getEyeY() + higher;
		double above = eyes - Math.clamp(eyes, inside.minY, inside.maxY);
		double range = player.entityInteractionRange();
		return Math.sqrt(Math.max(0, range * range - above * above));
	}

	/** The same for the rules, which do not need to know where to aim. */
	public SeenMob seen(Entity mob) {
		return new SeenMob(BlockSurroundings.text(mob.blockPosition()), distance, aim != null, blocker);
	}

	/** The kind of entity with this id, with or without {@code minecraft:}, or null if there is none. */
	public static EntityType<?> kind(String id) {
		Identifier key = Identifier.tryParse(id);
		return key == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
	}

	/** The id of a kind of mob as the AI is told it, without {@code minecraft:}. */
	public static String id(EntityType<?> kind) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(kind).toShortString();
	}

	/**
	 * The id of a mob, with what sets it apart from others of its kind in brackets: for a villager the profession, because it decides what they trade
	 * ({@code villager[farmer]}), and for a tame animal whether it is the player's own, for example ({@code wolf[yours,sitting]}).
	 */
	public static String kind(LocalPlayer player, Mob mob) {
		String more = mob instanceof Villager villager ? Professions.of(villager) : Nearby.isTame(mob) ? tame(player, mob).text() : null;
		return id(mob.getType()) + (more == null ? "" : "[" + more + "]");
	}

	private static TameAnimal tame(LocalPlayer player, Mob mob) {
		return new TameAnimal(Nearby.isOwn(player, mob), mob instanceof TamableAnimal pet && pet.isInSittingPose(), mob.getHealth(), mob.getMaxHealth());
	}
}
