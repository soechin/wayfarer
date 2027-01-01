package wayfarer.core.nav;

/**
 * The player's size, jump and speed, and how much room and time their moves need. Vanilla numbers are read with javap
 * from the Minecraft jar; core cannot use Minecraft, so they are copied here.
 */
public final class Body {
	/** Vanilla: {@code Avatar.STANDING_DIMENSIONS} is {@code EntityDimensions.scalable(0.6f, 1.8f)}. */
	public static final double HEIGHT = 1.8;
	/** Vanilla: half the width of 0.6 in {@code Avatar.STANDING_DIMENSIONS}. */
	public static final double HALF_WIDTH = 0.6 / 2;
	/** Vanilla: the default of {@code Attributes.STEP_HEIGHT}, how high the player walks up without a jump. */
	static final double STEP_HEIGHT = 0.6;
	/** Vanilla: the default of {@code Attributes.JUMP_STRENGTH} (0.41999998688697815), the upward speed of a jump. */
	static final double JUMP_STRENGTH = 0.41999998688697815;
	/** Vanilla: the default of {@code Attributes.GRAVITY}, subtracted from the upward speed each tick. */
	public static final double GRAVITY = 0.08;
	/** Vanilla: {@code LivingEntity.travelInAir} multiplies the upward speed by 0.98f each tick, after gravity. */
	public static final double VERTICAL_DRAG = 0.98;
	/** Vanilla: {@code Player.createAttributes} sets {@code MOVEMENT_SPEED} to 0.1; walking, not sprinting. */
	public static final double MOVEMENT_SPEED = 0.1;
	/** Vanilla: the default of {@code Attributes.SNEAKING_SPEED}, the part of the speed that is left to whoever sneaks. */
	static final double SNEAKING_SPEED = 0.3;
	/** Vanilla: {@code LocalPlayer.modifyInput} scales the movement input by 0.98f. */
	static final double INPUT_SCALE = 0.98;
	/** Vanilla: the default block friction, {@code BlockBehaviour.Properties.friction} (0.6f). Ice has 0.98f. */
	public static final double FRICTION = 0.6;
	/**
	 * Vanilla: {@code LivingEntity.travelInAir} multiplies the horizontal speed by 0.91f each tick, and on the ground
	 * also by the friction of the block below.
	 */
	static final double HORIZONTAL_DRAG = 0.91;
	/** Vanilla: {@code Player.getFlyingSpeed} is 0.02f when neither flying nor sprinting. */
	static final double AIR_SPEED = 0.02;
	/**
	 * Vanilla: {@code LivingEntity.aiStep} stops a player whose horizontal speed is less than this; the number there is its
	 * square, 9.0E-6.
	 */
	static final double MIN_SPEED = 0.003;
	/** Vanilla: the default of {@code Attributes.SAFE_FALL_DISTANCE}. */
	public static final double SAFE_FALL_DISTANCE = 3.0;

	/** Derived: the highest rise of a jump from the ground, see {@link #jumpHeight} (about 1.252). */
	public static final double JUMP_HEIGHT = jumpHeight(0);
	/** Derived: whole blocks a jump climbs, the jump height rounded down (1). */
	public static final int CLIMB = (int) Math.floor(JUMP_HEIGHT);
	/**
	 * Derived: {@code LivingEntity.calculateFallDamage} deals {@code floor(distance + 1e-6 - SAFE_FALL_DISTANCE)}
	 * (times multipliers of 1 by default), so a fall does damage from one block more than the safe fall distance:
	 * 3 whole blocks and a part of one are safe.
	 */
	public static final int MAX_DROP = (int) SAFE_FALL_DISTANCE;

	private Body() {
	}

	/**
	 * The horizontal speed one tick of walking keys adds.
	 *
	 * @param speed    the player's {@code MOVEMENT_SPEED}
	 * @param friction the friction of the block below; ignored in the air
	 */
	public static double push(boolean onGround, double speed, double friction) {
		if (!onGround) return AIR_SPEED * INPUT_SCALE;
		// Vanilla: LivingEntity.getFrictionInfluencedSpeed, 0.21600002f / friction^3 above the default friction.
		double grip = friction > FRICTION ? 0.216 / (friction * friction * friction) : 1;
		return speed * grip * INPUT_SCALE;
	}

	/** The part of the horizontal speed kept each tick; {@code friction} is ignored in the air. */
	public static double keep(boolean onGround, double friction) {
		return onGround ? friction * HORIZONTAL_DRAG : HORIZONTAL_DRAG;
	}

	/**
	 * Ticks to walk one block at full speed on ordinary ground. Each tick adds {@link #push} and then keeps
	 * {@link #keep}, which settles at 0.098 / (1 - 0.546) = 0.216 blocks per tick, or 4.63 ticks per block. Ice is
	 * hardly slower: 0.208 blocks per tick.
	 */
	public static double walkTicks() {
		return (1 - keep(true, FRICTION)) / push(true, MOVEMENT_SPEED, FRICTION);
	}

	/** Whole ticks to fall {@code blocks} from rest (5, 7 and 9 for 1, 2 and 3 blocks, 4 for half a block). */
	static int fallTicks(double blocks) {
		int ticks = 0;
		double speed = 0;
		for (double fallen = 0; fallen < blocks; fallen += speed) {
			speed = (speed + GRAVITY) * VERTICAL_DRAG;
			ticks++;
		}
		return ticks;
	}

	/** Whether that is hardly lower: a fall of a single tick, such as from grass onto a dirt path, does not carry the player anywhere. */
	static boolean isLevel(double blocksDown) {
		return fallTicks(blocksDown) <= 1;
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

	/**
	 * Steps a jump the way {@code travelInAir} does: move by the speed, then subtract gravity and apply drag.
	 *
	 * @param boost what an effect adds to the speed at the start, see {@code LivingEntity.getJumpBoostPower}
	 */
	public static double jumpHeight(double boost) {
		return rise(JUMP_STRENGTH + boost);
	}

	/** The same for a body that begins to rise at that speed, whatever pushed it. */
	public static double rise(double up) {
		double y = 0;
		for (double speed = up; speed > 0; speed = (speed - GRAVITY) * VERTICAL_DRAG) y += speed;
		return y;
	}
}
