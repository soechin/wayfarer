package wayfarer.client.building;

import net.minecraft.core.Direction;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;

import java.util.Collection;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** The places that still need a block, and whether the player still gets at them when another one is placed. Client thread only. */
final class Others {
	/** What a block keeps the player from once it is there. */
	enum Cut {
		/** From nothing that is still to be placed. */
		NOTHING,
		/** From nothing now, but it may be in the way of what comes below it or beside that, which cannot be placed yet. */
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
	private final Predicate<Pos> lacking;
	private final boolean lacksSome;
	private final Map<Pos, Cut> hidden = new HashMap<>();
	private final Map<Pos, Map<Region, Cut>> parted = new HashMap<>();

	/**
	 * @param near    how far away a block can be that is in the way
	 * @param places  where a block is still to be placed, if that is possible at all
	 * @param now     those of them that can be placed now
	 * @param lacking whether the player carries none for that place
	 */
	Others(Site site, Look look, Views views, double near, Collection<Pos> places, Set<Pos> now, Predicate<Pos> lacking) {
		this.site = site;
		this.look = look;
		this.views = views;
		this.near = near;
		this.places = new LinkedHashSet<>(places);
		this.now = now;
		this.lacking = lacking;
		lacksSome = places.stream().anyMatch(lacking);
	}

	/** What the player can see now, but not when that block is there, such as the edge of a roof behind the rest of it. */
	Cut hiddenBy(Pos block) {
		return hidden.computeIfAbsent(block, _ -> {
			Cut cut = worst(block, look.region());
			return cut == Cut.NOTHING && isOverOthers(block) ? Cut.EARLY : cut;
		});
	}

	/** Whether something right below it, or beside that, is still to come and does not hang from this block alone. */
	private boolean isOverOthers(Pos block) {
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				Pos below = block.offset(x, -1, z);
				if (!now.contains(below) || site.isDoor(below)) continue;
				if (Stream.of(Direction.values()).map(way -> below.offset(way.getStepX(), way.getStepY(), way.getStepZ()))
					.anyMatch(beside -> !beside.equals(block) && (site.isSolid(beside) || places.contains(beside)))) return true;
			}
		}
		return false;
	}

	/** The same when the block has closed a way, too, and they get only to {@code after}. */
	Cut partedBy(Pos block, Region after) {
		return parted.computeIfAbsent(block, _ -> new IdentityHashMap<>()).computeIfAbsent(after, _ -> worst(block, after));
	}

	private Cut worst(Pos block, Region after) {
		Collection<Pos> here = look.region().ticks().keySet();
		Collection<Pos> then = after.ticks().keySet();
		Cut worst = Cut.NOTHING;
		for (Pos place : places) {
			if (place.equals(block) || after == look.region() && place.distance(block) > near) continue;
			Cut cut = lacking.test(place) ? Cut.LACKING : Cut.SOME;
			if (cut == worst) continue;
			Views.View view = views.of(here, place);
			if (view == null || then.contains(view.feet()) && !views.isCut(view, block) || views.isLeft(then, place, block)) continue;
			worst = cut;
			if (cut == Cut.LACKING || !lacksSome) return worst;
		}
		return worst;
	}
}
