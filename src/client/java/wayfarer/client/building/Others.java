package wayfarer.client.building;

import wayfarer.core.building.Hold;
import wayfarer.core.building.Part;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;

import java.util.Collection;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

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
	/** Derived: what hides a place, or takes the room of a player who sees it, is no farther from it than the hand gets and the player is high. */
	private final double near;
	private final Set<Pos> places;
	private final Set<Pos> now;
	private final Set<Pos> lacking;
	private final Map<Pos, Cut> hidden = new HashMap<>();
	/** Whether each block can come before those that wait for it, as far as that was asked. */
	private final Map<Pos, Boolean> first = new HashMap<>();
	private final Map<Pos, Map<Region, Cut>> parted = new HashMap<>();

	/**
	 * @param near    how far away a block can be that is in the way
	 * @param places  where a block is still to be placed, if that is possible at all
	 * @param now     those of them that can be placed now
	 * @param lacking those for which the player carries none
	 */
	Others(Site site, Look look, Views views, double near, Collection<Pos> places, Set<Pos> now, Set<Pos> lacking) {
		this.site = site;
		this.look = look;
		this.views = views;
		this.near = near;
		this.places = new LinkedHashSet<>(places);
		this.now = now;
		this.lacking = lacking;
	}

	/** What the player can see now, but not when that block is there, such as the edge of a roof behind the rest of it. */
	Cut hiddenBy(Pos block) {
		return hidden.computeIfAbsent(block, _ -> {
			Cut cut = worst(block, look.region());
			return cut == Cut.NOTHING && Part.waits(block, site.box().y1(), this::stands, this::isMissing, views::comes) ? Cut.EARLY : cut;
		});
	}

	private boolean stands(Pos place) {
		return site.isSolid(place) || places.contains(place) && !site.isDoor(place);
	}

	/** Whether a block is still to come to {@code below}, and can come before those that wait for it. */
	private boolean isMissing(Pos below) {
		return now.contains(below) && !site.isDoor(below) && first.computeIfAbsent(below, _ -> Hold.comesFirst(below, site.against(below), site::isSolid, this::stands,
			above -> Part.waits(above, site.box().y1(), this::stands, below::equals, _ -> true)));
	}

	/**
	 * The same when the block has closed a way, too, and they get only to {@code after}.
	 *
	 * @param closedIn whether no way leads out from there, so that they cannot get any more blocks
	 */
	Cut partedBy(Pos block, Region after, boolean closedIn) {
		return closedIn && !lacking.isEmpty() ? Cut.LACKING : parted.computeIfAbsent(block, _ -> new IdentityHashMap<>()).computeIfAbsent(after, _ -> worst(block, after));
	}

	private Cut worst(Pos block, Region after) {
		Collection<Pos> then = after.ticks().keySet();
		Cut worst = Cut.NOTHING;
		for (Pos place : places) {
			if (place.equals(block) || after == look.region() && place.distance(block) > near) continue;
			Cut cut = lacking.contains(place) ? Cut.LACKING : Cut.SOME;
			if (cut == worst) continue;
			Views.View view = views.of(place);
			boolean isHidden = view != null && (!then.contains(view.feet()) || views.isCut(view, block)) && !views.isLeft(then, place, block);
			// What can still be placed when the building is finished is not lost, but it takes a way around the building or a pillar of its own.
			if (isHidden && (after != look.region() || !views.comesLater(place))) {
				worst = cut;
				if (cut == Cut.LACKING || lacking.isEmpty()) return worst;
			} else if (worst == Cut.NOTHING && after == look.region()
					&& (isHidden || now.contains(place) && views.isHarder(look.level().keySet(), place, block) || views.isLostLater(place, block))) {
				worst = Cut.EARLY;
			}
		}
		return worst;
	}
}
