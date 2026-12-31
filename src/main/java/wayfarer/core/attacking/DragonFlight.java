package wayfarer.core.attacking;

import wayfarer.core.nav.Way.Spot;

/**
 * How an ender dragon flies that charges at a player. Vanilla: {@code EnderDragon.aiStep} with the speed and the turns of {@code DragonChargePlayerPhase}. Cost: blocks
 * on its way slow it down, and that is left out. Measured on 7 charges of a dragon that did as it liked: 20 ticks after the forecast it was half a block away from
 * where it was foretold in the median of 343 forecasts, and up to 6 blocks after it had flown past the player and turned.
 *
 * @param at   where it is
 * @param vx   how far it flies on in the next tick without beating its wings, in blocks
 * @param yaw  which way it looks, in degrees, where 0 is north and 90 east
 * @param turn how fast it turns, in tenths of a degree a tick ({@code EnderDragon.yRotA})
 */
public record DragonFlight(Spot at, double vx, double vy, double vz, double yaw, double turn) {
	/** Vanilla: how fast it goes up or down for each block to the side at most ({@code DragonChargePlayerPhase.getFlySpeed}). */
	private static final double STEEP = 3;
	private static final double CLIMBS = 0.1;
	/** Vanilla: {@code AbstractDragonPhaseInstance.getTurnSpeed}. */
	private static final double TURNS = 0.7;
	private static final double MOST_OFF = 50;
	private static final double KEEPS_TURNING = 0.8;
	private static final double TURN_PART = 0.1;
	private static final double PUSH = 0.06;
	/** Vanilla: what is left of its speed after a tick, the more the straighter it flies. */
	private static final double KEPT = 0.8;
	private static final double KEPT_STRAIGHT = 0.15;
	private static final double KEPT_UP = 0.91;

	/** A direction, with the length 1 or, for nothing, 0. */
	private record Heading(double x, double y, double z) {
		static Heading of(double x, double y, double z) {
			double length = Math.sqrt(x * x + y * y + z * z);
			return length == 0 ? new Heading(0, 0, 0) : new Heading(x / length, y / length, z / length);
		}

		double along(Heading other) {
			return x * other.x + y * other.y + z * other.z;
		}
	}

	/**
	 * One of which the player has seen where it was and how far it moved in a tick.
	 *
	 * @param turned by how many degrees it turned in a tick
	 */
	public static DragonFlight seen(Spot at, double dx, double dy, double dz, double yaw, double turned) {
		return new DragonFlight(at, dx * (KEPT + KEPT_STRAIGHT), dy * KEPT_UP, dz * (KEPT + KEPT_STRAIGHT), yaw, turned / TURN_PART);
	}

	/** Where it is a tick later when it flies at that place. */
	DragonFlight next(Spot target) {
		double dx = target.x() - at.x();
		double dy = target.y() - at.y();
		double dz = target.z() - at.z();
		double aside = Math.hypot(dx, dz);
		double climb = aside > 0 ? Math.clamp(dy / aside, -STEEP, STEEP) : dy;
		double up = vy + climb * CLIMBS;

		double before = Math.toRadians(yaw);
		Heading facing = Heading.of(Math.sin(before), up, -Math.cos(before));
		double ahead = Math.max((facing.along(Heading.of(dx, dy, dz)) + 0.5) / 1.5, 0);
		double off = aside > 0 ? Math.clamp(wrap(180 - Math.toDegrees(Math.atan2(dx, dz)) - yaw), -MOST_OFF, MOST_OFF) : 0;
		double fast = Math.hypot(vx, vz) + 1;
		double turning = turn * KEEPS_TURNING + off * TURNS / fast / fast;
		double looks = wrap(yaw + turning * TURN_PART);

		double near = 2 / (dx * dx + dy * dy + dz * dz + 1);
		double push = PUSH * (ahead * near + 1 - near);
		double now = Math.toRadians(looks);
		double sx = vx + push * Math.sin(now);
		double sz = vz - push * Math.cos(now);
		Spot there = new Spot(at.x() + sx, at.y() + up, at.z() + sz);
		double kept = KEPT + KEPT_STRAIGHT * (Heading.of(sx, up, sz).along(facing) + 1) / 2;
		return new DragonFlight(there, sx * kept, up * KEPT_UP, sz * kept, looks, turning);
	}

	/** A place that far straight ahead of it, for when nobody knows where it wants to go. */
	Spot ahead(double blocks) {
		double now = Math.toRadians(yaw);
		return new Spot(at.x() + blocks * Math.sin(now), at.y(), at.z() - blocks * Math.cos(now));
	}

	double distance(Spot place) {
		return Math.hypot(Math.hypot(place.x() - at.x(), place.z() - at.z()), place.y() - at.y());
	}

	/** The same direction from -180 up to 180 degrees. */
	static double wrap(double degrees) {
		double turned = ((degrees + 180) % 360 + 360) % 360;
		return turned - 180;
	}
}
