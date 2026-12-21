package wayfarer.core.nav;

/** The world as the path finder sees it. The game reads real blocks; tests draw their own. */
@FunctionalInterface
public interface Grid {
	Cell cell(int x, int y, int z);

	default Cell cell(Pos p) {
		return cell(p.x(), p.y(), p.z());
	}

	/** Whether the player can stand with feet at {@code p}: a full block below and room for the body. */
	default boolean standable(Pos p) {
		return cell(p.down(1)) == Cell.SOLID && cell(p) == Cell.OPEN && cell(p.up(1)) == Cell.OPEN;
	}
}
