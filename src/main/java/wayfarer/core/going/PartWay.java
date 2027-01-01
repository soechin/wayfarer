package wayfarer.core.going;

import wayfarer.core.nav.Danger;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Where one call ends on the way to a goal that is too far away for it, so that the AI can look around before the next one goes on. Each of them ends nearer to
 * the goal than it began, as otherwise two of them could lead back and forth for ever: what is loaded changes with where the player is, and the way with it. Cost:
 * where the way leads away from the goal at first, the walk is longer, until it is nearer.
 *
 * <p>A call also ends before a goal that {@link Danger#isDeadly}, unless the AI says that it means to stand there, because it cannot see that from the
 * coordinates. Cost: one more call where it does.
 */
public final class PartWay {
	private static final String ANYWAY = "call goto again with the same target and anyway=true";

	private final Grid world;
	private final Route route;
	private final Goal goal;
	private final boolean anyway;
	/** The indexes of the places on it where the player may stop, nearer to the goal than where they are. */
	private final List<Integer> stops;

	/** @param anyway whether it may end in a place that is deadly, too */
	PartWay(Grid world, Route route, Goal goal, boolean anyway) {
		this.world = world;
		this.route = route;
		this.goal = goal;
		this.anyway = anyway;
		double before = goal.distance(route.places().getFirst());
		stops = IntStream.rangeClosed(1, route.last()).filter(index -> goal.distance(route.places().get(index)) < before)
			.filter(this::mayEnd).boxed().toList();
	}

	/**
	 * The part of a route that leads to the goal: up to the first place to stop that is as far away as one walk goes, or all of it when only the goal is. When the
	 * player had better not end there, up to the last place on it that is less dangerous, or null when there is none. Whoever is there already stays.
	 *
	 * @param far whether the goal is too far away for one call
	 */
	Route ofWhole(boolean far) {
		if (far) {
			Route part = stops.stream().filter(this::isFar).filter(index -> index < route.last()).findFirst().map(this::upTo).orElse(null);
			if (part != null) return part;
		}
		Pos end = route.places().getLast();
		Grid there = worldAt(route.last());
		if (anyway || route.last() == 0 || !Danger.isDeadly(there, end)) return route;
		return IntStream.iterate(route.last() - 1, index -> index > 0, index -> index - 1).filter(this::mayEnd).boxed().findFirst()
			.map(index -> route.upTo(index, left(index), name(end) + " is " + Danger.deadly(there, end) + ", so this walk ended before it; to go there all the same, " + ANYWAY))
			.orElse(null);
	}

	/**
	 * The part of a route that leads to the nearest place to the goal that was found, from which nobody knows the way: up to such a stop, or else to the last one
	 * there is. Null when there is none, because the player gets no nearer.
	 */
	Route ofKnown() {
		return stops.stream().filter(this::isFar).findFirst().or(() -> stops.reversed().stream().findFirst()).map(this::upTo).orElse(null);
	}

	private boolean isFar(int index) {
		return route.places().getFirst().distance(route.places().get(index)) >= PathFinder.MAX_DISTANCE;
	}

	private boolean mayEnd(int index) {
		Pos place = route.places().get(index);
		Grid there = worldAt(index);
		return !route.doorways().contains(index) && mayStop(there, place) && (anyway || !Danger.isDeadly(there, place));
	}

	/** The world for a player who has come to the place with that index, and has put out the fires on the way there. */
	private Grid worldAt(int index) {
		return world.with(route.putOut(index));
	}

	private Route upTo(int index) {
		return route.upTo(index, left(index), Danger.isDeadly(worldAt(index), route.places().get(index)) ? ANYWAY + " to go on from there" : Journey.GO_ON);
	}

	private int left(int index) {
		return goal.steps(route.places().get(index));
	}

	private static String name(Pos place) {
		return Coords.block(place.x(), place.y(), place.z());
	}

	/** The answer when the way ends in such a place and none before that is less dangerous. */
	public static ToolResult refusal(Grid world, Pos end) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, name(end) + " is " + Danger.deadly(world, end) + ", and on the way there is no safer place to stop nearer to it",
			"to go there all the same, " + ANYWAY + "; otherwise pick another target");
	}

	/** The error that there is no way, when the nearest place that it names is one to which the player goes only when the AI says so. */
	public static ToolResult withNearest(ToolResult error, Grid world, Pos start, Pos nearest) {
		return nearest == null || nearest.equals(start) || !Danger.isDeadly(world, nearest) ? error
			: error.adding(", " + Danger.deadly(world, nearest) + ", where goto goes only with anyway=true");
	}

	/**
	 * Whether a walk may end in that place although nobody has named it: not beside something that hurts nor on a floor that burns, not in the water nor on a ladder, and not in a doorway,
	 * where the player would be in the way of the door.
	 */
	public static boolean mayStop(Grid world, Pos place) {
		return world.restsAt(place) && !world.isDoorway(place) && !world.burns(place) && !Danger.isBesideHarm(world, place);
	}
}
