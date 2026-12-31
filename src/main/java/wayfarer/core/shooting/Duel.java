package wayfarer.core.shooting;

import java.util.List;

/** What it costs the player to shoot back at archers, one after the other. */
public final class Duel {
	/**
	 * @param arrows how many arrows kill it
	 * @param damage what one of its shots costs the player
	 * @param every  how many game ticks go by from one of them to the next
	 */
	public record Archer(int arrows, double damage, int every) {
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
			loss += archer.damage() * Math.ceilDiv(arrows * ticks, archer.every());
		}
		return loss;
	}
}
