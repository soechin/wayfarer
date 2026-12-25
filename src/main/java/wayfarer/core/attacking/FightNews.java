package wayfarer.core.attacking;

import wayfarer.core.observe.News;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * What the player has done by themselves against mobs that attacked them. Until the AI has been told, it may not start an action, because
 * what it has planned comes from before the fight. The client thread says what happens, and the MCP threads take the news when they answer.
 */
public final class FightNews implements News {
	/** The kinds of mobs that the player is fighting off now, or null. */
	private String fighting;
	/** Those of the fights that are over and that the AI does not know of yet, or null. */
	private String fought;
	private final List<String> lines = new ArrayList<>();
	/** Completes when the fight that goes on is over. */
	private CompletableFuture<Void> end = CompletableFuture.completedFuture(null);

	/** @param by the kinds of mobs that attack */
	public synchronized void begin(String by) {
		fighting = by;
		end = new CompletableFuture<>();
	}

	/**
	 * Waits until the player is not fighting by themselves any more. Not on the client thread, which has to go on with the fight.
	 *
	 * @param most      the milliseconds after which it does not wait any longer
	 * @param cancelled ends the wait as well when it completes
	 */
	public void awaitEnd(long most, CompletionStage<Void> cancelled) throws InterruptedException, ExecutionException {
		CompletableFuture<Void> over;
		synchronized (this) {
			over = end;
		}
		try {
			CompletableFuture.anyOf(over, cancelled.toCompletableFuture()).get(most, TimeUnit.MILLISECONDS);
		} catch (TimeoutException _) {
			// The fight goes on, which take() tells.
		}
	}

	/** The fight is over; {@code line} tells how it went. */
	public synchronized void over(String line) {
		fought = fighting;
		fighting = null;
		lines.add(line);
		end.complete(null);
	}

	/** Tells of something that does not keep the AI from going on. */
	public synchronized void tell(String line) {
		lines.add(line);
	}

	/** The kinds of mobs that the player is fighting off now, or null. */
	public synchronized String fighting() {
		return fighting;
	}

	/** Why the AI may not start an action now, or null. */
	public synchronized ToolResult refusal() {
		if (fighting != null) return ToolResult.error(ErrorCode.ATTACKED, "you are fighting off " + fighting);
		return fought == null ? null : ToolResult.error(ErrorCode.ATTACKED, "you have been attacked by " + fought, "call get_status to see how it went, then go on");
	}

	/** The player has left the world. */
	public synchronized void forget() {
		fighting = null;
		fought = null;
		lines.clear();
		end.complete(null);
	}

	/** {@inheritDoc} A fight that is not over yet is told each time. */
	@Override
	public synchronized List<String> take() {
		List<String> told = new ArrayList<>(lines);
		if (fighting != null) told.add(Kv.of("attacked").put("by", fighting).put("fighting", true).toString());
		lines.clear();
		fought = null;
		return told;
	}
}
