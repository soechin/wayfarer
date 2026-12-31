package wayfarer.core.nav;

/**
 * What a search keeps apart. Where a player can go on to from a doorway depends on the side from which they came in, because the leaf of the door can be in the way
 * from one side and not from another. So a doorway counts once for each of its sides, four at most, and all other places count once.
 *
 * @param place where they are
 * @param from  the place from which they came there when it is a {@link Grid#isDoorway doorway}, otherwise null; null also where they set out
 */
record Entry(Pos place, Pos from) {
	/** Where they are after that move away from {@code from}. */
	static Entry after(Pos from, Moves.Move move) {
		return new Entry(move.to(), move.intoDoorway() ? from : null);
	}
}
