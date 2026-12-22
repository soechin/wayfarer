package wayfarer.client.control;

import net.minecraft.client.player.ClientInput;
import wayfarer.core.result.ToolResult;

/** Something the player does for the AI over several ticks, such as a walk. {@link PlayerControl} runs it on the client thread. */
public interface Action {
	/** Why an action ended before it was over by itself. */
	enum Interruption {
		LEFT_WORLD,
		/** The player respawned or changed dimension, which makes a new player object. */
		RESPAWNED,
		PAUSED,
		DIED,
		CANCELLED
	}

	/** What the player is doing, for a call that has to wait, such as {@code walking to 1,2,3}. */
	String doing();

	/** Stands in for the keyboard while the action runs. */
	ClientInput input();

	/** The most game ticks the action can last. */
	int maxTicks();

	/** Does what one game tick needs; answers the reply when the action is over, otherwise null. */
	ToolResult tick();

	/** The reply when the action ends early. */
	ToolResult interrupted(Interruption why);
}
