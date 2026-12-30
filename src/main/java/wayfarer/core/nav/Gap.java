package wayfarer.core.nav;

import java.util.List;

/**
 * What the leaves of doors, and ladders, which are as thick, leave free of a column for a body, seen from above and counted from the corner of the block. Without
 * any that is all of it. Beside one, a body has 0.21 blocks to spare.
 */
record Gap(double minX, double minZ, double maxX, double maxZ) {
	static final Gap WHOLE = new Gap(0, 0, 1, 1);

	/** What is free at the feet and at the head of a player who stands in {@code place}; all of it without a floor there. */
	static Gap at(Grid grid, Pos place) {
		Place stands = grid.place(place);
		return stands == null ? WHOLE : of(grid, stands.room(stands.floor()));
	}

	/** What is free in all of these blocks, which are above each other. */
	static Gap of(Grid grid, List<Pos> room) {
		Gap gap = WHOLE;
		for (Pos p : room) gap = gap.and(of(grid.cell(p)));
		return gap;
	}

	static Gap of(Cell cell) {
		if (cell.kind() != Cell.Kind.DOORWAY && cell.kind() != Cell.Kind.CLIMBABLE) return WHOLE;
		return new Gap(cell.sideX() < 0 ? Cell.LEAF : 0, cell.sideZ() < 0 ? Cell.LEAF : 0, cell.sideX() > 0 ? 1 - Cell.LEAF : 1,
			cell.sideZ() > 0 ? 1 - Cell.LEAF : 1);
	}

	/** What is free in both. */
	Gap and(Gap other) {
		return new Gap(Math.max(minX, other.minX), Math.max(minZ, other.minZ), Math.min(maxX, other.maxX), Math.min(maxZ, other.maxZ));
	}

	/** Whether nothing is on the side toward the neighbor at this offset. */
	boolean isOpenTo(int x, int z) {
		return (x < 0 ? minX == 0 : x == 0 || maxX == 1) && (z < 0 ? minZ == 0 : z == 0 || maxZ == 1);
	}

	/** How far off the middle a body still fits. */
	double spareX() {
		return (maxX - minX) / 2 - Body.HALF_WIDTH;
	}

	double spareZ() {
		return (maxZ - minZ) / 2 - Body.HALF_WIDTH;
	}

	double middleX() {
		return (minX + maxX) / 2;
	}

	double middleZ() {
		return (minZ + maxZ) / 2;
	}
}
