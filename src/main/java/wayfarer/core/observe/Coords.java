package wayfarer.core.observe;

/** How positions are written in replies. */
public final class Coords {
	private Coords() {
	}

	/** The block that contains (x, y, z), as {@code x,y,z}; like Minecraft's block position, it rounds down. */
	public static String block(double x, double y, double z) {
		return (long) Math.floor(x) + "," + (long) Math.floor(y) + "," + (long) Math.floor(z);
	}
}
