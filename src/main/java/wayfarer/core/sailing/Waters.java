package wayfarer.core.sailing;

import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The water as a boat sees it. The game reads real blocks; tests draw their own.
 *
 * <p>A way for a boat leads over the corners of blocks: a boat with its middle on one needs the four blocks around it and no other, so it also fits into a
 * canal that is two blocks wide. Such a corner is called by the block to the south-east of it, at the height of the water block that the boat floats in.
 */
@FunctionalInterface
public interface Waters {
	/** What is in the column of that block for a boat that floats at its height. */
	Water at(int x, int y, int z);

	default Water at(Pos p) {
		return at(p.x(), p.y(), p.z());
	}

	/** The four blocks around a corner. */
	static Stream<Pos> around(Pos corner) {
		return Stream.of(corner.offset(-1, 0, -1), corner.offset(0, 0, -1), corner.offset(-1, 0, 0), corner);
	}

	/** Whether a boat can float with its middle on that corner. */
	default boolean carries(Pos corner) {
		return at(corner).carries() && at(corner.offset(-1, 0, -1)).carries() && at(corner.offset(0, 0, -1)).carries() && at(corner.offset(-1, 0, 0)).carries();
	}

	/** Whether a boat there would have to push through lily pads. */
	default boolean hasPads(Pos corner) {
		return around(corner).anyMatch(p -> at(p) == Water.LILY_PADS);
	}

	/** The same waters for whoever looks at each block many times: what changes afterwards, they do not see. */
	default Waters remembered() {
		Map<Pos, Water> known = new HashMap<>();
		return (x, y, z) -> known.computeIfAbsent(new Pos(x, y, z), this::at);
	}
}
