package wayfarer.client.building;

import wayfarer.core.building.Nearby;
import wayfarer.core.building.Places;
import wayfarer.core.building.WaysIn;
import wayfarer.core.building.WaysOut;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The rooms of the building into which nobody gets any more when it is finished. The last gap of one is closed from outside, so what the player can place only
 * from inside comes before that: whoever left the last gap to such a block would shut themselves in with it. One for each building. Client thread only.
 */
final class Rooms {
	/** What is there of the building by the turn of a layer that is not there now: what it means for walking, and the layer from whose turn on it is there. */
	private record Late(int turn, Cell cell) {
	}

	/** What was found for the turn of a layer. It is kept from look to look. */
	private static final class Then {
		private final WaysIn ways = new WaysIn();
		private final Views.Found leaving = new Views.Found();
	}

	private final Site site;
	private final Views.Found within = new Views.Found();
	private final Map<Integer, Then> thens = new HashMap<>();
	/** All that is still to come and can be placed only from inside, as things were at the last look, for each place that it takes. */
	private Map<Pos, Late> late = Map.of();
	/** The places in these rooms where a player can stand. */
	private Places closed = new Nearby(Set.of());

	Rooms(Site site) {
		this.site = site;
	}

	/** @param closed the places in these rooms where a player can stand, as things are now */
	void look(Places closed) {
		this.closed = closed;
	}

	/** Takes note that something has come to these places, or gone from there, or that nobody knows where, when it is null. */
	void changed(Collection<Pos> places) {
		if (places == null) thens.clear();
		else thens.values().forEach(then -> places.forEach(then.ways::changed));
	}

	/** Forgets what is not in sight, because something has gone that was in the way. */
	void forget() {
		within.forget();
		thens.values().forEach(then -> then.leaving.forget());
	}

	/** Forgets that of the places beside a block that has come. */
	void comesBeside(Pos block) {
		within.comesBeside(block);
		thens.values().forEach(then -> then.leaving.comesBeside(block));
	}

	/** @param places where a block is still to come */
	Inside inside(Look look, Views views, Collection<Pos> places) {
		return new Inside(look, views, places);
	}

	/** Goes by what comes late as things are now. */
	private void comeLate(Map<Pos, Late> now) {
		Map<Pos, Late> before = late;
		Stream.concat(before.keySet().stream(), now.keySet().stream()).distinct().filter(place -> !Objects.equals(before.get(place), now.get(place)))
			.forEach(place -> thens.forEach((layer, then) -> {
				if (Stream.of(before, now).map(some -> some.get(place)).anyMatch(one -> one != null && one.turn() <= layer)) then.ways.changed(place);
			}));
		late = now;
	}

	/** What is still to come and can be placed only from inside, as things are now. */
	final class Inside {
		private final Look look;
		private final Views views;
		/** For each layer to which they come, the lowest first. */
		private final NavigableMap<Integer, List<Pos>> layers;
		/** Those of a layer that have no turn whatever comes far below them, as far as somebody has asked. */
		private final Map<Integer, List<Pos>> without = new HashMap<>();
		/** For the turn of each layer, as far as somebody has asked. */
		private final Map<Integer, Turn> turns = new HashMap<>();
		/** What comes to each layer, and the world when that is there, as far as somebody has asked. */
		private final Map<Integer, Map<Pos, Cell>> come = new HashMap<>();
		private final Map<Integer, Grid> worlds = new HashMap<>();

		private Inside(Look look, Views views, Collection<Pos> places) {
			this.look = look;
			this.views = views;
			Views in = views.within(closed, within);
			layers = places.stream().distinct().filter(place -> site.isWanted(place) && in.comesLater(place) && !views.comesLater(place))
				.collect(Collectors.groupingBy(site::turn, TreeMap::new, Collectors.toList()));
			// The others would keep how the world looked then.
			thens.keySet().retainAll(layers.keySet());
			Map<Pos, Late> now = new HashMap<>();
			layers.forEach((layer, all) -> all.forEach(place -> site.cells(place).forEach((at, cell) -> now.put(at, new Late(layer, cell)))));
			comeLate(now);
			now.forEach((at, one) -> come.computeIfAbsent(one.turn(), _ -> new HashMap<>()).put(at, one.cell()));
		}

		/** Those of them that the player can place no more, and still get out, when the block at {@code block} is there. What still has its turn is none. */
		List<Pos> lostBy(Pos block) {
			return layers.keySet().stream().flatMap(layer -> {
				List<Pos> late = late(layer, block);
				return late.isEmpty() ? Stream.of() : turns.computeIfAbsent(layer, Turn::new).lostBy(block, late);
			}).toList();
		}

		/** Those of a layer that have had their turn when that block comes. */
		private List<Pos> late(int layer, Pos block) {
			if (views.isFarBelow(block, layer)) return without.computeIfAbsent(layer, _ -> layers.get(layer).stream().filter(place -> !views.hasItsTurn(place)).toList());
			return layers.get(layer).stream().filter(place -> !place.equals(block) && !views.hasItsTurn(place, block)).toList();
		}

		/** The world by then: that of the layer before it, with what comes to this one. So what is known of that one is known of this one, too. */
		private Grid world(int layer) {
			Grid known = worlds.get(layer);
			if (known == null) {
				Integer before = layers.lowerKey(layer);
				known = (before == null ? look.cleared() : world(before)).with(come.getOrDefault(layer, Map.of())).remembered();
				worlds.put(layer, known);
			}
			return known;
		}

		/** The turn of a layer, when all of them are there that come no later than that. The room can still be open where something of a higher one is missing. */
		private final class Turn {
			private final int layer;
			private final Then then;
			private final Grid world;
			/** From where the player still gets out by then, and what they can place from there. */
			private final Places reached;
			private final Views before;

			private Turn(int layer) {
				this.layer = layer;
				then = thens.computeIfAbsent(layer, _ -> new Then());
				world = world(layer);
				// The second half of a block can be one higher than its place.
				reached = then.ways.look(look.scene(), world, layer + 2, late.keySet(), look.farthestOutside());
				before = views.in(world, reached, then.leaving);
			}

			private Stream<Pos> lostBy(Pos block, List<Pos> late) {
				Map<Pos, Cell> cells = site.cells(block);
				Late there = Rooms.this.late.get(block);
				boolean closes = (there == null || there.turn() > layer) && WaysOut.parts(world, cells, reached::has);
				List<Pos> atStake = late.stream().filter(place -> (closes || !before.isAside(block, place, Set.of())) && (before.of(place) != null || before.soon(place) != null)).toList();
				if (atStake.isEmpty()) return Stream.of();
				Places after = closes ? then.ways.with(look.scene(), world.with(cells), cells.keySet()) : reached;
				return atStake.stream().filter(place -> !before.isLeft(after, place, block));
			}
		}
	}
}
