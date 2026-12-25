package wayfarer.core.going;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * One call to go somewhere: says what the player does next on the {@link Route}, and which doors they have left open behind them. They stop in
 * front of each door to open it, and close it from the first place behind it that is no doorway. It comes to an end, because each door is on a
 * route only once, and each new route has one door less that opens.
 */
public final class Journey {
	/** What the player does next. */
	public sealed interface Next {
		/** Walk from one place along the others, or only to the middle of that place when there are none. */
		record Walk(Pos from, List<Pos> steps) implements Next {
		}

		record Open(Door door) implements Next {
		}

		record Close(Door door) implements Next {
		}

		/** Look for another way, because a door did not open. */
		record LookAgain() implements Next {
		}

		record Arrived() implements Next {
		}
	}

	/**
	 * Design choice: 2 more minutes, for other ways when a door does not open. That is enough for about 500 steps ({@code Moves.ticks}). Cost: the
	 * AI can wait that much longer for a player who goes from door to door and finds none that opens.
	 */
	static final int DETOUR_TICKS = 120 * WaitLimits.SECOND;

	/**
	 * A door that the player has opened and is to close.
	 *
	 * @param doorway the index of the place in it, or -1 when it was on another route
	 */
	private record Opened(Door door, int doorway) {
	}

	private final RouteSearch search;
	private final int maxTicks;
	/** Null while there is none, because a door on it did not open. */
	private Route route;
	/** The index of the place on it where the player is. */
	private int at;
	/** Whether they have walked to the middle of that place and done nothing since. */
	private boolean inside;
	/** How many of its doors they have come to. */
	private int opened;
	private final List<Opened> toClose = new ArrayList<>();
	private final Set<Door> leftOpen = new LinkedHashSet<>();
	private int ticks;

	/** @param search has found the route, and leads around the doors that do not open */
	public Journey(RouteSearch search, Route route) {
		this.search = search;
		this.route = route;
		maxTicks = route.maxTicks() + (route.doors().isEmpty() ? 0 : DETOUR_TICKS);
	}

	/** The most game ticks that it can take. */
	public int maxTicks() {
		return maxTicks;
	}

	/** Counts one more game tick; whether it is the last one there is. */
	public boolean tick() {
		return ++ticks >= maxTicks;
	}

	public Next next() {
		if (route == null) return new Next.LookAgain();
		int stop = stop();
		// A click can take long enough for a mob to push the player aside.
		if (stop > at || !inside) return new Next.Walk(route.places().get(at), route.places().subList(at + 1, stop + 1));
		if (!toClose.isEmpty() && at == closesFrom()) return new Next.Close(toClose.getFirst().door());
		return opened < route.doors().size() ? new Next.Open(route.doors().get(opened).door()) : new Next.Arrived();
	}

	/** The index of the place where the player has to stop next: to close a door, to open one, or because it is the end. */
	private int stop() {
		int opensFrom = opened < route.doors().size() ? route.doors().get(opened).from() : route.last();
		return toClose.isEmpty() ? opensFrom : Math.min(opensFrom, closesFrom());
	}

	/** The index of the place from which the player closes the first door that they have to. */
	private int closesFrom() {
		return route.beyond(toClose.getFirst().doorway());
	}

	/** Takes note that the player has done the {@link Next.Walk}. */
	public void walked() {
		at = stop();
		inside = true;
	}

	/**
	 * Takes note of how it went to {@link Next.Open} a door. One that somebody or something else has opened is not the player's to close.
	 *
	 * @param open whether it is open now, as far as the player can see
	 */
	public void opened(ToolResult reply, boolean open) {
		Route.Passage passage = route.doors().get(opened++);
		inside = false;
		if (reply.ok() ? SwitchRules.tellsOfChange(reply) : open) {
			toClose.add(new Opened(passage.door(), passage.doorway()));
			leftOpen.remove(passage.door());
		}
		if (reply.ok()) return;
		search.shut(passage.door(), reply.reason());
		route = null;
	}

	/** The same for {@link Next.Close}. */
	public void closed(ToolResult reply, boolean open) {
		Door door = toClose.removeFirst().door();
		inside = false;
		if (!reply.ok() && open) leftOpen.add(door);
	}

	/** Takes the other route from now on, which starts where the player is. */
	public void goOn(Route other) {
		route = other;
		at = 0;
		inside = false;
		opened = 0;
		toClose.replaceAll(before -> new Opened(before.door(), -1));
	}

	/**
	 * How far the player has come on the whole route, to show it, or null while there is none.
	 *
	 * @param left how many steps are left until they stop, which is 0 while they do something else than walk
	 * @param most how many of the next places to show
	 */
	public Way way(Grid world, int left, int most) {
		return route == null ? null : route.way(world, Math.max(at, stop() - left), most);
	}

	/**
	 * The reply at the end, for a player who is there.
	 *
	 * @param closed whether the player sees that a door is not open any more, because somebody else has closed or broken it since
	 */
	public ToolResult arrived(String pos, Predicate<Door> closed) {
		String open = leftOpen.stream().filter(closed.negate()).map(Door::text).collect(Collectors.joining(";"));
		return ToolResult.ok(Kv.of("OK").put("pos", pos).put("left_open", open.isEmpty() ? null : open));
	}

	/**
	 * The error of a call that ends early, with the doors that the player has left open.
	 *
	 * @param closed as for {@link #arrived}
	 */
	public ToolResult ended(ToolResult error, Predicate<Door> closed) {
		String open = Stream.concat(leftOpen.stream(), toClose.stream().map(Opened::door)).filter(closed.negate()).map(Door::name)
			.collect(Collectors.joining(", "));
		return open.isEmpty() ? error : error.adding("; left open: " + open);
	}

	/**
	 * The error when the time is up.
	 *
	 * @param target where the player was to go
	 * @param pos    where they are
	 */
	public static ToolResult tooLate(String target, String pos) {
		return ToolResult.error(ErrorCode.STUCK, "found no way to " + target + " in time, because doors did not open; stopped at " + pos);
	}
}
