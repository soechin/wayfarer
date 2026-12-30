package wayfarer.core.attacking;

import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.stream.Stream;

/** Whether an animal to which there is no way may be in the fence of somebody. */
public final class Pen {
	private Pen() {
	}

	/**
	 * Whether it cannot walk to the player either. Design choice: an animal in a fence cannot, whatever that is made of, but one on a ledge from which it can
	 * jump down can, so that one belongs to nobody. An animal moves about as a player does. Cost: one in a pit, or cut off from the player by a ravine, counts as
	 * shut in.
	 *
	 * @param animal the block of its feet, where there can be too little room for a player, as under leaves; then it is about where it gets to with one step
	 * @param player the place of the player
	 */
	public static boolean shutsIn(Grid grid, Pos animal, Pos player) {
		return Stream.concat(Stream.of(grid.nearestPlace(animal)), animal.beside().stream()).filter(grid::standable).findFirst()
			.map(from -> !PathFinder.find(grid, from, Goal.at(player)).found()).orElse(true);
	}
}
