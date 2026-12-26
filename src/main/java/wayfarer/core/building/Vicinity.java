package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Whether a player who is somewhere could get at one of some blocks, as far as that can be told from the map. It says yes a little too often, but at once,
 * so that all other places need no closer look. That matters when thousands of places are asked for thousands of blocks.
 */
public final class Vicinity {
	/** The ground is parted into squares of this size, larger than the hand gets. */
	private final int side;
	/** Those with one of the blocks in them or in a square beside them. */
	private final Set<Pos> squares;

	/** @param range how far the hand gets from the eyes, in blocks */
	public Vicinity(Stream<Pos> blocks, double range) {
		side = (int) Math.ceil(range) + 1;
		Set<Pos> own = blocks.map(this::square).collect(Collectors.toSet());
		squares = new HashSet<>();
		for (Pos square : own) {
			for (int x : List.of(-1, 0, 1)) {
				for (int z : List.of(-1, 0, 1)) squares.add(square.offset(x, 0, z));
			}
		}
	}

	public boolean has(Pos place) {
		return squares.contains(square(place));
	}

	private Pos square(Pos at) {
		return new Pos(Math.floorDiv(at.x(), side), 0, Math.floorDiv(at.z(), side));
	}
}
