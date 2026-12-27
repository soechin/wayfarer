package wayfarer.client.building;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Region;

/**
 * Where the player gets to when it is the turn of a layer: when all is there that belongs below it. From there they get at what comes to the layer, also when
 * it is out of their sight now and will be so again when the building is finished, such as the roof of a high tower. They go up with the building: where
 * they get to while they place one layer, they begin with the next one. One for each building. Client thread only.
 */
final class Turns {
	/** What was found for a layer. */
	private static final class Turn {
		/** What was there already from this layer on, because nothing else in the building changes the answer. */
		private Set<Pos> above = Set.of();
		/** Those of the world by then. */
		private final Areas areas = new Areas();
		/** From where the player began the last time, and where they got to. */
		private Set<Pos> from;
		private Set<Pos> places;
	}

	/** A player who gets only to these places, and begins with that layer there. */
	private record Parted(Set<Pos> after, int first) {
	}

	private final Map<Pos, Cell> all;
	private Set<Pos> heldUp = Set.of();
	/** The same without what is held up. */
	private Map<Pos, Cell> finished;
	private final Predicate<Pos> isThere;
	private final Map<Integer, Turn> turns = new HashMap<>();
	/** The same as far as it was asked for since the world was looked at last. */
	private final Map<Integer, Set<Pos>> places = new HashMap<>();
	private final Map<Parted, Map<Integer, Set<Pos>>> parted = new HashMap<>();
	private final Map<Integer, Grid> worlds = new HashMap<>();
	private Look look;
	/** The lowest layer in which something is still to come. */
	private int lowest;

	/**
	 * @param finished what the whole building means for walking, but for its doors
	 * @param isThere  whether there is a block in that place
	 */
	Turns(Map<Pos, Cell> finished, Predicate<Pos> isThere) {
		all = finished;
		this.finished = finished;
		this.isThere = isThere;
	}

	/**
	 * Goes by how the world looks now.
	 *
	 * @param heldUp where no block comes for now, such as where a mob is in the way: nobody gets up over what may never be there
	 */
	Turns look(Look look, Set<Pos> heldUp) {
		this.look = look;
		if (!heldUp.equals(this.heldUp)) {
			this.heldUp = heldUp;
			finished = new HashMap<>(all);
			finished.keySet().removeAll(heldUp);
			turns.clear();
		}
		lowest = finished.keySet().stream().filter(isThere.negate()).mapToInt(Pos::y).min().orElse(Integer.MAX_VALUE);
		places.clear();
		parted.clear();
		worlds.clear();
		return this;
	}

	/** The world when it is the turn of that layer. */
	Grid world(int layer) {
		return worlds.computeIfAbsent(layer, _ -> look.finished(below(layer)));
	}

	/** Where the player gets to in it, also over a pillar. */
	Set<Pos> places(int layer) {
		Set<Pos> known = places.get(layer);
		if (known != null) return known;
		Set<Pos> from = layer <= lowest ? look.region().ticks().keySet() : places(layer - 1);
		known = goingOn(layer, from);
		places.put(layer, known);
		return known;
	}

	private Set<Pos> goingOn(int layer, Set<Pos> from) {
		Set<Pos> above = finished.keySet().stream().filter(place -> place.y() >= layer && isThere.test(place)).collect(Collectors.toSet());
		Turn turn = turns.computeIfAbsent(layer, _ -> new Turn());
		if (!turn.above.equals(above)) {
			Set<Pos> before = turn.above;
			turn.areas.changed(Stream.concat(above.stream().filter(place -> !before.contains(place)), before.stream().filter(place -> !above.contains(place))).toList());
			turn.above = above;
			turn.from = null;
		}
		// To compare two large sets takes as long as to look, so this is only for the very same one, as the layer below answers it again and again.
		if (turn.from != from) {
			turn.places = look.goingOn(below(layer), from, turn.areas);
			turn.from = from;
		}
		return turn.places;
	}

	/**
	 * The same for a player who gets only to {@code after} from now on.
	 *
	 * @param first the first layer that they place from there
	 */
	Set<Pos> places(int layer, int first, Region after) {
		if (layer < first) return after.ticks().keySet();
		Map<Integer, Set<Pos>> each = parted.computeIfAbsent(new Parted(after.ticks().keySet(), Math.max(first, lowest)), _ -> new HashMap<>());
		Set<Pos> known = each.get(layer);
		if (known == null) {
			known = goingOn(layer, layer <= Math.max(first, lowest) ? after.ticks().keySet() : places(layer - 1, first, after));
			each.put(layer, known);
		}
		return known;
	}

	private Map<Pos, Cell> below(int layer) {
		return finished.entrySet().stream().filter(block -> block.getKey().y() < layer).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
	}
}
