package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** What a building is made of, in the order in which a person builds it: only when nothing more can be done for one part, it is the turn of the next one. */
public enum Part {
	/** The floors, the walls, the stairs and the roof. */
	SHELL,
	/** What one uses, such as a chest or a bed, or what something else holds, such as a torch. It is brought in when the shell stands. */
	INSIDE,
	/** The doors and gates, because they are in the way of who goes in and out until everything else is there. */
	DOORS;

	/**
	 * To which part each block belongs.
	 *
	 * @param places those that need a block
	 * @param door   whether a door or a gate goes there that can still be placed when the shell stands
	 * @param inside whether what goes there can be brought in when the shell stands
	 * @param solid  whether there is a block to place others against
	 */
	public static Map<Pos, Part> of(Collection<Pos> places, Predicate<Pos> door, Predicate<Pos> inside, Predicate<Pos> solid) {
		Map<Pos, Part> parts = new HashMap<>();
		for (Pos place : places) parts.put(place, door.test(place) ? DOORS : inside.test(place) ? INSIDE : SHELL);
		// What is held by nothing but a part that comes later comes after that one, such as a slab on a chest.
		for (Part later : List.of(INSIDE, DOORS)) {
			Set<Pos> before = Hold.begins(places.stream().filter(place -> parts.get(place).compareTo(later) < 0).toList(), solid).keySet();
			Set<Pos> with = Hold.begins(places.stream().filter(place -> parts.get(place).compareTo(later) <= 0).toList(), solid).keySet();
			places.stream().filter(place -> parts.get(place).compareTo(later) < 0 && with.contains(place) && !before.contains(place))
				.collect(Collectors.toSet()).forEach(place -> parts.put(place, later));
		}
		return parts;
	}

	/** The one that comes next, or null after the last one. */
	public Part next() {
		return this == DOORS ? null : values()[ordinal() + 1];
	}

	/**
	 * Whether a block has to wait for what is below it. One that stands on another waits for that one and for those right beside it, so that a row of a wall is
	 * finished before the next one hides what is missing in it. One with nothing below it, as in a ceiling or a roof, waits for everything around that place,
	 * also across a corner, because it would be above that, and for the floor under it.
	 *
	 * @param lowest  the lowest layer of the building
	 * @param stands  whether there is a block in that place, or comes to it before a door does
	 * @param missing whether a block is still to come to that place, and hangs from others than this one
	 * @param inReach whether the player gets at that place from anywhere yet, such as at the wall of a cellar from its rim
	 */
	public static boolean waits(Pos block, int lowest, Predicate<Pos> stands, Predicate<Pos> missing, Predicate<Pos> inReach) {
		Pos below = block.down(1);
		if (stands.test(below)) return Stream.concat(Stream.of(below), below.beside().stream()).anyMatch(place -> missing.test(place) && inReach.test(place));
		for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (missing.test(below.offset(x, 0, z))) return true;
		return IntStream.iterate(below.y() - 1, y -> y >= lowest, y -> y - 1).mapToObj(y -> new Pos(block.x(), y, block.z())).filter(stands).findFirst()
			.filter(missing).isPresent();
	}
}
