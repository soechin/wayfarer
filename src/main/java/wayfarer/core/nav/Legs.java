package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Follows a route on which the player climbs: by turns as a {@link Walker} and as a {@link Climber}, from one of the {@link Climb} moves to the next step that is
 * walked. Design choice: they stand still before each ladder and after it. Cost: some ticks each time.
 */
final class Legs implements Follower {
	/**
	 * A part of the route.
	 *
	 * @param from the index of the place where it begins
	 * @param to   the index of the one where it ends, which is the same when the player only has to get inside it
	 */
	private record Leg(int from, int to, boolean climbs) {
	}

	private final Grid grid;
	private final boolean keepsToSteps;
	/** The places of the route, from the start on. */
	private final List<Pos> places;
	private final List<Leg> legs;
	/** Which of the legs it is. */
	private int now = -1;
	private Follower leg;

	private Legs(Grid grid, Pos feet, List<Pos> places, List<Leg> legs, boolean keepsToSteps) {
		this.grid = grid;
		this.keepsToSteps = keepsToSteps;
		this.places = places;
		this.legs = legs;
		goOn(feet);
	}

	/** For a route on which nothing is climbed it is a {@link Walker} alone. The arguments are those of {@link Follower#of}. */
	static Follower of(Grid grid, Pos feet, Pos start, List<Pos> route, boolean keepsToSteps) {
		List<Pos> places = Stream.concat(Stream.of(start), route.stream()).toList();
		List<Leg> legs = legs(grid, places);
		return legs.size() == 1 && !legs.getFirst().climbs() ? new Walker(grid, start, Walker.stepsFrom(feet, start, route), keepsToSteps) : new Legs(grid, feet, places, legs, keepsToSteps);
	}

	/** By turns, beginning and ending with one that is walked, unless the player hangs there. */
	private static List<Leg> legs(Grid grid, List<Pos> places) {
		List<Leg> legs = new ArrayList<>();
		boolean climbs = grid.cell(places.getFirst()).isClimbable() && !grid.standable(places.getFirst());
		if (climbs && places.size() == 1) return List.of(new Leg(0, 0, true));
		for (int from = 0; ; climbs = !climbs) {
			int to = from;
			while (to < places.size() - 1 && Climb.leads(grid, places.get(to), places.get(to + 1)) == climbs) to++;
			// Where there is no way down or up any more, the walk finds out.
			if (to > from || !climbs) legs.add(new Leg(from, to, climbs));
			if (to == places.size() - 1 && (!climbs || grid.hangs(places.getLast()))) return legs;
			from = to;
		}
	}

	private void goOn(Pos feet) {
		Leg next = legs.get(++now);
		List<Pos> part = places.subList(next.from(), next.to() + 1);
		leg = next.climbs() ? new Climber(grid, part)
			: new Walker(grid, part.getFirst(), Walker.stepsFrom(feet, part.getFirst(), part.subList(1, part.size())), keepsToSteps);
	}

	@Override
	public Walker.Move tick(Motion m) {
		Walker.Move move = leg.tick(m);
		while (move.state() == Walker.State.ARRIVED && now < legs.size() - 1) {
			goOn(m.feet());
			move = leg.tick(m);
		}
		return move;
	}

	@Override
	public Way way() {
		Way part = leg.way();
		// The walk can begin with a step into the middle of the place where it starts, which is none of the route.
		int begun = legs.get(now).to() - part.all() + part.done();
		int reached = Math.max(legs.get(now).from(), begun);
		return new Way(IntStream.range(reached, places.size()).mapToObj(i -> Way.Spot.of(grid, places.get(i))).toList(), Way.Spot.of(grid, places.getLast()), reached,
			places.size() - 1, Math.max(0, begun + part.sprinted() - reached));
	}

	/** Derived: that of all legs, of which each walk can begin with a step into the middle of the place where it starts. */
	@Override
	public int maxTicks() {
		return legs.stream().mapToInt(one -> one.climbs() ? (one.to() - one.from()) * Walker.STEP_TICKS + 1 : Walker.maxTicks(one.to() - one.from() + 1)).sum()
			+ Walker.fallTicks(places);
	}
}
