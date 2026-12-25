package wayfarer.core.attacking;

import wayfarer.core.attacking.FightOdds.Hurl;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride.At;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.IntStream;

/** What it costs the player when a blow throws them over a drop or into lava, wherever they are on their path then. */
final class Falls {
	/**
	 * How many blocks a blow throws a player. Vanilla: 0.4 blocks a tick to the side and up ({@code LivingEntity.dealDefaultKnockback}), which keeps them
	 * in the air for 11 ticks. Of that the ground takes all but 0.546 in the first tick, and the air all but 0.91 in each other one. Derived: {@code 0.4 *
	 * (1 + 0.546 * (1 - 0.91^10) / 0.09)} = 1.9 when they stand, and 4 when they go that way and do not let go of the keys. What a hoglin does behind a
	 * shield ({@code HoglinBase.throwTarget}) comes to 2 on average and 4 at most. Design choice: between them. Cost: a drop 4 blocks away can still kill.
	 */
	private static final int THROWN = 3;
	/**
	 * The same for a ravager. Vanilla: its knockback of 1.5 adds 0.75 to a side ({@code Ravager.createAttributes}, {@code LivingEntity.causeExtraKnockback})
	 * to the 0.2 that are left of the first 0.4. Derived as above: 4.5 when they stand, and 6.6 when they go that way. Design choice: between them.
	 * Cost: a drop 6 blocks away can still kill.
	 */
	private static final int THROWN_BY_A_RAVAGER = 5;
	/**
	 * The same for a ravager when a shield stops its blow ({@code Ravager.strongKnockback}). Measured in 20 blows on a shield: 13 threw the player by 6.4 to
	 * 8.1 blocks. The others stunned it, and 49 ticks later it roared, which threw the player by 7.2 to 9.6. Design choice: not to reckon with the roar.
	 * Cost: whoever stays beside it near a drop until then can still be thrown over it. In simulated fights, up to 7 of 100 ended like that.
	 */
	private static final int THROWN_FAR = 8;
	/** Vanilla: how likely it does that and is not stunned ({@code Ravager.blockedByItem}). */
	private static final double OFTEN = 0.5;
	/** Design choice: in so many directions it is looked for. Cost: a gap that is narrower than a block at the end of the throw can be missed. */
	private static final int WAYS = 16;
	private static final double WAY = 360.0 / WAYS;

	private final Ground ground;
	private final Path path;
	/** Where the feet of the player are after each tick, also in the air. */
	private final Pos[] feet;
	private final double health;
	/** What is known already: for each number of blocks, tick and direction. */
	private final Map<Integer, double[][]> known = new HashMap<>();
	private final double[] knownAnywhere;

	/**
	 * @param place  where the player belongs in the grid now
	 * @param health what they have left. Design choice: a fall costs all of it, because how deep it is or what is there is not known. Cost: they keep
	 *               away also from drops that they would live through.
	 */
	Falls(Ground ground, Pos place, Path path, double health) {
		this.ground = ground;
		this.path = path;
		this.health = health;
		feet = new Pos[path.ticks() + 1];
		feet[0] = place;
		for (int t = 1; t < feet.length; t++) feet[t] = after(feet[t - 1], path.at(t));
		knownAnywhere = new double[path.ticks() + 1];
		Arrays.fill(knownAnywhere, Double.NaN);
	}

	private static double[][] unknown(int ticks) {
		double[][] unknown = new double[ticks][WAYS];
		for (double[] ways : unknown) Arrays.fill(ways, Double.NaN);
		return unknown;
	}

	private Pos after(Pos before, At at) {
		if (before.x() == (int) Math.floor(at.x()) && before.z() == (int) Math.floor(at.z())) return before;
		Pos feet = ground.onward(before, at.x(), at.z());
		return feet == null ? before : feet;
	}

	/** What a blow in that tick costs that comes from there and throws the player the other way. */
	double cost(int tick, double toward) {
		return thrown(THROWN, tick, way(toward));
	}

	/** The same for the blow of a mob that throws them like that, when nothing stops it. */
	double cost(Hurl hurl, int tick, double toward) {
		return switch (hurl) {
			case AS_USUAL -> cost(tick, toward);
			case ANYWHERE -> Math.max(cost(tick, toward), anywhere(tick));
			case FAR -> thrown(THROWN_BY_A_RAVAGER, tick, way(toward));
		};
	}

	/** The same when a shield stops it. */
	double behindShield(Hurl hurl, int tick, double toward) {
		return switch (hurl) {
			case AS_USUAL -> 0;
			case ANYWHERE -> anywhere(tick);
			case FAR -> thrown(THROWN_FAR, tick, way(toward));
		};
	}

	/** How likely it throws them then. */
	static double often(Hurl hurl) {
		return hurl == Hurl.FAR ? OFTEN : 1;
	}

	/** What it costs on average to be thrown in that tick in any direction. */
	double anywhere(int tick) {
		int at = Math.min(tick, path.ticks());
		if (Double.isNaN(knownAnywhere[at])) knownAnywhere[at] = IntStream.range(0, WAYS).mapToDouble(way -> thrown(THROWN, at, way)).average().orElseThrow();
		return knownAnywhere[at];
	}

	private static int way(double toward) {
		return Math.floorMod(Math.round(toward / WAY), WAYS);
	}

	private double thrown(int blocks, int tick, int way) {
		int at = Math.min(tick, path.ticks());
		double[] ways = known.computeIfAbsent(blocks, _ -> unknown(path.ticks() + 1))[at];
		if (Double.isNaN(ways[way])) ways[way] = health * danger(blocks, feet[at], path.at(at), Math.toRadians(way * WAY));
		return ways[way];
	}

	private double danger(int blocks, Pos feet, At at, double toward) {
		return ground.dangerWhenThrown(feet, at.x(), at.z(), Math.sin(toward), -Math.cos(toward), blocks);
	}
}
