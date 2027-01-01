package wayfarer.core.building;

import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Where the player gets to from outside in a world in which some of the work is done, or all of it, and from which they get away again. It is kept from look to
 * look, and only what has changed is looked at again.
 */
public final class WaysIn {
	private Reach reach;
	/** On how many helper blocks the player got up in it. */
	private int wayUp;
	private Set<Pos> from = Set.of();
	/** Where something has come or gone in that world since. */
	private final Set<Pos> changed = new HashSet<>();

	/** Takes note that something has come to that place in this world, or gone from there. */
	public void changed(Pos place) {
		changed.add(place);
	}

	/**
	 * Goes by how things are now; answers the same places each time, which change with it, unless a pillar can have more blocks by now, or fewer.
	 *
	 * @param world how it is then
	 * @param air   the height from which on there is nothing of what is done
	 * @param done  where that is
	 * @param from  where they begin
	 */
	public Places look(Scene scene, Grid world, int air, Collection<Pos> done, Set<Pos> from) {
		if (reach == null || scene.wayUp() != wayUp) {
			wayUp = scene.wayUp();
			reach = scene.reach(world, air, done, from::contains, from);
		} else if (!changed.isEmpty() || !from.equals(this.from)) {
			Set<Pos> others = new HashSet<>(from.equals(this.from) ? Set.of() : this.from);
			if (!from.equals(this.from)) others.addAll(from);
			reach.change(scene.atWork(world), changed, from::contains, others);
		}
		this.from = from;
		changed.clear();
		return reach;
	}

	/** The places in rooms into which they do not get, see {@link Reach#closed}. */
	public Places closed(Collection<Pos> blocks) {
		return reach.closed(blocks);
	}

	/** The same when some blocks are there as well, in that world. */
	public Places with(Scene scene, Grid world, Collection<Pos> blocks) {
		return reach.with(scene.atWork(world), blocks);
	}
}
