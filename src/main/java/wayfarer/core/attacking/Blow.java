package wayfarer.core.attacking;

import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Something that is about to hurt the player, whatever it is: the blow of a mob, an arrow or an explosion.
 *
 * @param tick   in how many game ticks it lands
 * @param toward the direction in which it comes from there, as {@link #toward} says
 * @param wide   how many degrees beside that direction it can strike the player at most
 * @param cost   the health that it costs when nothing stops it
 * @param likely how likely it lands when nothing stops it, up to 1
 * @param stops  whether a shield stops it
 */
record Blow(int tick, double toward, double wide, double cost, double likely, boolean stops) {
	static final Comparator<Blow> ORDER = Comparator.comparingInt(Blow::tick);
	/** Vanilla: how far beside where the player looks a shield stops things ({@code BlocksAttacks.DamageReduction.horizontalBlockingAngle}). */
	private static final int SHIELDED = 90;
	private static final int FULL_TURN = 360;
	/** Design choice: what is less likely than this does not make the next ones cost less. Cost: two unlikely blows at once count as two. */
	private static final double EVEN = 0.5;

	/** The direction from the player to something, as the angle that they would have to look at, in degrees. */
	static double toward(double x, double z) {
		return Math.toDegrees(Math.atan2(-x, z));
	}

	/** How far to turn from one direction to the other, the shorter way around. */
	static double turn(double from, double to) {
		return Math.IEEEremainder(to - from, FULL_TURN);
	}

	/**
	 * How likely a shield stops it for a player who looks there. Measured: of 173 arrows that met a raised shield, 111 came from up to 30 degrees beside
	 * where the player looked, 46 from up to 60, 13 from up to 90 and 3 from farther. So the farther beside its direction, the less likely, down to none at
	 * {@link #wide}: by that it would be 96, 58 and 19.
	 */
	double stopped(double yaw) {
		double within = SHIELDED - Math.abs(turn(yaw, toward));
		if (!stops || within <= -wide) return 0;
		if (within >= wide) return 1;
		return Shot.below(within / wide);
	}

	/** The health that it costs on average. */
	double expected() {
		return cost * likely;
	}

	/**
	 * The health that all of them cost. Vanilla: within 10 ticks after a hit, another one costs only what it does more than that one ({@code
	 * LivingEntity.hurtServer}). What a shield stops altogether does not count for that.
	 *
	 * @param blows   in the order in which they land
	 * @param stopped which part of each the shield stops
	 * @param hurt    the last hit that the player has taken
	 */
	static double loss(List<Blow> blows, ToDoubleFunction<Blow> stopped, Hurt hurt) {
		double loss = 0;
		int until = hurt.ticks();
		double last = hurt.cost();
		for (Blow blow : blows) {
			double likely = blow.likely() * (1 - stopped.applyAsDouble(blow));
			boolean covered = blow.tick() <= until;
			loss += likely * (covered ? Math.max(0, blow.cost() - last) : blow.cost());
			if (likely < EVEN) continue;
			last = covered ? Math.max(last, blow.cost()) : blow.cost();
			if (!covered) until = blow.tick() + Weapon.RECOVERY - 1;
		}
		return loss;
	}
}
