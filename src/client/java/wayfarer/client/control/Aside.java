package wayfarer.client.control;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;

/**
 * Something that takes the player for a moment, such as a tick or two, so that what they are doing waits and goes on right after it. A {@link Reflex} ends it.
 * {@link PlayerControl} asks it on the client thread.
 */
public interface Aside {
	/** What it does with the player in the coming tick. */
	enum Taken {
		/** Nothing. */
		NO,
		/** They press no keys to move, but go on sneaking when they do. */
		STANDING,
		SNEAKING,
		/** They press what {@link #input} says. */
		MOVING
	}

	/**
	 * Asked before anything else in every tick in which nothing keeps the player from it. When it takes them, it has turned them and pressed what it needs for
	 * the coming tick.
	 *
	 * @param during what waits meanwhile, or null while the AI thinks
	 */
	Taken takes(LocalPlayer player, Action during);

	/** Stands in for the keyboard in a tick in which it has the player go somewhere. */
	default ClientInput input() {
		return null;
	}
}
