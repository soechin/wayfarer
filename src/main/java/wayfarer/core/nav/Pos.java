package wayfarer.core.nav;

import java.util.Comparator;
import java.util.List;

/** A block position. */
public record Pos(int x, int y, int z) {
	/** From the bottom up, there from north to south, and there from west to east. */
	public static final Comparator<Pos> UPWARD = Comparator.comparingInt(Pos::y).thenComparingInt(Pos::z).thenComparingInt(Pos::x);

	public Pos offset(int dx, int dy, int dz) {
		return new Pos(x + dx, y + dy, z + dz);
	}

	/** Whether both are above each other, or the same. */
	public boolean sameColumn(Pos other) {
		return x == other.x && z == other.z;
	}

	/** How far the middles of the two are from each other, seen from above. */
	public double distance(Pos other) {
		return Math.hypot(other.x - x, other.z - z);
	}

	/** The same in a straight line, up or down included. */
	public double straight(Pos other) {
		return Math.hypot(distance(other), other.y - y);
	}

	/** The steps it takes to get to the column of the other, one block to a side each. */
	public int stepsToColumn(Pos other) {
		return Math.abs(other.x - x) + Math.abs(other.z - z);
	}

	/** Derived: the fewest steps it takes to get to the other, as each goes one block to a side and at most one up or down. */
	public int steps(Pos other) {
		return Math.max(stepsToColumn(other), Math.abs(other.y - y));
	}

	/** Whether the way from the neighbor {@code before} over this block to the neighbor {@code after} is straight, seen from above. */
	public boolean straightOn(Pos before, Pos after) {
		return after.x - x == x - before.x && after.z - z == z - before.z;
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
