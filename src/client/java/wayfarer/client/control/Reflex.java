package wayfarer.client.control;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.core.nav.Goal;
import wayfarer.core.result.ToolResult;

/** What the player does by themselves, without a call of the AI. {@link PlayerControl} asks it on the client thread. */
public interface Reflex {
	/** Why the action that runs then ends. One that {@link Action#outlasts} it goes on, and then the reflex is not asked. */
	Action.Interruption why();

	/**
	 * What the player has to do at once, before anything else, or null. Asked in every tick in which nothing keeps them from it. What it
	 * answers is started in any case.
	 *
	 * @param toward where the player is going now, or null
	 */
	Action react(LocalPlayer player, Goal toward);

	/**
	 * What {@link #react} answered last is over.
	 *
	 * @param reply null if it had a bug
	 * @param bug   null if it had none
	 */
	void ended(ToolResult reply, Throwable bug);

	/** Why the AI has to look first at what has happened before it can start an action, or null. */
	ToolResult untold();
}
