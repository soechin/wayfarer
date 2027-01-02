package wayfarer.core.going;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Astray;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.others.Matter;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * One call to go somewhere: says what the player does next on the {@link Route}, and which doors they have left open behind them. They stop in
 * front of each door to open it, and close it behind them, see {@link Route#beyond}. One that a pressure plate opens they only wait for, and the
 * plate closes it again. They stop at the foot of each wall, too, to climb it, and in front of each fire, to put it out. It comes to an end, because a route leads
 * through a door from each side at most once, up each wall and through each fire only once, and each new route has one less that is open to them; and at the latest
 * when the time for a call is over.
 */
public final class Journey {
	static final String GO_ON = "call goto again with the same target to go on from there";

	/** What the player does next. */
	public sealed interface Next {
		/** Walk from one place along the others, or only to the middle of that place when there are none. */
		record Walk(Pos from, List<Pos> steps) implements Next {
		}

		record Open(Door door) implements Next {
		}

		/** Stand on the pressure plate until it has opened the door. */
		record Await(Door door) implements Next {
		}

		record Close(Door door) implements Next {
		}

		/** Get up a wall that is too high for a jump, with so many blocks under the feet. */
		record Climb(Pos foot, Pos top, int blocks) implements Next {
		}

		/** Hit that fire once. */
		record PutOut(Pos fire) implements Next {
		}

		/**
		 * Look for another way, because a door did not open, a wall was too high, a fire was not put out, fire or dragon's breath has come, or the player has stepped
		 * aside and does not get back to the route.
		 */
		record LookAgain() implements Next {
		}

		record Arrived() implements Next {
		}
	}

	/**
	 * A door that the player has opened and is to close.
	 *
	 * @param doorway the index of the place in it, or -1 when it was on another route
	 */
	private record Opened(Door door, int doorway) {
	}

	private final RouteSearch search;
	private final int maxTicks;
	/** Null while there is none, see {@link Next.LookAgain}. */
	private Route route;
	/** The index of the place on it where the player is. */
	private int at;
	/** Whether they have walked to the middle of that place and done nothing since. */
	private boolean inside;
	/** Counts as steps the index of the place on it that they have reached. */
	private final Astray astray = new Astray();
	/** How many of its doors they have come to. */
	private int opened;
	/** How many of its fires they have come to. */
	private int putOut;
	private final List<Opened> toClose = new ArrayList<>();
	private final Set<Door> leftOpen = new LinkedHashSet<>();
	/** The doors behind the player that do not open from there. */
	private final Set<Door> oneWay = new LinkedHashSet<>();
	/** The blocks that the player has placed to get up a wall and could not take away again. */
	private final List<Pos> leftBlocks = new ArrayList<>();
	private int ticks;
	/** How many of them the player has waited for a pressure plate. */
	private int waited;

	/** @param search has found the route, and leads around the doors that do not open */
	public Journey(RouteSearch search, Route route) {
		this.search = search;
		this.route = route;
		// Nobody knows how long the other ways are when a door does not open, a wall is too high or a fire is not put out. Around dragon's breath and a fire that
		// comes later, and from where the player has stepped aside, there is time, as each step may take 10 times as long as it does.
		maxTicks = route.doors().isEmpty() && route.climbs().isEmpty() && route.fires().isEmpty() ? Math.min(route.maxTicks(), WaitLimits.LONGEST_CALL) : WaitLimits.LONGEST_CALL;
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
		if (putOut < route.fires().size() && at == route.fires().get(putOut).from()) return new Next.PutOut(route.fires().get(putOut).at());
		Route.Climb climb = route.climb(at);
		if (climb != null && climb.foot() == at) return new Next.Climb(route.places().get(at), route.places().get(at + 1), climb.blocks());
		if (opened == route.doors().size()) return new Next.Arrived();
		Route.Passage passage = route.doors().get(opened);
		return passage.byItself() ? new Next.Await(passage.door()) : new Next.Open(passage.door());
	}

	/** The index of the place where the player has to stop next: to close a door, to open one, to climb, to put out a fire, or because it is the end. */
	private int stop() {
		int opensFrom = opened < route.doors().size() ? route.doors().get(opened).from() : route.last();
		Route.Climb climb = route.climb(at);
		int climbsFrom = climb == null ? opensFrom : Math.min(opensFrom, climb.foot());
		int before = putOut < route.fires().size() ? Math.min(climbsFrom, route.fires().get(putOut).from()) : climbsFrom;
		return toClose.isEmpty() ? before : Math.min(before, closesFrom());
	}

	/** The index of the place from which the player closes the first door that they have to. */
	private int closesFrom() {
		return route.beyond(toClose.getFirst().doorway());
	}

	/** Takes note that the player has done the {@link Next.Walk}. */
	public void walked() {
		at = stop();
		inside = true;
		astray.isBack();
		route.doors().subList(0, opened).stream().filter(passage -> passage.oneWay() && passage.doorway() < at).map(Route.Passage::door).forEach(oneWay::add);
	}

	/**
	 * Takes note that the {@link Next.Walk} has ended before that.
	 *
	 * @param world as it is now
	 * @param left  how many steps were left
	 * @return whether there is to be another way, because fire or dragon's breath is on the rest of this one, or the player has stepped aside and has not got to
	 *         another step since
	 */
	public boolean stopped(Grid world, int left) {
		int reached = reached(left);
		if (!astray.looksAgain(reached) && !isBarred(world, reached)) return false;
		route = null;
		return true;
	}

	/** The index of the place on the route that the player has reached, with so many steps left of the {@link Next.Walk}. */
	private int reached(int left) {
		return Math.max(at, stop() - left);
	}

	/** Whether fire or dragon's breath is on the rest of the {@link Next.Walk}. */
	private boolean isBarred(Grid world, int reached) {
		List<Pos> rest = route.places().subList(reached + 1, stop() + 1);
		return rest.stream().anyMatch(place -> world.cell(place).kind() == Cell.Kind.FIRE || world.cell(place.up(1)).kind() == Cell.Kind.FIRE)
			|| world.breath().barAny(route.places().get(reached), rest);
	}

	/**
	 * Takes note that the player has stepped aside during the {@link Next.Walk}, such as from an arrow, and can be beside the route now.
	 *
	 * @param left how many steps are left
	 */
	public void steppedAside(int left) {
		astray.steppedAside(reached(left));
	}

	/** The same for a player who does something else than walk, or has not begun yet. */
	public void steppedAside() {
		astray.steppedAside(at);
	}

	/**
	 * Takes note of how it went to {@link Next.Open} a door. One that somebody or something else has opened is not the player's to close.
	 *
	 * @param open whether it is open now, as far as the player can see
	 */
	public void opened(ToolResult reply, boolean open) {
		Route.Passage passage = route.doors().get(opened);
		if (reply.ok() ? SwitchRules.tellsOfChange(reply) : open) {
			toClose.add(new Opened(passage.door(), passage.doorway()));
			leftOpen.remove(passage.door());
		}
		cameTo(passage.door(), reply.ok() ? null : reply.reason());
	}

	/**
	 * Takes note of whether the door is open now, once in each game tick of {@link Next.Await}. The player waits as long as for a mob that is in
	 * the way of a click.
	 *
	 * @return whether the waiting is over
	 */
	public boolean awaited(boolean open) {
		if (!open && ++waited < WaitLimits.BLOCKED) return false;
		waited = 0;
		cameTo(route.doors().get(opened).door(), open ? null : "the pressure plate in front of it did not open it");
		return true;
	}

	/** @param shut why the next door on the route is not open, or null when it is */
	private void cameTo(Door door, String shut) {
		opened++;
		inside = false;
		if (shut == null) return;
		search.shut(door, shut);
		route = null;
	}

	/** The same for {@link Next.Close}. */
	public void closed(ToolResult reply, boolean open) {
		Door door = toClose.removeFirst().door();
		inside = false;
		if (!reply.ok() && open) leftOpen.add(door);
	}

	/**
	 * The same for {@link Next.Climb}.
	 *
	 * @param left the blocks for it that are still there
	 */
	public void climbed(ToolResult reply, List<Pos> left) {
		leftBlocks.addAll(left);
		inside = false;
		if (reply.ok()) {
			at++;
			return;
		}
		search.tooHigh(route.places().get(at), reply.reason());
		route = null;
	}

	/**
	 * The same for {@link Next.PutOut}.
	 *
	 * @param burns whether it still burns. It can also have gone out by itself
	 */
	public void putOut(ToolResult reply, boolean burns) {
		Pos fire = route.fires().get(putOut++).at();
		inside = false;
		if (reply.ok() || !burns) return;
		search.burns(fire, reply.reason());
		route = null;
	}

	/** Takes the other route from now on, which starts where the player is. */
	public void goOn(Route other) {
		route = other;
		at = 0;
		inside = false;
		astray.isBack();
		opened = 0;
		putOut = 0;
		toClose.replaceAll(before -> new Opened(before.door(), -1));
	}

	/**
	 * How far the player has come on the whole route, to show it, or null while there is none.
	 *
	 * @param left     how many steps are left until they stop, which is 0 while they do something else than walk
	 * @param sprinted to how many of these they sprint now
	 */
	public Way way(Grid world, int left, int sprinted) {
		if (route == null) return null;
		int reached = stop() - left;
		return route.way(world, Math.max(at, reached), reached + sprinted);
	}

	/**
	 * The reply at the end, for a player who is there, or as far on the way as one call takes them.
	 *
	 * @param closed whether the player sees that a door is not open any more, because somebody else has closed or broken it since
	 */
	public ToolResult arrived(String pos, Predicate<Door> closed) {
		return told(pos, route.left(), null, route.goOn(), closed);
	}

	/** Whether nothing is left half done where the player is, such as a door that they still have to close. */
	public boolean canEnd() {
		return toClose.isEmpty();
	}

	/**
	 * The reply for a player who stays on the way, because something has happened that the AI decides about first.
	 *
	 * @param left about how many steps it still is to where they were going
	 * @param closed as for {@link #arrived}
	 */
	public ToolResult stopped(String pos, int left, Predicate<Door> closed) {
		return told(pos, left, Matter.STOPPED, Matter.first(GO_ON), closed);
	}

	private ToolResult told(String pos, int steps, String stopped, String hint, Predicate<Door> closed) {
		Leftovers left = new Leftovers(leftOpen.stream().filter(closed.negate()).toList(), leftBlocks);
		return ToolResult.ok(Kv.of("OK").put("pos", pos).put("left", steps == 0 ? null : steps).put("stopped", stopped)
			.put("left_open", left.openTexts()).put("one_way", Leftovers.texts(List.copyOf(oneWay))).put("left_blocks", left.blockTexts()).quote("hint", hint));
	}

	/**
	 * The doors that the player has left open behind them, or has not come to close yet.
	 *
	 * @param closed as for {@link #arrived}
	 */
	public Stream<Door> open(Predicate<Door> closed) {
		return Stream.concat(leftOpen.stream(), toClose.stream().map(Opened::door)).filter(closed.negate());
	}

	/**
	 * The error of a call that ends early, with the doors that the player has left open, and with those that they do not get open again. Cost: one of
	 * these is missing when the walk ends before the next stop behind it.
	 *
	 * @param closed as for {@link #arrived}
	 */
	public ToolResult ended(ToolResult error, Predicate<Door> closed) {
		Leftovers left = new Leftovers(open(closed).toList(), leftBlocks);
		return error.adding(left.openNames()).adding(Leftovers.names("; does not open from this side: ", List.copyOf(oneWay))).adding(left.blockNames());
	}

	/**
	 * The error when the time is up, with the doors that did not open. The next call goes on from there, and tries them again.
	 *
	 * @param target where the player was to go
	 * @param pos    where they are
	 */
	public ToolResult tooLate(String target, String pos) {
		return search.withReasons(ToolResult.error(ErrorCode.STUCK, "still on the way to " + target + " after "
			+ maxTicks / WaitLimits.SECOND + " seconds, the most that this call takes; stopped at " + pos,
			GO_ON));
	}
}
