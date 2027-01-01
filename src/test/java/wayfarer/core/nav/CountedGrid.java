package wayfarer.core.nav;

/** A world that counts how many blocks somebody has looked at, which tells how the work grows with it, whatever computer does it. */
public final class CountedGrid implements Grid {
	private final Grid world;
	private int looks;

	public CountedGrid(Grid world) {
		this.world = world;
	}

	@Override
	public Cell cell(int x, int y, int z) {
		looks++;
		return world.cell(x, y, z);
	}

	public int looks() {
		return looks;
	}
}
