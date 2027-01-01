package wayfarer.client.building;

import wayfarer.core.building.Hold;
import wayfarer.core.building.Nearby;
import wayfarer.core.building.Part;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The places that still need a block, or have a helper block that is to be taken away, and whether the player still gets at them when another one is placed.
 * Client thread only.
 */
final class Others {
	/** What a block keeps the player from once it is there. */
	enum Cut {
		/** From nothing that is still to be placed. */
		NOTHING,
		/**
		 * From nothing now, but it may be in the way of what comes below it or beside that, which cannot be placed yet, or the player gets only
		 * over helper blocks at another one after it, such as the corner of a wall between its two sides.
		 */
		EARLY,
		/** From some that they can place before it. */
		SOME,
		/** From some for which they carry no block. */
		LACKING
	}

	private final Site site;
	private final Look look;
	private final Views views;
	private final Rooms.Inside inside;
	/** Derived: what hides a place, or takes the room of a player who sees it, is no farther from it than the hand gets and the player is high. */
	private final double near;
	private final Set<Pos> places;
	/** The same by where they are. */
	private final Nearby around;
	private final Set<Pos> every;
	private final Set<Pos> now;
	private final Set<Pos> lacking;
	private final Map<Pos, Cut> hidden = new HashMap<>();
	/** Whether each block can come before those that wait for it, as far as that was asked. */
	private final Map<Pos, Boolean> first = new HashMap<>();
	private final Map<Pos, Map<Region, Cut>> parted = new HashMap<>();
	/** From where the player can place which block when they get up on the building over a pillar, too, or null as long as nobody has asked. */
	private Views alsoUp;

	/**
	 * @param near    how far away a block can be that is in the way
	 * @param places  where a block is still to be placed, if that is possible at all
	 * @param every   the same with what is not to come before the others are there, such as a door
	 * @param now     those of them that can be placed now
	 * @param lacking those for which the player carries none
	 */
	Others(Site site, Look look, Views views, Rooms rooms, double near, Collection<Pos> places, Collection<Pos> every, Set<Pos> now, Set<Pos> lacking) {
		this.site = site;
		this.look = look;
		this.views = views;
		this.near = near;
		this.places = new LinkedHashSet<>(places);
		around = new Nearby(this.places);
		this.every = new LinkedHashSet<>(every);
		this.now = now;
		this.lacking = lacking;
		inside = rooms.inside(look, views, this.places);
	}

	/** What the player can see now, but not when that block is there, such as the edge of a roof behind the rest of it. */
	Cut hiddenBy(Pos block) {
		return hidden.computeIfAbsent(block, _ -> {
			Cut cut = worst(block, look.region(), false);
			if (cut.compareTo(Cut.SOME) < 0 && look.partsUp(block)) cut = Collections.max(List.of(cut, partedUp(block)));
			if (cut.compareTo(Cut.SOME) < 0) cut = Stream.concat(Stream.of(cut), inside.lostBy(block).stream().map(this::lost)).max(Comparator.naturalOrder()).orElseThrow();
			return cut == Cut.NOTHING && Part.waits(block, site.box().y1(), this::stands, this::isMissing, views::comes) ? Cut.EARLY : cut;
		});
	}

	private Cut lost(Pos place) {
		return lacking.contains(place) ? Cut.LACKING : Cut.SOME;
	}

	private boolean stands(Pos place) {
		return look.stands(place) || places.contains(place) && !site.isDoor(place);
	}

	/** Whether a block is still to come to {@code below}, and can come before those that wait for it. */
	private boolean isMissing(Pos below) {
		return now.contains(below) && !site.isDoor(below) && first.computeIfAbsent(below, _ -> Hold.comesFirst(below, site.against(below), look::stands, this::stands,
			above -> Part.waits(above, site.box().y1(), this::stands, below::equals, _ -> true)));
	}

	/**
	 * The same when the block has closed a way, too, and they get only to {@code after}.
	 *
	 * @param closedIn whether no way leads out from there, so that they cannot get any more blocks
	 */
	Cut partedBy(Pos block, Region after, boolean closedIn) {
		return closedIn && !lacking.isEmpty() ? Cut.LACKING : parted.computeIfAbsent(block, _ -> new IdentityHashMap<>()).computeIfAbsent(after, _ -> worst(block, after, closedIn));
	}

