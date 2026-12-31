package wayfarer.core.attacking;

import wayfarer.core.nav.Ground.Landing;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;
import java.util.stream.DoubleStream;

/**
 * Something that is about to hurt the player, whatever it is: the blow of a mob, an arrow or an explosion.
 *
 * @param tick   in how many game ticks it lands
 * @param toward the direction in which it comes from there, as {@link #toward} says
 * @param wide   how many degrees beside that direction it can strike the player at most
 * @param damage the health that it costs by itself when nothing stops it
 * @param falls  how likely it throws the player into what, when that hurts, see {@link Falls}
 * @param likely how likely it lands when nothing stops it, up to 1
 * @param stops  whether a shield stops it
 */
record Blow(int tick, double toward, double wide, double damage, List<Landing> falls, double likely, boolean stops) {
	static final Comparator<Blow> ORDER = Comparator.comparingInt(Blow::tick);
	/** Vanilla: how far beside where the player looks a shield stops things ({@code BlocksAttacks.DamageReduction.horizontalBlockingAngle}). */
	private static final int SHIELDED = 90;
	private static final int FULL_TURN = 360;
	/** Design choice: into so many parts the health is divided to work out how likely it is all lost. Cost: up to one of them is lost too much with each hit that no other one covers. */
	private static final int PARTS = 40;
	/** Rounding must not cost another part. */
	private static final double EPSILON = 1e-6;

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
		return (damage + Falls.cost(falls)) * likely;
	}

	/**
	 * What blows do to the player altogether.
	 *
	 * @param loss the health that they cost on average
	 * @param dies how likely they cost all of it
	 */
	record Toll(double loss, double dies) {
	}

	/**
	 * What all of them do. Vanilla: within 10 ticks after a hit, another one costs only what it does more than that one, and does not throw the player
	 * ({@code LivingEntity.hurtServer}). What a shield stops altogether does not count for that.
	 *
	 * @param blows   in the order in which they land
	 * @param stopped which part of each the shield stops
	 * @param hurt    the last hit that the player has taken
	 * @param health  what they have left
	 */
	static Toll toll(List<Blow> blows, ToDoubleFunction<Blow> stopped, Hurt hurt, double health) {
		Reckoning all = new Reckoning(blows, hurt, health);
		for (Blow blow : blows.reversed()) all.add(blow, blow.likely() * (1 - stopped.applyAsDouble(blow)));
		Rest rest = all.after(hurt.cost(), hurt.cost(), List.of(), 1, hurt.ticks());
		return new Toll(rest.loss(), rest.dies()[PARTS]);
	}

	/**
	 * What comes of some blows.
	 *
	 * @param loss the health that they cost on average
	 * @param dies how likely they cost all of it, for each number of parts that is left before
	 */
	private record Rest(double loss, double[] dies) {
	}

	/**
	 * Goes through blows from the last one to the first, and works out for each what comes of it and of those after it when no hit covers the player then. When it
	 * misses, that is what comes of the next one, and when it lands, what comes of the first one after 10 ticks, and of the worst that lands until then. So what
	 * has to be known is one {@link Rest} for each blow, and not one for each way in which all of them can land or miss.
	 */
	private static final class Reckoning {
		private final double health;
		/** What one of the blows or the last hit costs by itself, each once and the least first. */
		private final double[] costs;
		/** For each of these costs and each tick: how likely no such blow lands then, of those that it has been at. */
		private final double[][] spared;
		/** What comes of all blows from that tick on, when no hit covers the player then. */
		private final NavigableMap<Integer, Rest> from = new TreeMap<>();

		Reckoning(List<Blow> blows, Hurt hurt, double health) {
			this.health = health;
			costs = DoubleStream.concat(DoubleStream.of(hurt.cost()), blows.stream().mapToDouble(Blow::damage)).sorted().distinct().toArray();
			int ticks = Math.max(hurt.ticks(), blows.isEmpty() ? 0 : blows.getLast().tick() + Weapon.RECOVERY);
			spared = new double[costs.length][ticks + 1];
			for (double[] all : spared) Arrays.fill(all, 1);
			double[] dead = new double[PARTS + 1];
			dead[0] = 1;
			from.put(Integer.MAX_VALUE, new Rest(0, dead));
		}

		void add(Blow blow, double likely) {
			if (likely == 0) return;
			Rest misses = from.firstEntry().getValue();
			Rest lands = after(blow.damage(), 0, blow.falls(), blow.tick(), blow.tick() + Weapon.RECOVERY - 1);
			double[] dies = new double[PARTS + 1];
			for (int i = 0; i < dies.length; i++) dies[i] = (1 - likely) * misses.dies()[i] + likely * lands.dies()[i];
			from.put(blow.tick(), new Rest((1 - likely) * misses.loss() + likely * lands.loss(), dies));
			spared[Arrays.binarySearch(costs, blow.damage())][blow.tick()] *= 1 - likely;
		}

		/**
		 * What comes of a hit and all after it.
		 *
		 * @param cost what it costs by itself
		 * @param paid what of that the player has lost already
		 * @param tick from when on it covers them
		 * @param last until when it does
		 */
		Rest after(double cost, double paid, List<Landing> falls, int tick, int last) {
			Rest then = from.higherEntry(last).getValue();
			double loss = then.loss() + Falls.cost(falls);
			double[] dies = new double[PARTS + 1];
			double stands = 1 - falls.stream().mapToDouble(Landing::likely).sum();
			// How likely no blow that costs more lands meanwhile.
			double none = 1;
			for (int i = costs.length - 1; i >= 0 && costs[i] >= cost; i--) {
				double misses = 1;
				for (int t = tick; t <= last; t++) misses *= spared[i][t];
				double worst = costs[i] == cost ? none : none * (1 - misses);
				none *= misses;
				double more = costs[i] - paid;
				loss += worst * more;
				lose(then, more, worst * stands, dies);
				for (Landing fall : falls) lose(then, more + fall.damage(), worst * fall.likely(), dies);
			}
			return new Rest(loss, dies);
		}

		private void lose(Rest then, double cost, double likely, double[] dies) {
			if (likely == 0) return;
			int parts = (int) Math.min(PARTS, Math.ceil(cost / health * PARTS - EPSILON));
			for (int i = 0; i < dies.length; i++) dies[i] += likely * then.dies()[Math.max(0, i - parts)];
		}
	}
}
