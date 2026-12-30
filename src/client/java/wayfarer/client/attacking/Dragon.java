package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.DragonSight;
import wayfarer.client.world.MobSight;
import wayfarer.core.attacking.DragonProgress;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The ender dragon as the player fights it by hand. Vanilla: it cannot be hit as a whole, but in each of its parts, and a hit counts in full only at its head and
 * its neck ({@code EnderDragon.hurt}). Client thread only.
 */
record Dragon(LocalPlayer player, EnderDragon entity) {
	/** Vanilla: how near to its head and its neck it hurts, also while it sits ({@code EnderDragon.aiStep}). */
	private static final double TOUCHES = 1;

	/** Vanilla: the names of its head and its neck ({@code EnderDragon}). */
	private static final Set<String> VITAL = Set.of("head", "neck");

	/** A part of it that the player can hit, and where to look for that. */
	record Hit(EnderDragonPart part, Vec3 aim) {
	}

	/** The nearest one that the player knows of, or null. */
	static Dragon around(LocalPlayer player) {
		DragonSight sight = DragonSight.of(player);
		return sight == null ? null : new Dragon(player, sight.entity());
	}

	DragonProgress.Dragon doing() {
		if (entity.isRemoved()) return DragonProgress.Dragon.GONE;
		EnderDragonPhase<?> phase = entity.getPhaseManager().getCurrentPhase().getPhase();
		if (entity.isDeadOrDying()) return DragonProgress.Dragon.DEAD;
		if (phase == EnderDragonPhase.DYING) return DragonProgress.Dragon.DIES;
		if (entity.getPhaseManager().getCurrentPhase().isSitting()) return DragonProgress.Dragon.SITS;
		return phase == EnderDragonPhase.LANDING || phase == EnderDragonPhase.LANDING_APPROACH ? DragonProgress.Dragon.LANDS : DragonProgress.Dragon.FLIES;
	}

	/** Around where it lands. */
	BlockPos middle() {
		return new DragonSight(entity).middle();
	}

	List<EnderDragonPart> parts() {
		return List.of(entity.getSubEntities());
	}

	/** Its head or its neck, where a hit counts in full, when a player who has their eyes there and reaches so far can hit one of them, or null. */
	Hit vital(Vec3 eye, double reach) {
		return first(vital(), eye, reach);
	}

	/** The same with any other part of it when that is not possible. */
	Hit any(Vec3 eye, double reach) {
		Hit vital = vital(eye, reach);
		return vital == null ? first(parts().stream(), eye, reach) : vital;
	}

	/** Whether it hurts who stands there while it sits. */
	boolean touches(AABB body) {
		return vital().anyMatch(part -> part.getBoundingBox().inflate(TOUCHES).intersects(body));
	}

	/** Whether a hit there counts in full. */
	static boolean isVital(EnderDragonPart part) {
		return VITAL.contains(part.name);
	}

	private Stream<EnderDragonPart> vital() {
		return parts().stream().filter(Dragon::isVital);
	}

	private Hit first(Stream<EnderDragonPart> parts, Vec3 eye, double reach) {
		return parts.map(part -> new Hit(part, MobSight.of(player, eye, reach, part).aim())).filter(hit -> hit.aim() != null).findFirst().orElse(null);
	}
}
