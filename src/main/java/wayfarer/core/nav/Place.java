package wayfarer.core.nav;

/**
 * A place to stand.
 *
 * @param pos    the block the feet are in: the open block above a full one, or a partial block itself
 * @param floor  the height of the feet
 * @param ground the block that holds the player up
 */
record Place(Pos pos, double floor, Cell ground) {
	/** The place with feet in {@code pos}, a block that is {@code in} and has {@code below} under it, or null. */
	static Place of(Pos pos, Cell in, Cell below) {
		if (in.kind() == Cell.Kind.OPEN) return below.top() == 1 ? new Place(pos, pos.y(), below) : null;
		return in.top() > 0 && in.top() < 1 ? new Place(pos, pos.y() + in.top(), in) : null;
	}
}
