package wayfarer.core.using;

/**
 * Where the ways that two ender eyes have shown cross.
 *
 * @param error how far off it can be, in blocks
 */
record EyeCrossing(double x, double z, double error) {
	/**
	 * Measured: how far beside its true way an eye was seen, in blocks. In 24 flights in the game toward three strongholds, followed from the
	 * first tick to the last, it was at most 0.00023; the client knows its place to 1/4096.
	 */
	private static final double BESIDE = 1.0 / 4096;
	/**
	 * Design choice: a crossing that can be farther off is not told. Derived: ways to two different strongholds cross anywhere, so of 20 such
	 * crossings at most one is this near to the corner of a chunk by chance. Cost: 1700 blocks from the stronghold, the second eye must
	 * be thrown at least 60 blocks to the side of the first way, and 2700 blocks from it 150.
	 */
	private static final double MAX_ERROR = 2;
	/** Vanilla: a stronghold begins at the corner of a chunk ({@code StructurePlacement.getLocatePos}). */
	private static final int CHUNK = 16;

	static EyeCrossing of(EyeFlight one, EyeFlight other) {
		double oneX = (one.to().x() - one.from().x()) / one.out();
		double oneZ = (one.to().z() - one.from().z()) / one.out();
		double otherX = (other.to().x() - other.from().x()) / other.out();
		double otherZ = (other.to().z() - other.from().z()) / other.out();
		double betweenX = other.from().x() - one.from().x();
		double betweenZ = other.from().z() - one.from().z();
		double sine = oneX * otherZ - oneZ * otherX;
		double alongOne = (betweenX * otherZ - betweenZ * otherX) / sine;
		double alongOther = (betweenX * oneZ - betweenZ * oneX) / sine;
		double error = (alongOne / one.out() + alongOther / other.out()) * BESIDE / Math.abs(sine);
		// Nearer than that, both eyes would have gone to the stronghold itself. This is also so for a crossing behind one of them.
		boolean ahead = Math.min(alongOne, alongOther) > EyeFlight.FAR_OUT;
		return new EyeCrossing(one.from().x() + oneX * alongOne, one.from().z() + oneZ * alongOne, ahead ? error : Double.POSITIVE_INFINITY);
	}

	/** Whether a stronghold begins there. Ways that are nearly the same cross nowhere in particular, and those to two strongholds not at a corner. */
	boolean isStronghold() {
		return error <= MAX_ERROR && Math.hypot(x - corner(x), z - corner(z)) <= error;
	}

	/** The {@code x} and {@code z} where the stronghold begins. */
	String corner() {
		return corner(x) + "," + corner(z);
	}

	private static long corner(double at) {
		return Math.round(at / CHUNK) * CHUNK;
	}
}
