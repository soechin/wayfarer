package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.Set;

/** The ender dragon that the player knows of. Client thread only. */
public record DragonSight(EnderDragon entity) {
	/** Vanilla: how far away the server tells of it ({@code EntityTypes.ENDER_DRAGON} with 10 chunks). */
	private static final double KNOWN = 10 * 16;
	/** Vanilla: the names of its head and its neck, the parts that hurt, and where a hit counts in full ({@code EnderDragon}). */
	private static final Set<String> VITAL = Set.of("head", "neck");
	/** Vanilla: how near to them it hurts, also while it sits ({@code EnderDragon.aiStep}). */
	private static final double TOUCHES = 1;
	/**
	 * Vanilla: the name of each of its wings, which throw whoever is near to them, but not while it sits, and how near that is, to a side, up and down
	 * ({@code EnderDragon.aiStep}).
	 */
	private static final String WING = "wing";
	private static final double WING_ASIDE = 4;
	private static final double WING_ABOVE = 0;
	private static final double WING_BELOW = 4;

	/** The nearest one, or null. */
	public static DragonSight of(LocalPlayer player) {
		return player.level().getEntitiesOfClass(EnderDragon.class, player.getBoundingBox().inflate(KNOWN), one -> !one.isRemoved()).stream()
			.min(Comparator.comparing(player::distanceToSqr)).map(DragonSight::new).orElse(null);
	}

	/** Whether that is its head or its neck. */
	public static boolean isVital(EnderDragonPart part) {
		return VITAL.contains(part.name);
	}

	/** Whether a dragon that sits hurts whoever is there. One that flies is somewhere else before anybody has walked around it. */
	static boolean touches(Level level, AABB body) {
		for (EnderDragonPart part : level.dragonParts()) {
			if (isVital(part) && part.parentMob.getPhaseManager().getCurrentPhase().isSitting() && part.getBoundingBox().inflate(TOUCHES).intersects(body)) return true;
		}
		return false;
	}

	/**
	 * Whether it flies and touches whoever is there when it goes on from that place along that way. The one that sits is left out: it only hurts who goes to its
	 * head.
	 */
	public static boolean passes(EnderDragon dragon, Vec3 from, Vec3 way, AABB body) {
		if (dragon.isDeadOrDying() || dragon.getPhaseManager().getCurrentPhase().isSitting()) return false;
		for (EnderDragonPart part : dragon.getSubEntities()) {
			AABB reach = reach(part);
			if (reach != null && reach.move(from.subtract(dragon.position())).expandTowards(way).intersects(body)) return true;
		}
		return false;
	}

	/** Where that part of one that flies hurts, or null for one that does not. */
	private static AABB reach(EnderDragonPart part) {
		AABB box = part.getBoundingBox();
		if (isVital(part)) return box.inflate(TOUCHES);
		return part.name.equals(WING) ? new AABB(box.minX - WING_ASIDE, box.minY - WING_BELOW, box.minZ - WING_ASIDE,
			box.maxX + WING_ASIDE, box.maxY + WING_ABOVE, box.maxZ + WING_ASIDE) : null;
	}

	/** Around where it lands. */
	public BlockPos middle() {
		return EnderDragonFight.getPodiumLocation(entity.getFightOrigin());
	}

	/** How many blocks to a side the player is away from that. */
	public double away(LocalPlayer player) {
		return Vec3.atBottomCenterOf(middle()).subtract(player.position()).horizontalDistance();
	}
}
