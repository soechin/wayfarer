package wayfarer.core.shooting;

import java.util.List;

/** What it costs the player to shoot back at archers, one after the other. */
public final class Duel {
	/**
	 * Vanilla: a skeleton shoots once in 40 ticks on normal difficulty ({@code AbstractSkeleton.NORMAL_ATTACK_INTERVAL}), a ghast in 60 ({@code
	 * Ghast.GhastShootFireballGoal}), and a blaze three times in 178 ({@code Blaze.BlazeAttackGoal}).
	 * Design choice: the same for all. Cost: on hard difficulty skeletons shoot twice as often, so the player loses more than was foreseen.
	 */
	static final int EVERY = 40;

	/**
	 * @param arrows how many arrows kill it
	 * @param damage what one of its shots costs the player
	 */
	public record Archer(int arrows, double damage) {
	}

	private Duel() {
	}

	/**
	 * How much health that could cost. Design choice: every shot hits, and one more than there can be, because it depends on chance and on the room that there is
	 * to step aside. Cost: the player hides from some that they would have beaten.
	 *
	 * @param archers in the order in which the player kills them
	 * @param ticks   how long one arrow takes the player
	 */
	public static double cost(List<Archer> archers, int ticks) {
		double loss = archers.stream().mapToDouble(Archer::damage).max().orElse(0);
		int arrows = 0;
		for (Archer archer : archers) {
			arrows += archer.arrows();
			loss += archer.damage() * Math.ceilDiv(arrows * ticks, EVERY);
		}
		return loss;
	}
}
