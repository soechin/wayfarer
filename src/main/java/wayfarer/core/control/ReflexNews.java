package wayfarer.core.control;

import wayfarer.core.observe.News;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.LongSupplier;

/**
 * What the player has done by themselves, such as fighting mobs that attacked them. Until the AI has been told and has thought about it, it may not start an
 * action, because what it has planned comes from before that. The client thread says what happens, and the MCP threads take the news when they answer.
 */
public final class ReflexNews implements News {
	private final JustTold<Reaction> told;
	/** What the player is doing now, or null. */
	private Reaction now;
	/** Whether that ends something else that they did by themselves, which is not over yet. */
	private boolean endsAnother;
	/** The last one that is over and that the AI does not know of yet, or null. */
	private Reaction past;
	private final List<String> lines = new ArrayList<>();
	/** See {@link #end()}. */
	private CompletableFuture<Void> end = CompletableFuture.completedFuture(null);

	public ReflexNews() {
		told = new JustTold<>();
	}

	/** @param clock the time in milliseconds */
	ReflexNews(LongSupplier clock) {
		told = new JustTold<>(clock);
	}

	@Override
	public synchronized void callBegins() {
		told.callBegins();
	}

	@Override
	public synchronized void callEnds() {
		told.callEnds();
	}

	/** It can begin while something else goes on, such as when a player who fights gets into lava. Then the other is {@link #over} first. */
	public synchronized void begin(Reaction reaction) {
		endsAnother = now != null;
		if (!endsAnother) end = new CompletableFuture<>();
		now = reaction;
	}

	/** Completes when the player does nothing by themselves any more, and is complete when they do nothing now. */
	synchronized CompletableFuture<Void> end() {
		return end;
	}

	/** What went on is over; {@code line} tells how it went. */
	public synchronized void over(String line) {
		lines.add(line);
		if (endsAnother) {
			endsAnother = false;
			return;
		}
		past = now;
		now = null;
		end.complete(null);
	}

	/** Tells of something that does not keep the AI from going on. */
	public synchronized void tell(String line) {
		lines.add(line);
	}

	/** Whether the player is doing something by themselves now. */
	public synchronized boolean goesOn() {
		return now != null;
	}

	/** Why the AI may not start an action now, or null. */
	public synchronized ToolResult refusal() {
		if (now != null) return ToolResult.error(now.error(), now.now());
		if (past != null) return ToolResult.error(past.error(), past.past(), "call get_status to see how it went, then go on");
		Reaction unknown = told.unknown();
		return unknown == null ? null : ToolResult.error(unknown.error(), unknown.past() + ", and this call was sent before you knew how that went", JustTold.DECIDE_ANEW);
	}

	/** The player has left the world. */
	public synchronized void forget() {
		now = null;
		endsAnother = false;
		past = null;
		told.forget();
		lines.clear();
		end.complete(null);
	}

	/** {@inheritDoc} What is not over yet is told each time. */
	@Override
	public synchronized List<String> take() {
		List<String> news = new ArrayList<>(lines);
		if (now != null) news.add(now.event());
		lines.clear();
		if (past != null) {
			told.now(past);
			past = null;
		}
		return news;
	}
}
