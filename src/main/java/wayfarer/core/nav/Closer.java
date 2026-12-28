package wayfarer.core.nav;

/** Takes a sneaking player closer to something, as far as they get with the whole body inside the place where they stand. */
public final class Closer {
	/** Derived: how far short of that they can end, because another tick of sneaking would take them past it. */
	public static final double SHORT = Edge.TICK;

	private Closer() {
	}

	/** Where in the block the middle of the body is the closest to that x or z. */
	public static double closest(int block, double to) {
		return Math.clamp(to, block + Body.HALF_WIDTH, block + 1 - Body.HALF_WIDTH);
	}

	/** Whether the player is as close to that x and z as they get, and no longer slides there. Vanilla stops who is slower than {@link Body#MIN_SPEED}. */
	public static boolean isThere(Motion m, Pos place, double x, double z) {
		return Float.isNaN(yaw(m, place, x, z)) && m.speed() < Body.MIN_SPEED;
	}

	/** Which way to look to walk on toward that x and z, or NaN when the player comes to rest close enough without that. */
	public static float yaw(Motion m, Pos place, double x, double z) {
		double toX = closest(place.x(), x) - m.restX();
		double toZ = closest(place.z(), z) - m.restZ();
		return Math.hypot(toX, toZ) > SHORT ? Walker.yaw(toX, toZ) : Float.NaN;
	}
}
