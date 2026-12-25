package wayfarer.core.marks;

import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The hole that is left when some blocks are dug: the sides of them, but none between two of them. For a single block, these are all its sides. */
public final class Opening {
	private static final List<Pos> SIDES = List.of(new Pos(1, 0, 0), new Pos(-1, 0, 0), new Pos(0, 1, 0), new Pos(0, -1, 0),
		new Pos(0, 0, 1), new Pos(0, 0, -1));

	/**
	 * One side of a block.
	 *
	 * @param out the direction it faces, one block long
	 */
	public record Face(Pos block, Pos out) {
		/** The corners, as the lowest corners of the blocks at these positions, counterclockwise for somebody who looks at the face. */
		public List<Pos> corners() {
			boolean positive = out.x() + out.y() + out.z() > 0;
			Pos first = positive ? add(block, out) : block;
			Pos across = across();
			Pos up = turned(across);
			Pos opposite = add(add(first, across), up);
			return positive ? List.of(first, add(first, across), opposite, add(first, up)) : List.of(first, add(first, up), opposite, add(first, across));
		}

		/** One of the two directions along the face; the other one is {@link #turned} from it. */
		private Pos across() {
			return turned(new Pos(Math.abs(out.x()), Math.abs(out.y()), Math.abs(out.z())));
		}
	}

	private final Set<Face> faces = new LinkedHashSet<>();

	/** @param dig the blocks to dig */
	public Opening(Collection<Pos> dig) {
		Set<Pos> gone = new HashSet<>(dig);
		for (Pos block : dig) {
			for (Pos out : SIDES) {
				if (!gone.contains(add(block, out))) faces.add(new Face(block, out));
			}
		}
	}

	public Collection<Face> faces() {
		return faces;
	}

	private static Pos add(Pos a, Pos b) {
		return a.offset(b.x(), b.y(), b.z());
	}

	/** From x to y, from y to z and from z to x. */
	private static Pos turned(Pos p) {
		return new Pos(p.z(), p.x(), p.y());
	}
}
