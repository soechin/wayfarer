package wayfarer.core.nav;

/**
 * The player's size, jump and speed, and how much room and time their moves need. Vanilla numbers are read with javap
 * from the 26.4.1 jar; core cannot use Minecraft, so they are copied here.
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
	/** Vanilla: {@code Player.createAttributes} sets {@code MOVEMENT_SPEED} to 0.1; walking, not sprinting. */
	static final double MOVEMENT_SPEED = 0.1;
	/** Vanilla: {@code LocalPlayer.modifyInput} scales the movement input by 0.98f. */
	static final double INPUT_SCALE = 0.98;
	/**
	 * Vanilla: the horizontal speed kept each tick on the ground, the default block friction 0.6f
	 * ({@code BlockBehaviour.Properties.friction}) times 0.91f ({@code LivingEntity.travelInAir}). Slippery blocks such
	 * as ice are not modeled.
	 */
	static final double GROUND_DRAG = 0.6 * 0.91;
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

	/**
	 * Ticks to walk one block at full speed. Each tick adds {@code MOVEMENT_SPEED * INPUT_SCALE} (at the default
	 * friction {@code LivingEntity.getFrictionInfluencedSpeed} multiplies by 0.216 / 0.6^3 = 1) and then keeps
	 * {@link #GROUND_DRAG}, which settles at 0.098 / (1 - 0.546) = 0.216 blocks per tick, or 4.63 ticks per block.
	 */
	static double walkTicks() {
		return (1 - GROUND_DRAG) / (MOVEMENT_SPEED * INPUT_SCALE);
	}

	/** Whole ticks to fall {@code blocks} from rest (5, 7 and 9 for 1, 2 and 3 blocks). */
	static int fallTicks(int blocks) {
		int ticks = 0;
		double speed = 0;
		for (double fallen = 0; fallen < blocks; fallen += speed) {
			speed = (speed + GRAVITY) * VERTICAL_DRAG;
			ticks++;
		}
		return ticks;
	}

	/** Whole ticks from jumping to landing {@link #CLIMB} higher (9). */
	static int climbTicks() {
		int ticks = 0;
		double y = 0;
		for (double speed = JUMP_STRENGTH; speed > 0 || y > CLIMB; speed = (speed - GRAVITY) * VERTICAL_DRAG) {
			y += speed;
			ticks++;
		}
		return ticks;
	}

	/** Steps a jump the way {@code travelInAir} does: move by the speed, then subtract gravity and apply drag. */
	static double jumpHeight() {
		double y = 0;
		for (double speed = JUMP_STRENGTH; speed > 0; speed = (speed - GRAVITY) * VERTICAL_DRAG) y += speed;
		return y;
	}
}
