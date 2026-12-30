package wayfarer.client.control;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;

/** An action that can make something drop, and is over as soon as it has done so. */
public interface Dropping extends Action {
	/** What the player does with an action of this kind to have what it drops, as one action with it. */
	@FunctionalInterface
	interface PickedUp {
		Action after(LocalPlayer player, Dropping first);
	}

	/** Where what it makes drop can be by now, or null when that is nowhere or not known yet. The last answer counts, once it has ended well. */
	AABB area();

	/** Whether the player may leave the place where it has ended to get that. When not, they only see what lies there. */
	default boolean mayFetch() {
		return true;
	}
}
