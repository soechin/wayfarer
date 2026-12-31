package wayfarer.client.building;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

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
	/** What was found for a layer, until something changes in the world by then. */
	private static final class Turn {
		/** Those of the world by then. */
		private final Areas areas = new Areas();
		/** From where the player began the last time, and where they got to. */
		private Set<Pos> from;
		private Set<Pos> places;

		private void changed(Pos block) {
			areas.changed(List.of(block));
			from = null;
		}
	}

	private final Map<Pos, Cell> all;
	private Set<Pos> heldUp = Set.of();
	/** The same without what is held up. */
	private Map<Pos, Cell> finished;
	private final Predicate<Pos> isThere;
	/** Where there was a block at the last look. */
	private final Set<Pos> there = new HashSet<>();
	/** On how many helper blocks the player got up then. */
	private int wayUp;
	private final Map<Integer, Turn> turns = new HashMap<>();
	/** The same as far as it was asked for since the world was looked at last. */
	private final Map<Integer, Set<Pos>> places = new HashMap<>();
	/**
	 * The same for a player who gets only to some places from now on, for each layer with which they begin there. It is told by the region, because to tell it by
	 * its places takes long, and there are many blocks after which it is the same.
	 */
	private final Map<Region, Map<Integer, Map<Integer, Set<Pos>>>> parted = new IdentityHashMap<>();
	private final Map<Set<Pos>, Map<Integer, Map<Integer, Set<Pos>>>> partedBy = new HashMap<>();
	private final Map<Integer, Grid> worlds = new HashMap<>();
	/** For each layer, what is still to come to it before the world is as it is when the building is finished, without what is held up. */
	private final NavigableMap<Integer, Map<Pos, Cell>> missing = new TreeMap<>();
	/** The same for all that is below a layer. */
	private final Map<Integer, Map<Pos, Cell>> below = new HashMap<>();
	private Look look;
	/** Where the player gets to now. As long as that stays the same, it is the same set, which tells that nothing is to be looked for again. */
	private Set<Pos> from = Set.of();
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
	 * @param wayUp  over how many helper blocks they get up at the most
	 */
	Turns look(Look look, Set<Pos> heldUp, int wayUp) {
		this.look = look;
		if (!heldUp.equals(this.heldUp)) {
			this.heldUp = heldUp;
			finished = new HashMap<>(all);
			finished.keySet().removeAll(heldUp);
			there.clear();
			turns.clear();
		}
		if (wayUp != this.wayUp) turns.clear();
		this.wayUp = wayUp;
		lowest = Integer.MAX_VALUE;
		missing.clear();
		below.clear();
		Grid cleared = look.cleared();
		finished.forEach((place, cell) -> {
			boolean is = isThere.test(place);
			if (!is) lowest = Math.min(lowest, place.y());
			if (is ? there.add(place) : there.remove(place)) changed(place);
			if (!cleared.cell(place).equals(cell)) missing.computeIfAbsent(place.y(), _ -> new HashMap<>()).put(place, cell);
		});
		places.clear();
		parted.clear();
		partedBy.clear();
		Set<Pos> now = look.region().ticks().keySet();
		if (!now.equals(from)) from = now;
		worlds.clear();
		return this;
	}

	/** Takes note that something has come to that place, or gone from there, such as a helper block, which is no part of the building. */
	void changed(Pos block) {
		boolean isOfBuilding = finished.containsKey(block);
		turns.forEach((layer, turn) -> {
			// When it is the turn of a layer, what belongs below it is there anyway.
			if (!isOfBuilding || block.y() >= layer) turn.changed(block);
		});
	}

	/** The world when it is the turn of that layer. */
	Grid world(int layer) {
		return worlds.computeIfAbsent(layer, _ -> look.finished(below(layer)));
	}

	/** Where the player gets to in it, also over a pillar. */
	Set<Pos> places(int layer) {
		Set<Pos> known = places.get(layer);
		if (known != null) return known;
		Set<Pos> from = layer <= lowest ? this.from : places(layer - 1);
		Turn turn = turn(layer);
		// To compare two large sets takes as long as to look, so this is only for the very same one, as the layer below answers it again and again.
		if (turn.from != from) {
			Set<Pos> now = look.goingOn(world(layer), below(layer).keySet(), from, turn.areas);
			if (!now.equals(turn.places)) turn.places = now;
			turn.from = from;
		}
		places.put(layer, turn.places);
		return turn.places;
	}

	private Turn turn(int layer) {
		return turns.computeIfAbsent(layer, _ -> new Turn());
	}

	/**
	 * The same for a player who gets only to {@code after} from now on.
	 *
	 * @param first the first layer that they place from there
	 */
	Set<Pos> places(int layer, int first, Region after) {
		if (layer < first) return after.ticks().keySet();
		Map<Integer, Set<Pos>> each = parted.computeIfAbsent(after, _ -> partedBy.computeIfAbsent(after.ticks().keySet(), _ -> new HashMap<>()))
			.computeIfAbsent(Math.max(first, lowest), _ -> new HashMap<>());
		Set<Pos> known = each.get(layer);
		if (known == null) {
			known = look.goingOn(world(layer), below(layer).keySet(), layer <= Math.max(first, lowest) ? after.ticks().keySet() : places(layer - 1, first, after), turn(layer).areas);
			each.put(layer, known);
		}
		return known;
	}

	private Map<Pos, Cell> below(int layer) {
		return below.computeIfAbsent(layer, _ -> {
			Map<Pos, Cell> all = new HashMap<>();
			missing.headMap(layer).values().forEach(all::putAll);
			return all;
		});
	}
}
