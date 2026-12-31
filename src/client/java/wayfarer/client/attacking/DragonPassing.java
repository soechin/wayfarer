package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.DragonSight;
import wayfarer.core.shooting.Motion;
import wayfarer.core.shooting.Motion.Point;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Sees when an ender dragon flies at the player. Client thread only. */
final class DragonPassing {
	/** Vanilla: a shield stops what comes from where the head faces ({@code LivingEntity.applyItemBlocking}), and that follows a look a tick later ({@code Player.aiStep}). */
	private static final int LATE = Motion.LATE + 1;

	private final Map<EnderDragon, Motion> motions = new HashMap<>();
	/** In which tick of the player this was asked last. */
	private int asked;

	/**
	 * Where one is by now that flies and touches the player within so many ticks when it goes on as it does, or null. To be asked in every tick, because how fast it
	 * is shows only over some of them, see {@link Motion}; after a break that begins again.
	 */
	Vec3 next(LocalPlayer player, int ticks) {
		if (player.tickCount != asked + 1) motions.clear();
		asked = player.tickCount;
		Set<EnderDragon> dragons = player.level().dragonParts().stream().map(part -> part.parentMob).collect(Collectors.toSet());
		motions.keySet().retainAll(dragons);
		for (EnderDragon dragon : dragons) motions.computeIfAbsent(dragon, _ -> new Motion()).add(dragon.getX(), dragon.getY(), dragon.getZ());
		for (EnderDragon dragon : dragons) {
			Vec3 place = vec(motions.get(dragon).place());
			Vec3 drift = vec(motions.get(dragon).drift());
			if (DragonSight.passes(dragon, place, drift.scale(LATE + ticks), player.getBoundingBox())) return place.add(drift.scale(LATE));
		}
		return null;
	}

	private static Vec3 vec(Point point) {
		return new Vec3(point.x(), point.y(), point.z());
	}
}
