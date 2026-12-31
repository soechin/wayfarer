package wayfarer.core.going;

import wayfarer.core.nav.Danger;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Where one call ends on the way to a goal that is too far away for it, so that the AI can look around before the next one goes on. Each of them ends nearer to
 * the goal than it began, as otherwise two of them could lead back and forth for ever: what is loaded changes with where the player is, and the way with it. Cost:
 * where the way leads away from the goal at first, the walk is longer, until it is nearer.
 */
public final class PartWay {
	private final Route route;
	private final Goal goal;
	/** The indexes of the places on it where the player may stop, nearer to the goal than where they are. */
	private final List<Integer> stops;

	PartWay(Grid world, Route route, Goal goal) {
		this.route = route;
		this.goal = goal;
		double before = goal.distance(route.places().getFirst());
		stops = IntStream.rangeClosed(1, route.last()).filter(index -> goal.distance(route.places().get(index)) < before)
			.filter(index -> !route.doorways().contains(index) && mayStop(world, route.places().get(index))).boxed().toList();
	}

	/** The part of a route that leads to the goal: up to the first place to stop that is as far away as one walk goes, or all of it when only the goal is. */
	Route ofWhole() {
		return stops.stream().filter(this::isFar).filter(index -> index < route.last()).findFirst().map(this::upTo).orElse(route);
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

	private Route upTo(int index) {
		return route.upTo(index, goal.steps(route.places().get(index)));
	}

	/**
	 * Whether a walk may end in that place although nobody has named it: not beside something that hurts, not in the water nor on a ladder, and not in a doorway,
	 * where the player would be in the way of the door.
	 */
	public static boolean mayStop(Grid world, Pos place) {
		return world.restsAt(place) && !world.isDoorway(place) && !Danger.isBesideHarm(world, place);
	}
}
