package wayfarer.core.attacking;

import wayfarer.core.nav.Stride.At;

import java.util.List;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.IntStream;

/**
 * A creeper that is about to explode.
 *
 * @param mob  the index of that creeper among the mobs that come to the player
 * @param in   in how many game ticks
 * @param cost the health that it costs a player who is so many blocks away then
 */
public record Blast(int mob, int in, DoubleUnaryOperator cost) {
	/**
	 * Vanilla: a creeper that swells goes on until the player is 7 blocks away ({@code SwellGoal.tick}), which is farther than it reaches. Design
	 * choice: 0.4 more, because it is seen late.
	 */
	private static final double AWAY = 7.4;

	/**
	 * What it does to a player who goes along this path, or nothing when it does not come to that: the creeper has been killed, or the player has got away
	 * from it, or it is later than the path goes.
	 *
	 * @param creeper where it is, after each tick from now on
	 * @param dead    when it is killed, or later than the path goes
	 */
	List<Blow> blows(Path path, List<Pursuit> creeper, int dead) {
		int tick = in + 1;
		if (tick > path.ticks() || dead < tick || IntStream.range(0, tick).anyMatch(t -> far(path, creeper, t) > AWAY)) return List.of();
		Pursuit there = creeper.get(tick);
		At player = path.at(tick);
		return List.of(new Blow(tick, Blow.toward(there.x() - player.x(), there.z() - player.z()), 0, cost.applyAsDouble(far(path, creeper, tick)), List.of(), 1, true));
	}

	/**
	 * How far the player is from where it leaves them alone, as a number below 0, or 0. Design choice: on average until it explodes, so that they get away
	 * at once and not at the last moment.
	 */
	double room(Path path, List<Pursuit> creeper) {
		return IntStream.rangeClosed(1, Math.min(in + 1, path.ticks())).mapToDouble(t -> Math.min(0, far(path, creeper, t) - AWAY)).average().orElseThrow();
	}

	private static double far(Path path, List<Pursuit> creeper, int tick) {
		return path.at(tick).distance(creeper.get(tick).x(), creeper.get(tick).z());
	}
}
