package wayfarer.core.going;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.Place;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Walker;
import wayfarer.core.nav.Way;
import wayfarer.core.switching.SwitchRules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A route with the doors that have to be opened on it, the fires that have to be put out, and the walls that are too high for a jump.
 *
 * @param places   the places to step on, from the start to the end
 * @param doors    in the order in which the player comes to them
 * @param doorways which of the places are in a doorway, by their index, whether that door has to be opened or not, or in a trapdoor to open
 * @param climbs   in the order in which the player comes to them
 * @param fires    in the order in which the player comes to them
 * @param left     about how many steps it still is from the end to where the player wants to go, or 0 when the end is there
 * @param goOn     the next step for whoever is at the end and not there yet, or null
 */
public record Route(List<Pos> places, List<Passage> doors, Set<Integer> doorways, List<Climb> climbs, List<Fire> fires, int left, String goOn) {
	/**
	 * A fire on the way.
	 *
	 * @param from the index of the place in front of it, from which the player puts it out
	 */
	record Fire(int from, Pos at) {
	}

	/**
	 * A wall on the way.
	 *
	 * @param foot   the index of the place in front of it; the next one is on top
	 * @param blocks how many blocks the player needs under their feet to jump onto it
	 */
	record Climb(int foot, int blocks) {
	}

	/**
	 * A door on the way.
	 *
	 * @param doorway  the index of the place in it, which is the first one of several for a trapdoor
	 * @param byItself whether a pressure plate opens it, on the place from which the player would open it otherwise
	 * @param oneWay   whether the player does not get it open again from the place behind it
	 */
	record Passage(Door door, int doorway, boolean byItself, boolean oneWay) {
		/** The index of the place from which the player opens it: the one before the doorway, or the doorway itself when they set out there. */
		int from() {
			return Math.max(0, doorway - 1);
		}
	}

	/** @param steps the route that was found in that world, without the start */
	public static Route of(Doors world, Pos start, List<Pos> steps) {
		List<Pos> places = new ArrayList<>(List.of(start));
		Map<Integer, Door> hatches = new HashMap<>();
		Set<Integer> doorways = new HashSet<>();
		for (Pos step : steps) {
			Doors.Through way = world.through(places.getLast(), step);
			if (way != null) {
				hatches.put(places.size(), way.hatch());
				for (Pos inside : way.inside()) {
					doorways.add(places.size());
					places.add(inside);
				}
			}
			places.add(step);
		}
		List<Passage> doors = new ArrayList<>();
		List<Climb> climbs = new ArrayList<>();
		// A winding way can come past the same one again.
		Map<Pos, Fire> fires = new LinkedHashMap<>();
		for (int i = 0; i < places.size(); i++) {
			int from = i - 1;
			if (i > 0) world.toPutOut(places.get(from), places.get(i)).forEach(fire -> fires.putIfAbsent(fire, new Fire(from, fire)));
			if (hatches.containsKey(i)) doors.add(new Passage(hatches.get(i), i, false, false));
			// Nothing else is to be done in a trapdoor.
			if (doorways.contains(i)) continue;
			Pos place = places.get(i);
			if (world.isDoorway(place)) doorways.add(i);
			Pos before = i == 0 ? null : places.get(i - 1);
			Pos after = i == places.size() - 1 ? null : places.get(i + 1);
			Door door = world.toOpen(before, place, after);
			if (door != null) doors.add(new Passage(door, i, door.opensByItself(before), !door.opensFrom(after)));
			int blocks = after == null ? 0 : lift(world.place(place), world.place(after));
			if (blocks > 0) climbs.add(new Climb(i, blocks));
		}
		return new Route(places, doors, doorways, climbs, List.copyOf(fires.values()), 0, null);
	}

	/** How many blocks the player needs to get there from the place before; none where one of them is no place to stand, because they swim or hang there. */
	private static int lift(Place from, Place to) {
		return from == null || to == null ? 0 : Moves.lift(from, to);
	}

	/** Only the way up to the place with that index, which is in no doorway, for a player who still has so many steps to go from there and does that next. */
	Route upTo(int index, int left, String goOn) {
		return new Route(places.subList(0, index + 1), doors.stream().filter(door -> door.doorway() < index).toList(),
			doorways.stream().filter(doorway -> doorway < index).collect(Collectors.toSet()), climbs.stream().filter(climb -> climb.foot() < index).toList(),
			fires.stream().filter(fire -> fire.from() < index).toList(), left, goOn);
	}

	/** What is in the places of the fires once the player has come to the place with that index, for {@link Grid#with(Map)}. */
	Map<Pos, Cell> putOut(int index) {
		return fires.stream().filter(fire -> fire.from() < index).collect(Collectors.toMap(Fire::at, _ -> Cell.OPEN));
	}

