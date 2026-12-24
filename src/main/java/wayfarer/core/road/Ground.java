package wayfarer.core.road;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

/** The world as somebody sees it who makes a road: what can be walked on, what can be dug, and with what they do it. */
public interface Ground extends Grid {
	/** What the block at {@code p} is; one that is not loaded has no fluid and does not fall. */
	Material material(Pos p);

	/** How many blocks the player carries that a road can place, see {@link FloorBlocks}. */
	int blocks();

	/** Whether there is a plant, which a road leads through, but which hides what is behind it. */
	default boolean isPlant(Pos p) {
		return cell(p).kind() == Cell.Kind.OPEN && material(p).natural();
	}
}
