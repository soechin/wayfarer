package wayfarer.core.others;

import wayfarer.core.control.JustTold;
import wayfarer.core.observe.News;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * What happens to the other players. Long work winds up for a {@link Matter}, so that the AI soon hears of it and decides; until it has thought about it, the calls
 * that it had sent before do nothing. Anything else is only told. The client thread says what happens, and the MCP threads take the news when they answer.
 */
public final class OthersNews implements News {
	private static final String JOINED = "player_joined";
	private static final String LEFT = "player_left";

	private final JustTold<String> told;
	/** What the AI does not know of yet, by what it is about. */
	private final Map<String, Matter> matters = new LinkedHashMap<>();
	/** Whether work has ended for these, so that the AI has to hear why, even when they are over. */
	private boolean endedWork;
	/** Who has come or gone since the AI heard of that, each with the event. */
	private final Map<String, String> moves = new LinkedHashMap<>();
	private final List<String> lines = new ArrayList<>();

	public OthersNews() {
		this(new JustTold<>());
	}

	OthersNews(JustTold<String> told) {
		this.told = told;
	}

	@Override
	public synchronized void callBegins() {
		told.callBegins();
	}

	@Override
	public synchronized void callEnds() {
		told.callEnds();
	}

	/** @param about what it is about: until the AI knows of one, the next one about the same takes its place */
	public synchronized void happens(String about, Matter matter) {
		matters.put(about, matter);
	}

	/** The same for one that is only told when the AI does not know of the one before yet. */
	public synchronized void goesOn(String about, Matter matter) {
		matters.replace(about, matter);
	}

	/** It is over, so that the AI need not hear of it any more. */
	public synchronized void isOver(String about) {
		if (!endedWork) matters.remove(about);
	}

	/** Somebody has died. */
	public synchronized void died(String name, String of, String killer) {
		lines.add(Kv.of("player_died").put("name", name).put("of", of).put("killer", killer).toString());
	}

	/** Somebody has come into the game. Who has left and come back by the time the AI hears of it is not told, and the other way round. */
	public synchronized void joined(String name) {
		if (moves.remove(name) == null) moves.put(name, JOINED);
	}

	public synchronized void left(String name) {
		if (moves.remove(name) == null) moves.put(name, LEFT);
	}

	/** Whether there is something that the AI decides about and does not know of yet. */
	public synchronized boolean isUntold() {
		return !matters.isEmpty();
	}

	/** Takes note that work winds up for that. */
	public synchronized void endsWork() {
		endedWork = true;
	}

	/** Why the AI may not start an action now, or null: the call was sent before it knew. */
	public synchronized ToolResult refusal() {
		String unknown = told.unknown();
		return unknown == null ? null : ToolResult.error(ErrorCode.INTERRUPTED, "this call was sent before you knew of this: " + unknown, JustTold.DECIDE_ANEW);
	}

	/**
	 * The reply of long work that does not begin, because something is {@link #isUntold untold}.
	 *
	 * @param doing what the player would do, such as {@code fishing}
	 */
	public synchronized ToolResult notBegun(String doing) {
		String next = all(Matter::next);
		return ToolResult.error(ErrorCode.INTERRUPTED, "before you begin with " + doing + ", decide about this: " + tell(), next + "; otherwise call it again");
	}

	/** The reply of work that has wound up. An error has no events, so it says itself what has happened. */
	public synchronized ToolResult explain(ToolResult reply) {
		return reply.ok() || matters.isEmpty() ? reply : reply.adding("; " + tell());
	}

	/** What has happened, which the AI knows from now on. */
	private String tell() {
		String events = all(Matter::event);
		matters.clear();
		endedWork = false;
		told.now(events);
		return events;
	}

	private String all(Function<Matter, String> what) {
		return matters.values().stream().map(what).distinct().collect(Collectors.joining("; "));
	}

	/** The player has left the world. */
	public synchronized void forget() {
		matters.clear();
		endedWork = false;
		moves.clear();
		lines.clear();
		told.forget();
	}

	@Override
	public synchronized List<String> take() {
		List<String> news = new ArrayList<>(matters.values().stream().map(Matter::line).toList());
		news.addAll(lines);
		moves.forEach((name, event) -> news.add(Kv.of(event).put("name", name).toString()));
		lines.clear();
		moves.clear();
		if (!matters.isEmpty()) tell();
		return news;
	}
}
