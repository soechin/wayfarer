package wayfarer.core.attacking;

import java.util.Comparator;

/**
 * What comes of it when the player goes on in one way for a while. The best outlook comes first. What is compared later matters only when all before it
 * is equal, so nothing has to be weighed against something else.
 *
 * @param danger  how much more of the body slides into lava, water or a drop without a floor. Any other drop counts as what the fall costs.
 * @param dies    how likely the player loses all of their health
 * @param late    0 as long as they may still wait or when they hit something in time, see {@link Patience}. Whoever has waited long enough and does not hit
 *                anything soon goes to where they want to be the shortest way: this is how far that still is then, and without end when they do not get on.
 * @param loss    the health that it likely costs until then
 * @param saved   the health that their hits save in the rest of the fight
 * @param landing in how many ticks their next hit lands
 * @param room    how far the nearest mob stays out of its reach of the player, up to half of how much farther the player reaches, or how far they get
 *                from a creeper that swells
 * @param far     how near the player gets to where they want to be, because they can let go of the keys there
 */
public record Outlook(double danger, double dies, double late, double loss, double saved, int landing, double room, double far) implements Comparable<Outlook> {
	/** Rounding must not make a way better than another one. */
	private static final double EPSILON = 1e-6;
	/**
	 * Design choice: likelihoods of dying that differ by less than this are as good, and one below half of it is as good as none. Otherwise a player with
	 * little health would never lower the shield for a hit, however good the moment. Cost: they take such a small risk with each hit.
	 */
	private static final double RISK = 0.1;
	private static final Comparator<Outlook> ORDER = Comparator.comparingLong((Outlook one) -> rounded(one.danger)).thenComparingLong(one -> Math.round(one.dies / RISK))
		.thenComparingLong(one -> rounded(one.late)).thenComparingLong(one -> rounded(one.loss - one.saved)).thenComparingInt(Outlook::landing)
		.thenComparingLong(one -> -rounded(one.room)).thenComparingLong(one -> rounded(one.far));

	/**
	 * The best that can come of it when the player goes the same way until they hit, and then another one: that nothing hurts them any more. When that hit comes
	 * too late, so does all that comes after it.
	 */
	Outlook atBest() {
		return new Outlook(danger, 0, late, 0, saved, landing, 0, 0);
	}

	/** The same when the player goes this way only after a hit that comes that late. */
	Outlook after(double late) {
		return new Outlook(danger, dies, late, loss, saved, landing, room, far);
	}

	private static long rounded(double value) {
		return Math.round(value / EPSILON);
	}

	@Override
	public int compareTo(Outlook other) {
		return ORDER.compare(this, other);
	}
}
