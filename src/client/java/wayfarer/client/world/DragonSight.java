package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/** The ender dragon that the player knows of. Client thread only. */
public record DragonSight(EnderDragon entity) {
	/** Vanilla: how far away the server tells of it ({@code EntityTypes.ENDER_DRAGON} with 10 chunks). */
	private static final double KNOWN = 10 * 16;

	/** The nearest one, or null. */
	public static DragonSight of(LocalPlayer player) {
		return player.level().getEntitiesOfClass(EnderDragon.class, player.getBoundingBox().inflate(KNOWN), one -> !one.isRemoved()).stream()
			.min(Comparator.comparing(player::distanceToSqr)).map(DragonSight::new).orElse(null);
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
