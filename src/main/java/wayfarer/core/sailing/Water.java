package wayfarer.core.sailing;

import wayfarer.core.nav.Cell;

/** What a boat meets in a column whose block at a certain height is the one that it would float in. */
public enum Water {
	/** Still water with room above it for the boat and whoever sits in it. */
	OPEN,
	/**
	 * The same with a lily pad on it. Vanilla: it stops a boat and breaks when the boat touches it ({@code LilyPadBlock.entityInside}).
	 */
	LILY_PADS,
	/** Something that a boat only stops at, such as the shore. */
	WALL,
	/** A place that no boat may get into: a current, a bubble column that throws it up or pulls it down, or a fall. Or it hits the head of who sits in it. */
	NEVER,
	/** Not loaded, so nobody knows. */
	UNKNOWN;

	/**
	 * What it is. Derived: the top of a boat in the water is 0.09 above the block that it floats in, so what is in the next one stops it, too. Whoever sits in one
	 * reaches up into the block above that: 1.9 blocks above the water block, and 2.4 on a raft. Vanilla: {@code AbstractBoat.floatBoat}, {@code
	 * EntityTypes.OAK_BOAT} and {@code Entity.positionRider}. Design choice: water that flows counts as a current, however slowly, because it leads to a fall or is
	 * too shallow as a rule. Cost: a boat does not use a canal of it.
	 *
	 * @param at    the block that it would float in
	 * @param still whether that is a source of water that does not pull along what floats in it, as it does with lower water beside it
	 * @param above the block above that
	 * @param pad   whether that is a lily pad
	 * @param head  the block above both
	 */
	public static Water of(Cell at, boolean still, Cell above, boolean pad, Cell head) {
		if (at.kind() == Cell.Kind.UNLOADED) return UNKNOWN;
		if (stops(at) || !pad && stops(above)) return WALL;
		boolean room = (pad || above.kind() == Cell.Kind.OPEN) && head.kind() == Cell.Kind.OPEN;
		if (!still || at.kind() != Cell.Kind.WATER || !room) return NEVER;
		return pad ? LILY_PADS : OPEN;
	}

	/** Whether that has a shape that a boat runs against. */
	private static boolean stops(Cell cell) {
		return switch (cell.kind()) {
			case FLOOR, STAIRS, FARMLAND, DOORWAY, AVOID -> true;
			default -> false;
		};
	}

	/** Whether a boat may be there. */
	public boolean carries() {
		return this == OPEN || this == LILY_PADS;
	}
}
