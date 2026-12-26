package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.observe.SeenMob;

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
		Vec3 eye = player.getEyePosition();
		AABB body = mob.getBoundingBox();
		Vec3 size = new Vec3(body.getXsize(), body.getYsize(), body.getZsize());
		AABB inside = inside(mob);
		Vec3 nearest = new Vec3(Math.clamp(eye.x, inside.minX, inside.maxX), Math.clamp(eye.y, inside.minY, inside.maxY),
			Math.clamp(eye.z, inside.minZ, inside.maxZ));
		double distance = nearest.distanceTo(eye);
		if (distance >= player.entityInteractionRange()) return new MobSight(null, distance, null);
		String blocker = null;
		for (Vec3 point : Stream.concat(Sight.POINTS.stream().map(part -> body.getCenter().add(part.multiply(size))), Stream.of(nearest)).toList()) {
			Vec3 end = eye.add(point.subtract(eye).normalize().scale(player.entityInteractionRange()));
			// As vanilla finds what is in the crosshair (LocalPlayer.pick): the nearest entity up to the first block.
			BlockHitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
			Vec3 until = block.getLocation();
			EntityHitResult met = ProjectileUtil.getEntityHitResult(player, eye, until, new AABB(eye, until).inflate(1), EntitySelector.CAN_BE_PICKED,
				until.distanceToSqr(eye));
			if (met != null && met.getEntity() == mob) return new MobSight(point, distance, null);
			if (blocker == null) blocker = met != null ? name(met.getEntity()) : block.getType() == HitResult.Type.MISS ? null
				: BlockSurroundings.name(player.level(), block.getBlockPos());
		}
		return new MobSight(null, distance, blocker);
	}

	/** The part of its body that the player aims at, which leaves out the rim. */
	public static AABB inside(Entity mob) {
		AABB body = mob.getBoundingBox();
		return AABB.ofSize(body.getCenter(), 2 * Sight.ASIDE * body.getXsize(), 2 * Sight.ASIDE * body.getYsize(), 2 * Sight.ASIDE * body.getZsize());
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

	/** The id of a mob, and for a villager with a profession that as well, because it decides what they trade: {@code villager[farmer]}. */
	public static String kind(Mob mob) {
		String profession = mob instanceof Villager villager ? Professions.of(villager) : null;
		return id(mob.getType()) + (profession == null ? "" : "[" + profession + "]");
	}

	private static String name(Entity entity) {
		return id(entity.getType()) + " at " + BlockSurroundings.text(entity.blockPosition());
	}
}
