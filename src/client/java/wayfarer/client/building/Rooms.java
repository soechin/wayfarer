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

/**
 * The rooms of the building into which nobody gets any more when it is finished. The last gap of one is closed from outside, so what the player can place only
 * from inside comes before that: whoever left the last gap to such a block would shut themselves in with it. One for each building. Client thread only.
 */
final class Rooms {
	private final Site site;
	/** What the building means for walking when it is finished. */
	private final Map<Pos, Cell> finished;
	private final Views.Found within = new Views.Found();
	private final Views.Found leaving = new Views.Found();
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
		leaving.forget();
	}

	/** Forgets that of the places beside a helper block that has come. */
	void helped(Pos helper) {
		within.helped(helper);
		leaving.helped(helper);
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
		/** The world when all of these are there, or null as long as nobody has asked. */
		private Grid world;
		/** From where the player still gets out by then, and what they can place from there. */
		private Set<Pos> reached;
		private Views before;

		private Inside(Look look, Views views, Collection<Pos> places) {
			this.look = look;
			this.views = views;
			Views in = views.within(closed, within);
			this.places = places.stream().filter(place -> site.isWanted(place) && in.comesLater(place) && !views.comesLater(place)).collect(Collectors.toSet());
		}

		/** Those of them that the player can place no more, and still get out, when the block at {@code block} is there. What still has its turn is none. */
		List<Pos> lostBy(Pos block) {
			if (places.isEmpty()) return List.of();
			if (world == null) {
				Map<Pos, Cell> come = new HashMap<>();
				places.forEach(place -> come.putAll(site.cells(place)));
				world = look.finished(come);
				reached = look.fromOutside(world, come.keySet());
				before = views.in(world, reached, leaving);
			}
			List<Pos> atStake = places.stream().filter(place -> !place.equals(block) && isAtStake(place, block)).toList();
			if (atStake.isEmpty()) return List.of();
			Map<Pos, Cell> come = site.cells(block);
			boolean closes = !places.contains(block) && WaysOut.parts(world, come, reached::contains);
			Set<Pos> after = closes ? look.fromOutside(world.with(come), come.keySet()) : reached;
			return atStake.stream().filter(place -> (closes || !before.isAside(block, place, Set.of())) && !before.isLeft(after, place, block)).toList();
		}

		/**
		 * Whether that place can come now and gets nothing any more once the block is there, for all that can be told without looking for ways. In a higher layer it can
		 * still have its turn, such as a lamp as soon as the ceiling above it is begun.
		 */
		private boolean isAtStake(Pos place, Pos block) {
			if (before.of(place) == null && before.soon(place) == null) return false;
			return site.turn(place) <= block.y() || !views.isLeftInTurn(place, block) && !views.isLeftWhenHeld(place, block);
		}
	}
}
