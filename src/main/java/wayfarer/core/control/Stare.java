package wayfarer.core.control;

import java.util.List;

/**
 * Where the player looks instead, up or down, so that no enderman gets angry because they look it in the eyes. Vanilla: it does when the angle between their look and
 * its eyes is small enough, and the farther away it is, the smaller that is ({@code LivingEntity.isLookingAtMe}). Angles are as Minecraft counts them.
 */
public final class Stare {
	/** Vanilla: what {@code Enderman.isBeingStaredBy} allows, which is so much for one block away. */
	private static final double VANILLA = 0.025;
	/**
	 * Design choice, as in blockagent ({@code Gaze.TOLERANCE}): twice of that, which is 1.4 times the angle, because the server has the enderman some ticks farther on
	 * than the client. Cost: they look aside a little more than they have to.
	 */
	private static final double KEPT = 2 * VANILLA;
	/** Design choice: how exactly the look is found, in degrees. Cost: up to so much more than it takes. */
	private static final int STEP = 1;
	private static final int STRAIGHT_DOWN = 90;

	/** Where the eyes of an enderman are, seen from those of the player. */
	public record Eyes(double x, double y, double z) {
		private boolean meets(double lookX, double lookY, double lookZ) {
			double away = Math.sqrt(x * x + y * y + z * z);
			return x * lookX + y * lookY + z * lookZ > away - KEPT;
		}
	}

	private Stare() {
	}

	/** How far down to look so that this meets none of these eyes: as wanted if possible, or else the nearest, rather lower. As wanted, too, when all others meet some. */
	public static float pitch(float yaw, float wanted, List<Eyes> endermen) {
		if (isFree(yaw, wanted, endermen)) return wanted;
		for (int aside = STEP; aside <= 2 * STRAIGHT_DOWN; aside += STEP) {
			float down = wanted + aside;
			if (down <= STRAIGHT_DOWN && isFree(yaw, down, endermen)) return down;
			float up = wanted - aside;
			if (up >= -STRAIGHT_DOWN && isFree(yaw, up, endermen)) return up;
		}
		return wanted;
	}

	/** Vanilla: {@code Entity.calculateViewVector}. */
	private static boolean isFree(float yaw, float pitch, List<Eyes> endermen) {
		double aside = Math.toRadians(yaw);
		double down = Math.toRadians(pitch);
		double x = -Math.sin(aside) * Math.cos(down);
		double y = -Math.sin(down);
		double z = Math.cos(aside) * Math.cos(down);
		return endermen.stream().noneMatch(eyes -> eyes.meets(x, y, z));
	}
}
