package wayfarer.core.attacking;

/**
 * The last hit that the player has taken.
 *
 * @param ticks for how many game ticks from now on it makes others cost less, see {@link Blow#loss}
 * @param cost  the health that it has cost
 */
public record Hurt(int ticks, double cost) {
	public static final Hurt NOT = new Hurt(0, 0);
}
