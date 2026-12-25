package wayfarer.core.nav;

import java.util.List;

/** A block position. */
public record Pos(int x, int y, int z) {
	public Pos offset(int dx, int dy, int dz) {
		return new Pos(x + dx, y + dy, z + dz);
	}

	/** Whether both are above each other, or the same. */
	public boolean sameColumn(Pos other) {
		return x == other.x && z == other.z;
	}

	/** How far the middles of the two are from each other, seen from above. */
	double distance(Pos other) {
		return Math.hypot(other.x - x, other.z - z);
	}

	/** The steps it takes to get to the column of the other, one block to a side each. */
	public int stepsToColumn(Pos other) {
		return Math.abs(other.x - x) + Math.abs(other.z - z);
	}

	/**
	 * Whether the way over this block to the neighbor {@code after} is straight, seen from above.
	 *
	 * @param before where it comes from: the neighbor on the other side or a block behind that
	 */
	public boolean straightOn(Pos before, Pos after) {
		return after.x - x == Integer.signum(x - before.x) && after.z - z == Integer.signum(z - before.z);
	}

	/** The neighbors to the north, east, south and west. */
	public List<Pos> beside() {
		return List.of(offset(0, 0, -1), offset(1, 0, 0), offset(0, 0, 1), offset(-1, 0, 0));
	}

	public Pos up(int n) {
		return offset(0, n, 0);
	}

	public Pos down(int n) {
		return offset(0, -n, 0);
	}
}