	/**
	 * What the player gets at only once they are up on the building over a pillar, and then no more, because the block has closed the last way there. What
	 * belongs higher up than that one still has its turn.
	 */
	private Cut partedUp(Pos block) {
		if (alsoUp == null) alsoUp = views.from(look.alsoUp(Integer.MAX_VALUE));
		List<Pos> up = places.stream().filter(place -> !place.equals(block) && site.turn(place) <= block.y() && !views.comesLater(place) && alsoUp.of(place) != null).toList();
		if (up.isEmpty()) return Cut.NOTHING;
		Set<Pos> after = look.upAfter(block);
		return up.stream().filter(place -> !alsoUp.isLeft(after, place, block)).map(this::lost).max(Comparator.naturalOrder()).orElse(Cut.NOTHING);
	}

	private Cut worst(Pos block, Region after, boolean closedIn) {
		boolean closes = after != look.region();
		Cut worst = Cut.NOTHING;
		// Whoever is closed in gets at nothing any more that was to come later.
		for (Pos place : closedIn ? every : closes ? places : around(block)) {
			if (place.equals(block) || !closes && (place.distance(block) > near || isAside(block, place))) continue;
			// What cannot be placed yet can hang from others that never come, so nothing is left out because of it.
			Cut cut = lacking.contains(place) && views.of(place) != null ? Cut.LACKING : Cut.SOME;
			if (cut.compareTo(worst) <= 0) continue;
			if (isLost(place, block, after, closedIn)) worst = cut;
			else if (worst == Cut.NOTHING && !closes && isAwkward(place, block)) worst = Cut.EARLY;
			if (worst == Cut.LACKING || worst == Cut.SOME && lacking.isEmpty()) return worst;
		}
		return worst;
	}

	/** Those of the places that can be near enough for a block that closes no way to be in the way there. */
	private List<Pos> around(Pos block) {
		int far = (int) Math.ceil(near);
		return around.between(block.offset(-far, -far, -far), block.offset(far, far, far));
	}

	/** Whether that one is out of the way of a player who places the other one as things are now, so that this one is neither lost nor awkward because of it. */
	private boolean isAside(Pos block, Pos place) {
		return views.isAside(block, place, now.contains(place) ? look.level().keySet() : Set.of());
	}

	/**
	 * Whether a place never gets its block any more when that one comes first: not as things are now, not when it is its turn, and not when the building is
	 * finished. When that one has closed a way, what is no higher has had its turn, and nobody can say yet which other way will lead there; but none does for
	 * who is closed in. The player goes up with the building only from the side of it where they are. What is there already, such as a helper block, has no turn
	 * to wait for: as long as the player gets at it now, nothing comes that would hide it.
	 *
	 * @param after where the player still gets to
	 */
	private boolean isLost(Pos place, Pos block, Region after, boolean closedIn) {
		boolean closes = after != look.region();
		if (closes && !closedIn && views.soon(place) == null ? views.comesLater(place) || !views.comesInTurn(place) : !views.comes(place)) return false;
		boolean hasTurn = !views.isThere(place) || views.of(place) == null;
		if (closes ? hasTurn && site.turn(place) > block.y() && views.isLeftInTurn(place, block, after) : views.isLeftLater(place, block) || hasTurn && views.isLeftInTurn(place, block)) return false;
		return !views.isLeft(views.isThere(place) ? look.firm(after) : after.ticks().keySet(), place, block);
	}

	/**
	 * Whether a place gets its block with more trouble when that one comes first: no more as things are now, or only over helper blocks. What belongs higher up
	 * than that one is no reason to wait, when it still has its turn.
	 */
	private boolean isAwkward(Pos place, Pos block) {
		if (site.turn(place) > block.y() && views.isLeftInTurn(place, block)) return false;
		return views.of(place) != null && !views.isLeft(look.region().ticks().keySet(), place, block)
			|| now.contains(place) && views.isHarder(look.level().keySet(), place, block);
	}
}
