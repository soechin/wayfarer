package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Some places in an order of their own, such as the nearest ones first, and those of them that are around a block, in the same order. A player gets to
 * thousands of places at a large building, and to look through all of them for each of its blocks takes most of the time, the more the larger it is.
 */
public final class Nearby {
	/** How long and how wide the squares are in which the blocks are asked for, in blocks as a power of two. Any size does. */
	private static final int SQUARE = 3;

	private record Square(int x, int z) {
	}

	private final Collection<Pos> places;
	private final double range;
	/** Those around each square that was asked for. */
	private final Map<Square, List<Pos>> around = new HashMap<>();

	/** @param range how far from a block they can be, along x and along z */
	public Nearby(Collection<Pos> places, double range) {
		this.places = places;
		this.range = range;
	}

	/** Those that are no farther than that from the block, and some more. */
	public List<Pos> of(Pos block) {
		return around.computeIfAbsent(new Square(block.x() >> SQUARE, block.z() >> SQUARE), square -> {
			List<Pos> near = new ArrayList<>();
			// This is the one time that all of them are looked at, for all of the blocks in the square.
			for (Pos place : places) if (isNear(place.x(), square.x()) && isNear(place.z(), square.z())) near.add(place);
			return near;
		});
	}

	private boolean isNear(int at, int square) {
		int first = square << SQUARE;
		return at >= first - range && at < first + (1 << SQUARE) + range;
	}
}
