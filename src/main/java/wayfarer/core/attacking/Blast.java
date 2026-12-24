package wayfarer.core.attacking;

import wayfarer.core.nav.Stride.At;

import java.util.List;

/**
 * A creeper that is about to explode.
 *
 * @param in     in how many game ticks
 * @param damage about what that costs a player who stays near
 */
public record Blast(double x, double z, int in, double damage) {
	/**
	 * Vanilla: a creeper that swells goes on until the player is 7 blocks away ({@code SwellGoal.tick}), which is farther than it reaches. Design
	 * choice: 0.4 more, because it is seen late.
	 */
	private static final double AWAY = 7.4;

	/**
	 * What it likely costs a player who goes along this path, less by the same for each block. Design choice: on average over the path, so that they
	 * get away from it at once and not at the last moment.
	 */
	double cost(List<At> path) {
		return damage * path.stream().mapToDouble(player -> Math.max(0, 1 - player.distance(x, z) / AWAY)).average().orElseThrow();
	}
}
