package wayfarer.core.nav;

/** A block position. */
public record Pos(int x, int y, int z) {
	public Pos offset(int dx, int dy, int dz) {
		return new Pos(x + dx, y + dy, z + dz);
	}

	/** Whether both are above each other, or the same. */
	boolean sameColumn(Pos other) {
		return x == other.x && z == other.z;
	}

	public Pos up(int n) {
		return offset(0, n, 0);
	}

	public Pos down(int n) {
		return offset(0, -n, 0);
	}
}
