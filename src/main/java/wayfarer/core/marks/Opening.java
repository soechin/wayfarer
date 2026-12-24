package wayfarer.core.marks;

import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Where blocks are to be dug, as the player sees it: the sides of them that are not hidden by other blocks, and lights around each hole that
 * will be there, like a door frame, however many blocks it is made of.
 */
public final class Opening {
	/** Design choice: how many lights there are to a block, so that they look like a line. */
	private static final int MOTES_PER_EDGE = 5;
	/** Design choice: just before the blocks, so that no light is half inside of them. */
	private static final double BEFORE = 0.06;
	/** Design choice: small, because the player stands right before the blocks. */
	private static final double SIZE = 0.3;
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

	/** A line from a corner, one block long. */
	private record Edge(Pos corner, Pos along) {
	}

	private final Set<Face> faces = new LinkedHashSet<>();

	/**
	 * @param dig    the blocks to dig
	 * @param hidden whether the block at a position hides what is behind it
	 */
	public Opening(Collection<Pos> dig, Predicate<Pos> hidden) {
		Set<Pos> gone = new HashSet<>(dig);
		for (Pos block : dig) {
			for (Pos out : SIDES) {
				Pos before = add(block, out);
				if (!gone.contains(before) && !hidden.test(before)) faces.add(new Face(block, out));
			}
		}
	}

	/** The sides of the blocks that can be seen. */
	public Collection<Face> faces() {
		return faces;
	}

	/** The lights around them, none between two that lie in one plane. */
	public List<Mote> motes() {
		// For each edge, the direction away from all faces that meet there.
		Map<Edge, Pos> edges = new LinkedHashMap<>();
		for (Face face : faces) {
			Pos across = face.across();
			Pos up = turned(across);
			Pos first = face.corners().getFirst();
			addEdge(edges, face, new Edge(first, up), minus(across));
			addEdge(edges, face, new Edge(add(first, across), up), across);
			addEdge(edges, face, new Edge(first, across), minus(up));
			addEdge(edges, face, new Edge(add(first, up), across), up);
		}
		List<Mote> motes = new ArrayList<>();
		edges.forEach((edge, away) -> {
			for (int i = 0; i < MOTES_PER_EDGE; i++) {
				double along = (i + 0.5) / MOTES_PER_EDGE;
				motes.add(new Mote(edge.corner().x() + edge.along().x() * along + away.x() * BEFORE,
					edge.corner().y() + edge.along().y() * along + away.y() * BEFORE,
					edge.corner().z() + edge.along().z() * along + away.z() * BEFORE, SIZE));
			}
		});
		return motes;
	}

	/** Adds one edge of a face, unless the face goes on {@code beyond} it. */
	private void addEdge(Map<Edge, Pos> edges, Face face, Edge edge, Pos beyond) {
		if (!faces.contains(new Face(add(face.block(), beyond), face.out()))) edges.merge(edge, face.out(), Opening::add);
	}

	private static Pos add(Pos a, Pos b) {
		return a.offset(b.x(), b.y(), b.z());
	}

	private static Pos minus(Pos p) {
		return new Pos(-p.x(), -p.y(), -p.z());
	}

	/** From x to y, from y to z and from z to x. */
	private static Pos turned(Pos p) {
		return new Pos(p.z(), p.x(), p.y());
	}
}
