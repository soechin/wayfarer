package wayfarer.core.observe;

/** Names a horizontal direction as one of eight compass points. North is -z and east is +x, as in Minecraft. */
public final class Compass {
	/** Clockwise from north; each covers 45 degrees, centered on its direction. */
	private static final String[] POINTS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};
	/** Derived: a full turn split evenly among the points. */
	private static final double SECTOR_DEGREES = 360.0 / POINTS.length;

	private Compass() {
	}

	/** The point nearest to the direction (dx, dz), or {@code here} when it has no horizontal length. */
	public static String toward(double dx, double dz) {
		if (dx == 0 && dz == 0) return "here";
		double degrees = Math.toDegrees(Math.atan2(dx, -dz));
		int sector = (int) Math.round(degrees / SECTOR_DEGREES);
		return POINTS[Math.floorMod(sector, POINTS.length)];
	}
}
