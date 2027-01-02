package wayfarer.core.building;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * The places at a building, and right beside it, where a player can stay on their feet, such as on top of its walls. They are kept while blocks come and go, and only
 * around these it is looked again. So that takes no longer at a large building than at a small one.
 */
public final class Footing {
	private final Box box;
	/** By where they are, so that they come in the same order whatever has come first. */
	private final Set<Pos> places = new TreeSet<>(Comparator.comparingInt(Pos::x).thenComparingInt(Pos::z).thenComparingInt(Pos::y));
	/** Where blocks have come or gone since the last look. */
	private final Set<Pos> changed = new HashSet<>();
	private boolean isKnown;

	/** @param box what the building takes up */
	public Footing(Box box) {
		this.box = box;
	}

	/** Takes note that something has come to these places, or gone from there, or that nobody knows where, when it is null. */
	public void changed(Collection<Pos> blocks) {
		if (blocks == null) isKnown = false;
		else changed.addAll(blocks);
	}

	/** These places in the world as it is now. They change with the next look. */
	public Set<Pos> look(Grid world) {
		if (isKnown) {
			for (Pos block : changed) {
				// Derived: whether one can stand in a place follows from the block below it, its own, and the two above that, into which the body reaches from a slab.
				for (int y = -2; y <= 1; y++) look(world, block.up(y));
			}
		} else {
			places.clear();
			lookEverywhere(world);
		}
		changed.clear();
		isKnown = true;
		return Collections.unmodifiableSet(places);
	}

	private void lookEverywhere(Grid world) {
		for (int x = box.x1() - 1; x <= box.x2() + 1; x++) {
			for (int z = box.z1() - 1; z <= box.z2() + 1; z++) {
				boolean below = world.cell(x, box.y1() - 1, z).kind() != Cell.Kind.OPEN;
				for (int y = box.y1(); y <= box.y2() + 1; y++) {
					boolean here = world.cell(x, y, z).kind() != Cell.Kind.OPEN;
					// In the air nobody stands.
					if (below || here) look(world, new Pos(x, y, z));
					below = here;
				}
			}
		}
	}

	private void look(Grid world, Pos place) {
		if (isAt(place) && world.standable(place) && !world.isDoorway(place)) places.add(place);
		else places.remove(place);
	}

	private boolean isAt(Pos place) {
		return place.x() >= box.x1() - 1 && place.x() <= box.x2() + 1 && place.y() >= box.y1() && place.y() <= box.y2() + 1 && place.z() >= box.z1() - 1 && place.z() <= box.z2() + 1;
	}
}
