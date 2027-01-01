package wayfarer.core.others;

import wayfarer.core.control.JustTold;
import wayfarer.core.observe.News;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * What happens to the other players. Long work winds up for a {@link Matter}, so that the AI soon hears of it and decides; until it has thought about it, the calls
 * that it had sent before do nothing. Anything else is only told. The client thread says what happens, and the MCP threads take the news when they answer.
 *
 * <p>Design choice: only the last death of each player is kept, as of the player themselves ({@code DeathNews}), because they can die many times before the AI calls
 * again. Cost: the AI does not hear of the ones before.
 */
public final class OthersNews implements News {
	private static final String JOINED = "player_joined";
	private static final String LEFT = "player_left";

	private final JustTold<String> told;
	/** What goes on and the AI does not know of yet, by what it is about. */
	private final Map<String, Matter> matters = new LinkedHashMap<>();
	/** Those for which work ends, so that the AI has to hear why, even when they are over by then. */
	private final Map<String, Matter> endedWork = new LinkedHashMap<>();
	/** Who has come or gone since the AI heard of that, each with the event. */
	private final Map<String, String> moves = new LinkedHashMap<>();
	/** Who has died since then, each with the event. */
	private final Map<String, String> deaths = new LinkedHashMap<>();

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
		endedWork.replace(about, matter);
	}

	/**
	 * It is over, so that the AI need not hear of it any more, unless work ends for it.
	 *
	 * @return whether the AI was to hear of it and now does not
	 */
	public synchronized boolean isOver(String about) {
		return matters.remove(about) != null && !endedWork.containsKey(about);
	}

	/** Somebody has died. */
	public synchronized void died(String name, String of, String killer) {
		deaths.remove(name); // so that this one comes last
		deaths.put(name, Kv.of("player_died").put("name", name).put("of", of).put("killer", killer).toString());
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
		return !matters.isEmpty() || !endedWork.isEmpty();
	}

	/** Takes note that work winds up for that. */
	public synchronized void endsWork() {
		endedWork.putAll(matters);
	}

	/** That work has ended for something else before that, so nothing needs to be explained any more. */
	public synchronized void endsOtherwise() {
		endedWork.clear();
	}

	/** {@inheritDoc} Who has come, gone or died before that is no news for it, and it knows of no work that has ended. What goes on still matters. */
	@Override
	public synchronized void connected() {
		moves.clear();
		deaths.clear();
		endsOtherwise();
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
		return reply.ok() || !isUntold() ? reply : reply.adding("; " + tell());
	}

	/** What has happened, which the AI knows from now on. */
	private String tell() {
		String events = all(Matter::event);
		matters.clear();
		endedWork.clear();
		told.now(events);
		return events;
	}

	private String all(Function<Matter, String> what) {
		return untold().stream().map(what).distinct().collect(Collectors.joining("; "));
	}

	private Collection<Matter> untold() {
		Map<String, Matter> all = new LinkedHashMap<>(endedWork);
		all.putAll(matters);
		return all.values();
	}

	/** The player has left the world. */
	public synchronized void forget() {
		matters.clear();
		endedWork.clear();
		moves.clear();
		deaths.clear();
		told.forget();
	}

	@Override
	public synchronized List<String> take() {
		List<String> news = new ArrayList<>(untold().stream().map(Matter::line).toList());
		news.addAll(deaths.values());
		moves.forEach((name, event) -> news.add(Kv.of(event).put("name", name).toString()));
		deaths.clear();
		moves.clear();
		if (isUntold()) tell();
		return news;
	}
}
