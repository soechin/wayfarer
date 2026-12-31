package wayfarer.client.sailing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

/**
 * The boat that the player has put onto the water last, or for which a reply has said last that they come back for it. With that they may go on, also when they have
 * got out of it: one that they know nothing of can be somebody else's.
 */
final class OwnBoat {
	private AbstractBoat last;

	void put(AbstractBoat boat) {
		last = boat;
	}

	boolean is(AbstractBoat boat) {
		return boat == last;
	}

	/** That one if it is still there, or null. */
	AbstractBoat near(LocalPlayer player) {
		// None is kept any longer than it is there, because it knows its whole world.
		if (last != null && (last.isRemoved() || last.level() != player.level())) last = null;
		return last;
	}
}
