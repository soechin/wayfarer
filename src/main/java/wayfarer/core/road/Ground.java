package wayfarer.core.road;

import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

/** The world as somebody sees it who makes a road: what can be walked on, and what can be dug. */
public interface Ground extends Grid {
	/** What the block at {@code p} is; one that is not loaded has no fluid and does not fall. */
	Material material(Pos p);
}
