package wayfarer.core.control;

import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeoutException;

/**
 * Whether the player has paused the AI, and which tool it called last. The pause key and the HUD use it on the
 * client thread; tool calls check it on the MCP threads, so both fields are volatile. A call admitted just before
 * the player pauses still runs to the end.
 */
public final class Control {
	/** Design choice: the AI can still learn that it is paused and when it is resumed; nothing else runs. */
	public static final Set<String> ALLOWED_WHILE_PAUSED = Set.of("get_status");

	/** Completes when the player lets the AI go on; until they pause it, it is complete. */
	private volatile CompletableFuture<Void> resumed = CompletableFuture.completedFuture(null);
	private volatile String lastTool;
	private final Playing playing = new Playing();
	private final Notice notice = new Notice();
	private final Loot loot = new Loot();
	private final LastMove lastMove = new LastMove();

	public boolean paused() {
		return !resumed.isDone();
	}

	public void togglePause() {
		if (paused()) resumed.complete(null);
		else resumed = new CompletableFuture<>();
	}

	/**
	 * Waits until it is the turn of the AI: the player does nothing by themselves any more, and nobody has paused it. Not on the client thread, which has to go on
	 * with it.
	 *
	 * @param most      the milliseconds after which it does not wait any longer
	 * @param cancelled ends the wait as well when it completes
	 */
	public void awaitTurn(ReflexNews reflexes, long most, CompletionStage<Void> cancelled) throws Exception {
		// Pausing it ends a fight, so what counts is whether it is paused after that.
		CompletableFuture<Void> turn = reflexes.end().thenCompose(_ -> resumed);
		try {
			Handoff.await(CompletableFuture.anyOf(turn, cancelled.toCompletableFuture()), most);
		} catch (TimeoutException _) {
			// It goes on, which the reply tells.
		}
	}

	/** The last tool that was allowed to run, or null before the first call. */
	public String lastTool() {
		return lastTool;
	}

	/** Whether the AI is there, which each tool that was allowed to run shows. */
	public Playing playing() {
		return playing;
	}

	/** Whether the AI is there and the player lets it play. */
	public boolean plays() {
		return !paused() && playing.goesOn();
	}

	/** What the HUD line shows for a moment. */
	public Notice notice() {
		return notice;
	}

	/** What the line below it shows. Client thread only. */
	public Loot loot() {
		return loot;
	}

	/** What the player has just done that takes only a moment. Client thread only. */
	public LastMove lastMove() {
		return lastMove;
	}

	/** The player does this now, which takes only a moment. It is newer than a failure, and so takes its place. Client thread only. */
	public void moves(Phrase move) {
		notice.goesOn();
		lastMove.now(move);
	}

	/** Null if the tool may run now, otherwise the error to return instead. */
	public ToolResult admit(String tool) {
		if (paused() && !ALLOWED_WHILE_PAUSED.contains(tool)) {
			return ToolResult.error(ErrorCode.PAUSED, "the user paused you");
		}
		lastTool = tool;
		notice.goesOn();
		playing.called();
		return null;
	}
}
