package wayfarer.core.nav;

/** Which of the four walking keys to press: none, or those for one of the eight ways that they lead to, seen from where the player looks. */
public enum Keys {
	NONE(0, 0), FORWARD(1, 0), FORWARD_LEFT(1, 1), LEFT(0, 1), BACK_LEFT(-1, 1), BACK(-1, 0), BACK_RIGHT(-1, -1), RIGHT(0, -1), FORWARD_RIGHT(1, -1);

	private final int ahead;
	private final int left;

	Keys(int ahead, int left) {
		this.ahead = ahead;
		this.left = left;
	}

	/** 1 forward, -1 back, 0 neither. */
	public int ahead() {
		return ahead;
	}

	/** 1 to the left, -1 to the right, 0 neither. */
	public int left() {
		return left;
	}

	/**
	 * The x of the way that they lead to, which is one block long, or 0 without a key. Vanilla: two keys together are 2% faster than one, because
	 * {@code LocalPlayer.modifyInputSpeedForSquareMovement} makes up for {@link Body#INPUT_SCALE}. Design choice: that is left out. Cost: in the 27 ticks that
	 * a fight looks ahead, the player gets about 0.1 blocks farther with them than foreseen.
	 */
	public double x(double yaw) {
		return along(-Math.sin(Math.toRadians(yaw)), Math.cos(Math.toRadians(yaw)));
	}

	/** Like {@link #x}, for z. */
	public double z(double yaw) {
		return along(Math.cos(Math.toRadians(yaw)), Math.sin(Math.toRadians(yaw)));
	}

	private double along(double forward, double toTheLeft) {
		return this == NONE ? 0 : (ahead * forward + left * toTheLeft) / Math.hypot(ahead, left);
	}
}
