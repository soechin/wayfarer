package wayfarer.core.attacking;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Stride;
import wayfarer.core.nav.Stride.At;

import java.util.Optional;
import java.util.stream.IntStream;

/**
 * An arrow or the like that is in the air, or that an archer is about to shoot from there.
 *
 * @param vx     its x speed, in blocks per tick; 0 like {@code vz} when it is not in the air yet
 * @param age    for how many game ticks it has been in the air
 * @param in     in how many game ticks it is aimed at the player at the soonest, 0 when it is in the air
 * @param within in how many more ticks after that it is aimed, each as likely
 * @param spread how far to the side it flies at most for each block ahead, see {@link Difficulty#spread}; 0 when it is in the air
 * @param damage about what it costs the player
 */
public record Shot(double x, double z, double vx, double vz, int age, int in, int within, double spread, double damage) {
	/** Vanilla: an arrow hits what is this near to it at most, but less in its first ticks and nothing in the first two ({@code ProjectileUtil.computeMargin}). */
	private static final double MARGIN = 0.3;
	private static final double MARGIN_PER_TICK = 1 / 20.0;
	private static final int NO_MARGIN = 2;
	/** Vanilla: how fast skeletons shoot an arrow ({@code AbstractSkeleton.performRangedAttack}), in blocks per tick. */
	private static final double SPEED = 1.6;
	/** Design choice: how far the player sprints in a tick, because over a network they may be that much later. Cost: they step aside farther than needed. */
	static final double LATE = Stride.SPRINT / Body.walkTicks();

	/** An arrow in the air. */
	public static Shot flying(double x, double z, double vx, double vz, int age, double damage) {
		return new Shot(x, z, vx, vz, age, 0, 0, 0, damage);
	}

	/** One that will be shot at where the player is then. Vanilla: mobs do not aim ahead of a player who walks. */
	public static Shot coming(double x, double z, int in, int within, double spread, double damage) {
		return new Shot(x, z, 0, 0, 0, in, within, spread, damage);
	}

	/**
	 * For how many ticks a mob has held a loaded crossbow, as far as the player knows. One that they first see with it can have waited long enough already.
	 *
	 * @param before the same a tick ago, or null when they have not seen the mob before
	 * @param enough after how many ticks it can shoot
	 */
	public static int loadedFor(Integer before, boolean loaded, int enough) {
		if (!loaded) return 0;
		return before == null ? enough : before + 1;
	}

	/**
	 * The same so many ticks later, when the player has stayed there and it is shot as soon as it can be, or nothing when it has got to them by then.
	 */
	public Optional<Shot> after(At player, int ticks) {
		if (ticks > 0 && until(player) <= ticks) return Optional.empty();
		if (!isComing()) return Optional.of(flying(x + ticks * vx, z + ticks * vz, vx, vz, age + ticks, damage));
		if (ticks <= in) return Optional.of(coming(x, z, in - ticks, within, spread, damage));
		double far = player.distance(x, z);
		double toX = (player.x() - x) / far * SPEED;
		double toZ = (player.z() - z) / far * SPEED;
		int flown = ticks - in;
		return Optional.of(flying(x + flown * toX, z + flown * toZ, toX, toZ, flown, damage));
	}

	/** How likely it hits a player who goes along this path. */
	double chance(Path path) {
		return isComing() ? chanceWhenShot(path) : chanceInTheAir(path);
	}

	/** After how many ticks it is at a player who stays there. */
	int until(At player) {
		double far = player.distance(x, z);
		return isComing() ? in + flight(far, SPEED) : flight(far, Math.hypot(vx, vz)) - 1;
	}

	/**
	 * In how many ticks an arrow is at the body of a player whose middle is that far away. Measured: the way of an arrow as
	 * the client shows it in one tick, compared with where the player was in that same tick, tells best which of 365 arrows hit.
	 */
	private static int flight(double far, double speed) {
		return Math.max(1, (int) Math.ceil((far - Body.HALF_WIDTH) / speed));
	}

	private boolean isComing() {
		return vx == 0 && vz == 0;
	}

	private double chanceWhenShot(Path path) {
		return IntStream.rangeClosed(in, Math.max(in, Math.min(in + within, path.ticks() / 2))).mapToDouble(t -> chanceWhenShot(path, t)).average().orElseThrow();
	}

	/** How likely it hits after the player has gone on from where it was aimed at. */
	private double chanceWhenShot(Path path, int shot) {
		At aim = path.at(shot);
		double far = aim.distance(x, z);
		double toX = (aim.x() - x) / far;
		double toZ = (aim.z() - z) / far;
		int flight = flight(far, SPEED);
		At then = path.at(Math.min(path.ticks(), shot + flight));
		double miss = Math.abs((then.x() - aim.x()) * toZ - (then.z() - aim.z()) * toX);
		double width = width(toX, toZ, flight);
		double aside = spread * far;
		return below((width - miss) / aside) - below((-width - miss) / aside);
	}

	private double chanceInTheAir(Path path) {
		double speed = Math.hypot(vx, vz);
		double chance = 0;
		for (int t = 0; t <= path.ticks(); t++) {
			double toX = path.at(t).x() - x - t * vx;
			double toZ = path.at(t).z() - z - t * vz;
			double part = Math.clamp((toX * vx + toZ * vz) / (speed * speed), 0, 1);
			double miss = Math.hypot(toX - part * vx, toZ - part * vz);
			chance = Math.max(chance, Math.clamp((width(vx / speed, vz / speed, age + t + 1) + LATE - miss) / LATE, 0, 1));
		}
		return chance;
	}

	/** Derived: how far from the middle of the player it passes by when it just misses. Their body is a square, wider for one that comes across. */
	private static double width(double toX, double toZ, int age) {
		return (Body.HALF_WIDTH + Math.clamp((age - NO_MARGIN) * MARGIN_PER_TICK, 0, MARGIN)) * (Math.abs(toX) + Math.abs(toZ));
	}

	/**
	 * How likely an arrow strays less than so far to one side, where 1 is as far as it can and what is below 0 lies on the other side. Vanilla: it strays by
	 * the difference of two random numbers ({@code RandomSource.triangle}), so mostly by little.
	 */
	static double below(double part) {
		double left = 1 - Math.min(1, Math.abs(part));
		return part > 0 ? 1 - left * left / 2 : left * left / 2;
	}
}
