package wayfarer.core.shooting;

/**
 * An arrow from a bow in the air: where it is and how far it goes in the next game tick. Vanilla: in each tick it moves on, then it gets slower, and then
 * it falls faster ({@code AbstractArrow.tick}).
 */
public record Flight(double x, double y, double z, double vx, double vy, double vz) {
	/** Vanilla: how fast an arrow leaves a bow that is fully drawn, in blocks per tick ({@code BowItem.releaseUsing}). */
	static final double SPEED = 3;
	/** Vanilla: {@code AbstractArrow.getDefaultGravity}. */
	private static final double GRAVITY = 0.05;
	/** Vanilla: what is left of its speed after a tick in the air ({@code AbstractArrow.getAirDrag}) and in water ({@code AbstractArrow.getWaterInertia}). */
	private static final double IN_AIR = 0.99;
	private static final double IN_WATER = 0.6;
	/** Vanilla: how far below the eyes of the player it begins (the constructor of {@code AbstractArrow}). */
	public static final double BELOW_EYES = 0.1;

	/**
	 * One that leaves the bow. Vanilla: {@code Projectile.shootFromRotation}. The movement of the player, which vanilla adds, is left out: they stand still
	 * while they aim. Cost: one who is pushed at that moment misses.
	 *
	 * @param yaw   where the player looks, in degrees
	 * @param pitch the same up and down, where up is less than 0
	 */
	public static Flight loosed(double x, double y, double z, double yaw, double pitch) {
		double ahead = SPEED * Math.cos(Math.toRadians(pitch));
		return new Flight(x, y, z, -Math.sin(Math.toRadians(yaw)) * ahead, -Math.sin(Math.toRadians(pitch)) * SPEED, Math.cos(Math.toRadians(yaw)) * ahead);
	}

	/** The same arrow a tick later, when nothing was in its way. */
	public Flight next(boolean inWater) {
		double left = inWater ? IN_WATER : IN_AIR;
		return new Flight(x + vx, y + vy, z + vz, vx * left, vy * left - GRAVITY, vz * left);
	}
}