	/**
	 * The way up to the first hurdle on it.
	 *
	 * @param hasRoom whether that is a place for somebody who does not climb, and none in a doorway
	 */
	public Hurdle.Leg leg(Predicate<Pos> hasRoom) {
		for (int at = 0; at <= last(); at++) {
			Hurdle next = hurdle(at, hasRoom);
			if (next != null) return new Hurdle.Leg(places.subList(1, at + 1), next);
		}
		return new Hurdle.Leg(places.subList(1, places.size()), null);
	}

	private Hurdle hurdle(int at, Predicate<Pos> hasRoom) {
		Fire fire = fire(at);
		if (fire != null) return new Hurdle.Burning(places.get(at), fire.at());
		Passage passage = passage(at);
		if (passage != null) return new Hurdle.Shut(places.get(at), passage.door());
		Climb climb = climb(at);
		if (climb != null && climb.foot() == at) return new Hurdle.Wall(places.get(at), climb.blocks());
		if (at == last() || !isNarrow(at, hasRoom) && !isNarrow(at + 1, hasRoom)) return null;
		int end = at + 1;
		while (end < last() && isNarrow(end, hasRoom) && passage(end) == null && fire(end) == null) end++;
		return new Hurdle.Narrow(places.get(at), places.subList(at + 1, end + 1));
	}

	private boolean isNarrow(int index, Predicate<Pos> hasRoom) {
		return climbsTo(index) || !hasRoom.test(places.get(index));
	}

	/** The door that the player opens from the place with that index, or null. */
	private Passage passage(int at) {
		return doors.stream().filter(door -> door.from() == at).findFirst().orElse(null);
	}

	/** The first fire that the player puts out from the place with that index, or null. */
	private Fire fire(int at) {
		return fires.stream().filter(fire -> fire.from() == at).findFirst().orElse(null);
	}

	/** How many blocks the player needs for all walls together. */
	int blocks() {
		return climbs.stream().mapToInt(Climb::blocks).sum();
	}

	/** The next wall for a player who is at the place with that index, or null. */
	Climb climb(int at) {
		return climbs.stream().filter(climb -> climb.foot() >= at).findFirst().orElse(null);
	}

	/** The index of the end, which is also how many blocks long the way is. */
	public int last() {
		return places.size() - 1;
	}

	/**
	 * The index of the place from which the player closes a door that they have come through: the first one after that one which is in no doorway.
	 * Where the way turns in a doorway before that, it is there, because the wall can hide the door from behind the corner. Or else it is the end. Nobody
	 * closes a trapdoor that they are in.
	 */
	int beyond(int index) {
		boolean hatch = doors.stream().anyMatch(passage -> passage.doorway() == index && passage.door().isHatch());
		int beyond = index + 1;
		while (beyond < last() && doorways.contains(beyond) && (hatch || goesStraightOn(beyond))) beyond++;
		return Math.min(beyond, last());
	}

	/** Whether the way does not turn in that place, which is not the end. It cannot turn at the start. */
	private boolean goesStraightOn(int index) {
		return index == 0 || places.get(index).straightOn(places.get(index - 1), places.get(index + 1));
	}

	/**
	 * Derived: the most game ticks that it takes without a wall to climb or a fire to put out. The player opens and closes each door and walks before each
	 * click, after each ladder and to the end, and every one of these walks can begin with a step into the middle of the place where they are.
	 */
	int maxTicks() {
		int clicks = 2 * doors.size();
		return last() * Walker.STEP_TICKS + Walker.fallTicks(places) + (clicks + ladders() + 1) * Walker.maxTicks(1) + clicks * SwitchRules.Kind.DOOR.maxTicks();
	}

	/** How often the player gets up or down in the same column, for as many blocks as it is. */
	private int ladders() {
		return (int) IntStream.range(1, places.size()).filter(index -> climbsTo(index) && !climbsTo(index - 1)).count();
	}

	private boolean climbsTo(int index) {
		return index > 0 && places.get(index).sameColumn(places.get(index - 1));
	}

	/**
	 * How far a player has come on it.
	 *
	 * @param reached  the index of the place that they have reached last
	 * @param sprinted that of the one to which they sprint now, or one that is no farther than {@code reached}
	 */
	Way way(Grid world, int reached, int sprinted) {
		List<Way.Spot> ahead = places.subList(reached, places.size()).stream().map(place -> Way.Spot.of(world, place)).toList();
		return new Way(ahead, Way.Spot.of(world, places.getLast()), reached, last(), Math.max(0, sprinted - reached));
	}
}
