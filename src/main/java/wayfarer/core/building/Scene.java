package wayfarer.core.building;

import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * A building as it is at one moment, for whoever asks where the player gets to when more of it is there.
 *
 * @param box     what it takes up
 * @param wayUp   how many blocks a pillar has at most over which the player gets up on it
 * @param surface the height from which on there is only air now, for an x and a z
 * @param cleared the world without helper blocks
 * @param near    gives the same world without what is far from the building, so that there is no need to end a search anywhere else
 * @param floors  where there can be something to stand on now at the building, and right beside it
 */
public record Scene(Box box, int wayUp, IntBinaryOperator surface, Grid cleared, UnaryOperator<Grid> near, Supplier<Set<Pos>> floors) {
	/** That world for one who thinks of the way back. */
	public Grid atWork(Grid world) {
		return near.apply(world).andBack();
	}

	/** @param air the height from which on there is nothing of what is done by then */
	private Reach.Work work(int air) {
		// What is kept from look to look does not keep the scene.
		IntBinaryOperator now = surface;
		return new Reach.Work(box, wayUp, (x, z) -> Math.max(now.applyAsInt(x, z), air));
	}

	/**
	 * Where the player gets to in a world in which some of the work is done, and from where they get away again: nobody stays under a roof that closes, for
	 * something that they could have placed before. Whoever is closed in already gets to what is there.
	 *
	 * @param air    the height from which on there is nothing of what is done
	 * @param done   where that is
	 * @param begins whether they begin in a place. Whoever builds up what they stand on goes up with it
	 * @param from   all of these places
	 */
	Reach reach(Grid world, int air, Collection<Pos> done, Predicate<Pos> begins, Collection<Pos> from) {
		Set<Pos> all = new LinkedHashSet<>(floors.get());
		done.forEach(block -> all.addAll(List.of(block, block.up(1))));
		return new Reach(work(air), atWork(world), all, begins, from);
	}
}
