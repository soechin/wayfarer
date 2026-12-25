package wayfarer.core.attacking;

import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride.At;

import java.util.Arrays;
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
	/** Design choice: in so many directions it is looked for. Cost: a gap that is narrower than a block at the end of the throw can be missed. */
	private static final int WAYS = 16;
	private static final double WAY = 360.0 / WAYS;

	private final Ground ground;
	private final Path path;
	/** Where the feet of the player are after each tick, also in the air. */
	private final Pos[] feet;
	private final double health;
	/** What is known already, for each tick and direction. */
	private final double[][] known;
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
		known = new double[path.ticks() + 1][WAYS];
		for (double[] ways : known) Arrays.fill(ways, Double.NaN);
		knownAnywhere = new double[path.ticks() + 1];
		Arrays.fill(knownAnywhere, Double.NaN);
	}

	private Pos after(Pos before, At at) {
		if (before.x() == (int) Math.floor(at.x()) && before.z() == (int) Math.floor(at.z())) return before;
		Pos feet = ground.onward(before, at.x(), at.z());
		return feet == null ? before : feet;
	}

	/** What a blow in that tick costs that comes from there and throws the player the other way. */
	double cost(int tick, double toward) {
		return cost(Math.min(tick, path.ticks()), Math.floorMod(Math.round(toward / WAY), WAYS));
	}

	/** What it costs on average to be thrown in that tick in any direction. */
	double anywhere(int tick) {
		int at = Math.min(tick, path.ticks());
		if (Double.isNaN(knownAnywhere[at])) knownAnywhere[at] = IntStream.range(0, WAYS).mapToDouble(way -> cost(at, way)).average().orElseThrow();
		return knownAnywhere[at];
	}

	private double cost(int at, int way) {
		if (Double.isNaN(known[at][way])) known[at][way] = health * danger(feet[at], path.at(at), Math.toRadians(way * WAY));
		return known[at][way];
	}

	private double danger(Pos feet, At at, double toward) {
		return ground.dangerWhenThrown(feet, at.x(), at.z(), Math.sin(toward), -Math.cos(toward), THROWN);
	}
}
