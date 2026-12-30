package wayfarer.core.penning;

import wayfarer.core.nav.Pos;

/**
 * Where somebody is, seen from above, and how high.
 *
 * @param x    of the middle of the body
 * @param y    of the feet
 * @param z    of the middle of the body
 * @param half half of how wide the body is
 */
public record Footprint(double x, double y, double z, double half) {
	/** Vanilla: a mob up to so wide stops so much minus half of its width before the middle of a block, and a wider one half of its width ({@code PathNavigation.followThePath}). */
	private static final double NARROW = 0.75;

	/** Derived: and it slides on so far, as its speed of 0.088 falls to 0.546 in each tick. */
	private static final double SLIDES = 0.1;

	/** The block that the feet are in. */
	Pos block() {
		return new Pos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
	}

	/** How far it is from the middle of that place, on level ground. */
	double distance(Pos place) {
		return Math.hypot(place.x() + 0.5 - x, place.z() + 0.5 - z);
	}

	/** The same mob after it has walked to that block: it stops as soon as it is near enough to the middle. */
	Footprint stoppedIn(Pos block) {
		double off = (2 * half > NARROW ? half : NARROW - half) - SLIDES;
		return new Footprint(Math.clamp(x, block.x() + 0.5 - off, block.x() + 0.5 + off), block.y(), Math.clamp(z, block.z() + 0.5 - off, block.z() + 0.5 + off), half);
	}
}
