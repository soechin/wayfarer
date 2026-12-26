package wayfarer.client.control;

import net.minecraft.client.player.ClientInput;
import wayfarer.core.result.ToolResult;

import java.util.function.Consumer;

/**
 * The small things that an action is made of, one after the other, such as to dig a block or to walk to the next one. Between two of them it looks at the
 * world as it is by then. Client thread only.
 */
public final class SmallThings {
	private final ClientInput rest = new RestInput();
	private Action running;
	/** What to do with how it ended. */
	private Consumer<ToolResult> ended;

	/** The one that the player is doing, or null while they look at the world. */
	public Action running() {
		return running;
	}

	/** Stands in for the keyboard. */
	public ClientInput input() {
		return running == null ? rest : running.input();
	}

	/**
	 * Begins with one, so that it goes on in this tick already.
	 *
	 * @param ended is told how it ended, also at once when there is nothing to begin with
	 */
	public void begin(Ready ready, Consumer<ToolResult> ended) {
		this.ended = ended;
		running = ready.action();
		if (running == null) ended.accept(ready.answer());
		else goOn();
	}

	/** Goes on with it, if there is one. */
	public void goOn() {
		ToolResult result = running == null ? null : running.tick();
		if (result == null) return;
		running = null;
		ended.accept(result);
	}

	/** Ends it where it is. It can have come so far that it counts as done. */
	public void interrupt(Action.Interruption why) {
		ToolResult result = running == null ? null : running.interrupted(why);
		if (result != null && result.ok()) ended.accept(result);
	}
}
