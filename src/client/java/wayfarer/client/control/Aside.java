package wayfarer.client.control;

import net.minecraft.client.player.LocalPlayer;

/**
 * Something that takes the player for a moment, such as a tick or two, so that what they are doing waits and goes on right after it. A {@link Reflex} ends it.
 * {@link PlayerControl} asks it on the client thread.
 */
public interface Aside {
	/**
	 * Asked before anything else in every tick in which nothing keeps the player from it. When it answers true, it has turned the player and pressed what it
	 * needs for the coming tick, in which they do not walk.
	 */
	boolean takes(LocalPlayer player);
}
