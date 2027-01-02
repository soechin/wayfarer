package wayfarer.core.picturing;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Compass;
import wayfarer.core.observe.Coords;

/** From where the camera looks, and to which block. */
public record View(double x, double y, double z, Pos middle) {
	/** To which side, in degrees as Minecraft counts them: 0 is south, and it grows clockwise. Straight up and down, the top of the picture is north. */
	public double yaw() {
		return Math.toDegrees(Math.atan2(-east(), south()));
	}

	/** How far down, in degrees: 90 is straight down and -90 straight up. */
	public double pitch() {
		return -Math.toDegrees(Math.atan2(above(), Math.hypot(east(), south())));
	}

	/** The compass direction. */
	String direction() {
		return Compass.toward(east(), south());
	}

	/** To the middle of the block. */
	double distance() {
		return Math.hypot(Math.hypot(middle.x() + 0.5 - x, middle.z() + 0.5 - z), above());
	}

	/** The block in which the camera is. */
	String place() {
		return Coords.block(x, y, z);
	}

	private double east() {
		return middle.x() + 0.5 - x;
	}

	private double above() {
		return middle.y() + 0.5 - y;
	}

	/** Any length to the north will do when the block is right above or below. */
	private double south() {
		double south = middle.z() + 0.5 - z;
		return south == 0 && east() == 0 ? -Double.MIN_NORMAL : south;
	}
}
