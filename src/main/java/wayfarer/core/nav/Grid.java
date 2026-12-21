package wayfarer.core.nav;

/** The world as the path finder sees it. The game reads real blocks; tests draw their own. */
@FunctionalInterface
public interface Grid {
	Cell cell(int x, int y, int z);

	default Cell cell(Pos p) {
		return cell(p.x(), p.y(), p.z());
	}

	/** Whether the player can stand with feet at {@code p}: a full block below and {@link Body#ROOM} open blocks. */
	default boolean standable(Pos p) {
		return cell(p.down(1)) == Cell.SOLID && open(p, Body.ROOM);
	}

	/** Whether {@code count} blocks from {@code p} upward are open. */
	default boolean open(Pos p, int count) {
		for (int i = 0; i < count; i++) {
			if (cell(p.up(i)) != Cell.OPEN) return false;
		}
		return true;
	}
}
