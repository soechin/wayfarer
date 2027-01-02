package wayfarer.core.attacking;

import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** Whether an animal to which there is no way may be in the fence of somebody. */
public final class Pen {
	private Pen() {
	}

	/**
	 * Whether it cannot walk to the player either. Design choice: an animal in a fence cannot, whatever that is made of, but one on a ledge from which it can
	 * jump down can, so that one belongs to nobody. An animal moves about as a player does, except for where it is now: a pig or a chicken also stands where
	 * there is only one block of room, such as under leaves or in a hollow in the rock. Then it is about where it gets to with one step, down included. Cost: one
	 * in a pit, cut off from the player by a ravine, or farther in where there is so little room, counts as shut in.
	 *
	 * @param animal the block of its feet. It can have no floor: for one in the middle of a jump, or at the edge of a block that still holds it up
	 * @param player the place of the player
	 */
	public static boolean shutsIn(Grid grid, Pos animal, Pos player) {
		return Stream.concat(Stream.of(grid.nearestPlace(animal)), animal.beside().stream()).map(at -> landing(grid, at)).filter(Objects::nonNull).findFirst()
			.map(from -> !PathFinder.find(grid, from, Goal.at(player)).found()).orElse(true);
	}

	/** Where somebody stands who gets into that block, which is lower when it has no floor, or null when it has no room for them or they would fall too far. */
	private static Pos landing(Grid grid, Pos at) {
		for (Pos place = at; at.y() - place.y() <= grid.mostDrop(); place = place.down(1)) {
			if (grid.standable(place)) return place;
			if (!grid.open(List.of(place))) return null;
		}
		return null;
	}
}
