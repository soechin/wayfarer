package wayfarer.core.mining;

import wayfarer.core.nav.Pos;

import java.util.Map;

/**
 * Where to begin a {@link Tunnel}. Design choice: with a row that is all of the kind, right ahead in a wall or at the foot of stairs that lead straight down,
 * whichever the player gets to sooner. Where no row is, as in a thin layer, with the one that brings the most. Cost: they pass by what sticks out of the
 * ground, such as a small rock.
 *
 * @param from   the place to walk to, where the tunnel or the stairs begin
 * @param tunnel the tunnel, which begins at the foot of the stairs if there are any
 * @param worth  how many blocks of the kind its first row brings
 * @param ticks  how long it takes to get there
 */
public record Face(Pos from, Tunnel tunnel, int worth, double ticks) {
	/**
	 * @param places where the player can walk to, with how many ticks that takes, the nearest first
	 * @param stairs how many stairs they dig at most
	 * @return the best one, or null if there is none
	 */
	public static Face find(Map<Pos, Double> places, int stairs, Rock rock) {
		Face best = null;
		for (Map.Entry<Pos, Double> place : places.entrySet()) {
			for (Tunnel level : Tunnel.from(place.getKey())) {
				for (int down = 0; down <= stairs; down++) {
					Tunnel tunnel = level.below(down);
					double ticks = place.getValue() + down * WayIn.STEP;
					if (best != null && !best.isWorseThan(Tunnel.ROW, ticks) || down > 0 && !tunnel.isBelowAStair(rock)) break;
					// First what is fast to tell, because there are so many.
					if (isBetter(best, tunnel.kind(rock), ticks) && isBetter(best, tunnel.worth(rock), ticks)) {
						best = new Face(place.getKey(), tunnel, tunnel.worth(rock), ticks);
					}
				}
			}
		}
		return best;
	}

	private static boolean isBetter(Face best, int worth, double ticks) {
		return worth > 0 && (best == null || best.isWorseThan(worth, ticks));
	}

	private boolean isWorseThan(int other, double soon) {
		return other > worth || other == worth && soon < ticks;
	}
}
