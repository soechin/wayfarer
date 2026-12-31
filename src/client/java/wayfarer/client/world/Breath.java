package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.nav.Fumes;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.stream.Stream;

/**
 * Where dragon's breath hurts around the player, as it is now, and where a fireball of the ender dragon is about to leave some. Vanilla: whoever stands in such a cloud
 * is hurt once a second ({@code DragonSittingFlamingPhase} and {@code DragonFireball}). What another cloud does the client does not know. Client thread only.
 */
public record Breath(List<Cloud> clouds) {
	/** Vanilla: how far from the player the middle of a cloud can be that reaches them ({@code AreaEffectCloud.MAX_RADIUS}). */
	private static final int MOST_RADIUS = 32;
	/** Vanilla: how far one reaches in the end that a fireball has left, which begins with 3 blocks ({@code DragonFireball.onHit}). */
	public static final int GROWN = 7;
	/** Vanilla: how far away the server tells of a fireball ({@code EntityTypes.DRAGON_FIREBALL} with 4 chunks). */
	private static final int KNOWN = 4 * 16;
	/** Vanilla: a fireball leaves its cloud right at somebody who is so near to where it hits, to a side and in height ({@code DragonFireball.onHit}). */
	private static final int FINDS = 4;
	private static final int FINDS_UP = 2;
	/** Design choice: how far from its rim the player rather stands, because they do not stop at an exact point. Cost: a step more. */
	private static final double ASIDE = 0.3;

	/** One that is there, or that comes. */
	private record Cloud(Vec3 middle, double radius, double bottom, double top) {
		static Cloud of(AreaEffectCloud cloud) {
			return new Cloud(cloud.position(), cloud.getRadius(), cloud.getBoundingBox().minY, cloud.getBoundingBox().maxY);
		}

		/** Where the fireball hits a block, or null. Vanilla: it flies straight on ({@code AbstractHurtingProjectile}). */
		static Cloud of(DragonFireball ball) {
			Vec3 from = ball.position();
			BlockHitResult hit = ball.level().clip(new ClipContext(from, from.add(ball.getDeltaMovement().normalize().scale(KNOWN)), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, ball));
			Vec3 at = hit.getLocation();
			return hit.getType() == HitResult.Type.MISS ? null : new Cloud(at, FINDS, at.y - FINDS_UP, at.y + FINDS_UP);
		}

		/** Vanilla: the middle of the body counts, and its feet can be above it ({@code AreaEffectCloud.serverTick}). */
		boolean reaches(AABB body, double least, double aside) {
			return body.minY < top && body.maxY > bottom && middle.subtract(body.getCenter()).horizontalDistance() <= Math.max(least, radius) + aside;
		}
	}

	/** @param within how far away places can be that are asked for, in blocks */
	public static Breath around(LocalPlayer player, double within) {
		Stream<Cloud> clouds = player.level().getEntitiesOfClass(AreaEffectCloud.class, player.getBoundingBox().inflate(within + MOST_RADIUS),
			cloud -> cloud.getParticle().getType() == ParticleTypes.DRAGON_BREATH).stream().map(Cloud::of);
		Stream<Cloud> coming = player.level().getEntitiesOfClass(DragonFireball.class, player.getBoundingBox().inflate(KNOWN)).stream().map(Cloud::of)
			.filter(cloud -> cloud != null);
		return new Breath(Stream.concat(clouds, coming).toList());
	}

	/** Whether the player is in it now, or is about to be when they stay. */
	public static boolean hurts(LocalPlayer player) {
		return around(player, 0).clouds.stream().anyMatch(cloud -> cloud.reaches(player.getBoundingBox(), 0, 0));
	}

	/**
	 * Whether it would hurt a player who stands there, or nearly.
	 *
	 * @param stays whether they want to stay there, also when it has grown. Cost: a cloud that does not grow counts as if it did, because the client does not know that
	 */
	public boolean reaches(LocalPlayer player, Grid grid, Pos place, boolean stays) {
		double floor = grid.floor(place);
		return !Double.isNaN(floor) && reaches(player, place, floor, stays ? GROWN : 0);
	}

	/** The same for whoever looks for a way there. Without a floor the feet are at the bottom of the block, as when the player hangs or digs there, or places a block. */
	public Fumes fumes(LocalPlayer player, Grid grid) {
		if (clouds.isEmpty()) return Fumes.NONE;
		return feet -> {
			double floor = grid.floor(feet);
			return reaches(player, feet, Double.isNaN(floor) ? feet.y() : floor, 0);
		};
	}

	private boolean reaches(LocalPlayer player, Pos place, double floor, double least) {
		AABB body = player.getDimensions(Pose.STANDING).makeBoundingBox(place.x() + 0.5, floor, place.z() + 0.5);
		return clouds.stream().anyMatch(cloud -> cloud.reaches(body, least, ASIDE));
	}
}
