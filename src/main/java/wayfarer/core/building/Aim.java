package wayfarer.core.building;

/**
 * Which way a player looks, as far as vanilla goes by it to turn a block that they place: along which axes most and least, to which side of each, and to
 * which of 16 parts of the horizon. Two looks that are equal here turn a block in the same way. Vanilla: {@code Direction.orderedByNearest},
 * {@code Direction.fromYRot} and {@code RotationSegment.convertToSegment}.
 *
 * @param axes the signs along x, y and z, and which of each two of them is the longer one, a bit for each
 * @param part the part of the horizon, from 0 in the south on toward the west
 */
public record Aim(int axes, int part) {
	private static final int PARTS = 16;

	/** That of a look from the eyes to what is so far away along each axis. */
	public static Aim of(double x, double y, double z) {
		double farX = Math.abs(x);
		double farY = Math.abs(y);
		double farZ = Math.abs(z);
		int axes = bit(x > 0, 0) | bit(y > 0, 1) | bit(z > 0, 2) | bit(farX > farZ, 3) | bit(farY > farX, 4) | bit(farY > farZ, 5);
		return new Aim(axes, Math.floorMod(Math.round(Math.atan2(-x, z) / (2 * Math.PI) * PARTS), PARTS));
	}

	private static int bit(boolean set, int place) {
		return set ? 1 << place : 0;
	}
}
