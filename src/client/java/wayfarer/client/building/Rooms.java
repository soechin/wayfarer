package wayfarer.client.building;

import wayfarer.core.building.WaysOut;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The rooms of the building into which nobody gets any more when it is finished. The last gap of one is closed from outside, so what the player can place only
 * from inside comes before that: whoever left the last gap to such a block would shut themselves in with it. One for each building. Client thread only.
 */
final class Rooms {
	private final Site site;
	/** What the building means for walking when it is finished. */
	private final Map<Pos, Cell> finished;
	private final Views.Found within = new Views.Found();
	/** For the turn of each layer. */
	private final Map<Integer, Views.Found> leaving = new HashMap<>();
	/** The places in these rooms where a player can stand. */
	private Set<Pos> closed = Set.of();

	Rooms(Site site, Map<Pos, Cell> finished) {
		this.site = site;
		this.finished = finished;
	}

	/**
	 * Goes by how the world looks now.
	 *
	 * @param lasting where the player gets to when the building is finished
	 */
	void look(Look look, Set<Pos> lasting) {
		closed = look.closedRooms(finished, lasting);
	}

	/** Forgets what is not in sight, because something has gone that was in the way. */
	void forget() {
		within.forget();
		leaving.values().forEach(Views.Found::forget);
	}

	/** Forgets that of the places beside a helper block that has come. */
	void helped(Pos helper) {
		within.helped(helper);
		leaving.values().forEach(found -> found.helped(helper));
	}

	/** @param places where a block is still to come */
	Inside inside(Look look, Views views, Collection<Pos> places) {
		return new Inside(look, views, places);
	}

	/** What is still to come and can be placed only from inside, as things are now. */
	final class Inside {
		private final Look look;
		private final Views views;
		private final Set<Pos> places;
		/** For the turn of each layer, as far as somebody has asked. */
		private final Map<Integer, Turn> turns = new HashMap<>();

		private Inside(Look look, Views views, Collection<Pos> places) {
			this.look = look;
			this.views = views;
			Views in = views.within(closed, within);
			this.places = places.stream().filter(place -> site.isWanted(place) && in.comesLater(place) && !views.comesLater(place)).collect(Collectors.toSet());
		}

		/** Those of them that the player can place no more, and still get out, when the block at {@code block} is there. What still has its turn is none. */
		List<Pos> lostBy(Pos block) {
			Map<Integer, List<Pos>> late = places.stream().filter(place -> !place.equals(block) && !views.hasItsTurn(place, block)).collect(Collectors.groupingBy(site::turn));
			return late.entrySet().stream().flatMap(layer -> turns.computeIfAbsent(layer.getKey(), Turn::new).lostBy(block, layer.getValue())).toList();
		}

		/** The turn of a layer, when all of them are there that come no later than that. The room can still be open where something of a higher one is missing. */
		private final class Turn {
			private final Set<Pos> there;
			private final Grid world;
			/** From where the player still gets out by then, and what they can place from there. */
			private final Set<Pos> reached;
			private final Views before;

			private Turn(int layer) {
				there = places.stream().filter(place -> site.turn(place) <= layer).collect(Collectors.toSet());
				Map<Pos, Cell> come = new HashMap<>();
				there.forEach(place -> come.putAll(site.cells(place)));
				world = look.finished(come);
				reached = look.fromOutside(world, come.keySet());
				before = views.in(world, reached, leaving.computeIfAbsent(layer, _ -> new Views.Found()));
			}

			private Stream<Pos> lostBy(Pos block, List<Pos> late) {
				Map<Pos, Cell> come = site.cells(block);
				boolean closes = !there.contains(block) && WaysOut.parts(world, come, reached::contains);
				List<Pos> atStake = late.stream().filter(place -> (closes || !before.isAside(block, place, Set.of())) && (before.of(place) != null || before.soon(place) != null)).toList();
				if (atStake.isEmpty()) return Stream.of();
				Set<Pos> after = closes ? look.fromOutside(world.with(come), come.keySet()) : reached;
				return atStake.stream().filter(place -> !before.isLeft(after, place, block));
			}
		}
	}
}
