package wayfarer.core.attacking;

import wayfarer.core.nav.Stride.At;

import java.util.List;
import java.util.stream.IntStream;

/**
 * An arrow or the like that is in the air, or that an archer is about to shoot from there.
 *
 * @param vx     its x speed, in blocks per tick; 0 like {@code vz} when it is not in the air yet
 * @param age    for how many game ticks it has been in the air
 * @param in     in how many game ticks it is shot at the soonest, 0 when it is in the air
 * @param within in how many more ticks after that it is shot, each as likely
 * @param damage about what it costs the player
 */
public record Shot(double x, double z, double vx, double vz, int age, int in, int within, double damage) {
	/** Vanilla: half the width of the player ({@code Avatar.STANDING_DIMENSIONS}). */
	private static final double HALF_WIDTH = 0.3;
	/** Vanilla: an arrow hits what is this near to it at most, but less in its first ticks ({@code ProjectileUtil.computeMargin}). */
	private static final double MARGIN = 0.3;
	private static final double MARGIN_PER_TICK = 1 / 20.0;
	/** Vanilla: how fast skeletons shoot an arrow ({@code AbstractSkeleton.performRangedAttack}), in blocks per tick. */
	private static final double SPEED = 1.6;
	/**
	 * Derived: how far to the side an arrow flies at most for each block ahead, {@code 0.0172275 * (14 - 4 * 2)} on normal difficulty ({@code
	 * Projectile.getMovementToShoot}, {@code RangedAttackMob.rangedAttackUncertainty}).
	 */
	private static final double SPREAD = 0.103;
	/**
	 * Derived: how far the player sprints in two ticks: the client is told of an arrow a tick after it was shot, and the server knows a tick later
	 * where the player is.
	 */
	private static final double LATE = 2 * 0.28;

	/** An arrow in the air. */
	public static Shot flying(double x, double z, double vx, double vz, int age, double damage) {
		return new Shot(x, z, vx, vz, age, 0, 0, damage);
	}

	/** One that will be shot at where the player is then. Vanilla: mobs do not aim ahead of a player who walks. */
	public static Shot coming(double x, double z, int in, int within, double damage) {
		return new Shot(x, z, 0, 0, 0, in, within, damage);
	}

	/** What it likely costs a player who goes along this path. */
	double cost(List<At> path) {
		return damage * (isComing() ? chanceWhenShot(path) : chanceInTheAir(path));
	}

	/** In how many ticks it is at a player who is there. */
	public int until(At player) {
		return in + (int) (player.distance(x, z) / (isComing() ? SPEED : Math.hypot(vx, vz)));
	}

	private boolean isComing() {
		return vx == 0 && vz == 0;
	}

	private double chanceWhenShot(List<At> path) {
		return IntStream.rangeClosed(in, Math.max(in, Math.min(in + within, path.size() / 2))).mapToDouble(t -> chanceWhenShot(path, t)).average().orElseThrow();
	}

	/** How likely it hits after the player has gone on from where it was aimed at. */
	private double chanceWhenShot(List<At> path, int shot) {
		At aim = path.get(shot);
		double far = aim.distance(x, z);
		double toX = (aim.x() - x) / far;
		double toZ = (aim.z() - z) / far;
		int flight = (int) Math.ceil(far / SPEED);
		At then = path.get(Math.min(path.size() - 1, shot + flight));
		double miss = Math.abs((then.x() - aim.x()) * toZ - (then.z() - aim.z()) * toX);
		return chance(miss, width(toX, toZ, flight), SPREAD * far);
	}

	private double chanceInTheAir(List<At> path) {
		double speed = Math.hypot(vx, vz);
		double chance = 0;
		for (int t = 0; t < path.size(); t++) {
			double toX = path.get(t).x() - x - t * vx;
			double toZ = path.get(t).z() - z - t * vz;
			double part = Math.clamp((toX * vx + toZ * vz) / (speed * speed), 0, 1);
			double miss = Math.hypot(toX - part * vx, toZ - part * vz);
			chance = Math.max(chance, chance(miss, width(vx / speed, vz / speed, age + t), LATE));
		}
		return chance;
	}

	/** Derived: how far from the middle of the player it passes by when it just misses. Their body is a square, wider for one that comes across. */
	private static double width(double toX, double toZ, int age) {
		return (HALF_WIDTH + Math.min(MARGIN, age * MARGIN_PER_TICK)) * (Math.abs(toX) + Math.abs(toZ));
	}

	/** Certain within the width, and less likely up to where it cannot get any more. */
	private static double chance(double miss, double width, double unsure) {
		return Math.clamp((width + unsure - miss) / unsure, 0, 1);
	}
}
