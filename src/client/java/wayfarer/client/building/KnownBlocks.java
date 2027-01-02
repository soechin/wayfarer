package wayfarer.client.building;

import net.minecraft.client.multiplayer.ClientLevel;
import wayfarer.client.world.ChangedBlocks;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.building.Footing;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Remembered;
import wayfarer.core.observe.Box;

import java.util.HashSet;
import java.util.Set;

/**
 * The world around a building for whoever looks at it again after each block: what is known of it stays known, but for what has changed. So a look takes no longer
 * when more of the building is there. Client thread only.
 */
final class KnownBlocks {
	/**
	 * Derived: of the {@link Look#AROUND} places around the player, as far as the farthest ones are on flat ground when none of them is on a diagonal
	 * (2 * 31 * 32 + 1 = 1,985), and one more. Cost: what is farther away, such as along a narrow way, is looked at anew each time.
	 */
	private static final int BESIDE = 32;

	private final Pos low;
	private final Pos high;
	private final ChangedBlocks changes;
	private final Footing footing;
	private LevelGrid before;
	private Remembered known;

	/**
	 * @param building what the building takes up
	 * @param around   the same with the places from which the player does something there
	 */
	KnownBlocks(ClientLevel level, Box building, Box around) {
		footing = new Footing(building);
		low = new Pos(around.x1() - BESIDE, 0, around.z1() - BESIDE);
		high = new Pos(around.x2() + BESIDE, 0, around.z2() + BESIDE);
		changes = new ChangedBlocks(level, new Box(low.x(), level.getMinY(), low.z(), high.x(), level.getMaxY(), high.z()));
	}

	/**
	 * That world as it is now.
	 *
	 * @param blocks those that are there now, at which nobody has looked yet
	 * @param world  the same for the player as they are now
	 */
	Grid look(LevelGrid blocks, Grid world) {
		Set<Pos> changed = changes.sinceLastTime();
		if (changed == null || before == null || !blocks.differsOnlyInBlocks(before)) {
			known = world.remembered();
			footing.changed(null);
		} else {
			Set<Pos> again = new HashSet<>(changed);
			again.addAll(before.unsteady());
			known = known.then(world, again, low, high);
			footing.changed(again);
		}
		before = blocks;
		return known;
	}

	/** Where one can stand at the building in the world that {@link #look} has found last. */
	Set<Pos> footing() {
		return footing.look(known);
	}
}
