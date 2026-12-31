package wayfarer.client.attacking;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.client.nav.Walking;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

/** Takes a player out of the water when something attacks them there, where they can neither step aside nor stand behind their shield. Client thread only. */
final class Ashore {
	/** Design choice: to look for a shore takes a part of a tick. Cost: whoever is pushed off the way stays where they are for so long. */
	private static final int BETWEEN_LOOKS = WaitLimits.SECOND;

	private final LocalPlayer player;
	/** The way there, or null. */
	private Action walk;
	private int sinceLook = BETWEEN_LOOKS;
	/** Whether there is no shore, so that they fight in the water. Cost: one to which the water carries them later is not found. */
	private boolean none;

	Ashore(LocalPlayer player) {
		this.player = player;
	}

	/** Presses the keys for it. */
	ClientInput input() {
		return walk.input();
	}

	/**
	 * Whether the player is on their way out of the water, and turns that way. To be asked in every tick.
	 *
	 * @param grid  what is around them
	 * @param place where they belong in it
	 */
	boolean goesOn(Grid grid, Pos place) {
		sinceLook++;
		if (walk == null && !none && player.isInWater() && !player.isPassenger() && sinceLook > BETWEEN_LOOKS) look(grid, place);
		if (walk != null && walk.tick() != null) walk = null;
		return walk != null;
	}

	private void look(Grid grid, Pos place) {
		sinceLook = 0;
		if (!grid.swims(place)) return;
		PathFinder.Result way = PathFinder.ashore(grid, place, Course.MOST_PLACES);
		none = !way.found();
		if (!none) walk = Walking.sprinting(player, grid, Goal.at(way.steps().getLast()), place, way.steps());
	}
}
