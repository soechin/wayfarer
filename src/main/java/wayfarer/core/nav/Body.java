package wayfarer.core.nav;

/**
 * The player's size and jump, and how much room they need. Vanilla numbers are read with javap from the 26.4.1 jar;
 * core cannot use Minecraft, so they are copied here.
 */
public final class Body {
	/** Vanilla: {@code Avatar.STANDING_DIMENSIONS} is {@code EntityDimensions.scalable(0.6f, 1.8f)}. */
	public static final double HEIGHT = 1.8;
	/** Vanilla: the default of {@code Attributes.JUMP_STRENGTH} (0.41999998688697815), the upward speed of a jump. */
	static final double JUMP_STRENGTH = 0.41999998688697815;
	/** Vanilla: the default of {@code Attributes.GRAVITY}, subtracted from the upward speed each tick. */
	static final double GRAVITY = 0.08;
	/** Vanilla: {@code LivingEntity.travelInAir} multiplies the upward speed by 0.98f each tick, after gravity. */
	static final double VERTICAL_DRAG = 0.98;
	/** Vanilla: the default of {@code Attributes.SAFE_FALL_DISTANCE}. */
	static final double SAFE_FALL_DISTANCE = 3.0;

	/** Derived: whole blocks of room a standing player takes, the height rounded up (2). */
	public static final int ROOM = (int) Math.ceil(HEIGHT);
	/** Derived: the highest rise of a jump from the ground, see {@link #jumpHeight()} (about 1.252). */
	public static final double JUMP_HEIGHT = jumpHeight();
	/** Derived: whole blocks a jump climbs, the jump height rounded down (1). */
	public static final int CLIMB = (int) Math.floor(JUMP_HEIGHT);
	/** Derived: blocks of room above the floor needed to jump up {@link #CLIMB}: the head rises to 1.8 + 1 (3). */
	public static final int JUMP_ROOM = (int) Math.ceil(HEIGHT + CLIMB);
	/**
	 * Derived: {@code LivingEntity.calculateFallDamage} deals {@code floor(distance + 1e-6 - SAFE_FALL_DISTANCE)}
	 * (times multipliers of 1 by default), so the deepest fall that does no damage is the safe fall distance (3).
	 */
	public static final int MAX_DROP = (int) SAFE_FALL_DISTANCE;

	private Body() {
	}

	/** Steps a jump the way {@code travelInAir} does: move by the speed, then subtract gravity and apply drag. */
	static double jumpHeight() {
		double y = 0;
		for (double speed = JUMP_STRENGTH; speed > 0; speed = (speed - GRAVITY) * VERTICAL_DRAG) y += speed;
		return y;
	}
}
