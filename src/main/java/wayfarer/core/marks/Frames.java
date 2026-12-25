package wayfarer.core.marks;

import wayfarer.core.marks.Opening.Face;
import wayfarer.core.marks.Trail.Vector;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The frame around some blocks. Those that touch have one together: its lines are where their surface bends, but not between two of them. */
public final class Frames {
	/** Of which sides of the blocks the frame shows the edges. */
	public enum Sides {
		/** As if the blocks were made of glass. */
		ALL,
		/** Only those that the player would see if nothing was before them. */
		SEEN
	}

	/** @param from the end with the lower coordinates, so that an edge that two sides or two blocks share is the same one */
	private record Edge(Pos from, Pos to) {
		static Edge of(Pos a, Pos b) {
			return a.x() + a.y() + a.z() < b.x() + b.y() + b.z() ? new Edge(a, b) : new Edge(b, a);
		}
	}

	private Frames() {
	}

	/**
	 * The four corners of a line along each edge. It faces the player, and gets wider with the distance, so that it always looks as wide. Its ends
	 * go past those of the edge by half of the width, so that lines that meet make a whole corner.
	 *
	 * @param eyes      of the player
	 * @param halfWidth half of the width of a line one block away
	 */
	public static List<Vector> of(Collection<Pos> blocks, Sides sides, Vector eyes, double halfWidth) {
		Set<Edge> edges = new LinkedHashSet<>();
		Map<Edge, Set<Pos>> directions = new HashMap<>();
		for (Face face : new Opening(blocks).faces()) {
			for (Edge edge : edges(face)) {
				directions.computeIfAbsent(edge, _ -> new HashSet<>()).add(face.out());
				if (sides == Sides.ALL || isSeen(face, eyes)) edges.add(edge);
			}
		}
		// Between two sides that face the same way, the surface is flat.
		edges.removeIf(edge -> directions.get(edge).size() == 1);
		List<Vector> corners = new ArrayList<>();
		for (Edge edge : edges) {
			Vector from = vector(edge.from());
			Vector to = vector(edge.to());
			// The same at both ends, as it is at right angles to the triangle that they make with the eyes.
			Vector side = to.minus(from).cross(eyes.minus(from)).withLength(halfWidth, new Vector(0, 0, 0));
			Vector sideFrom = side.times(eyes.minus(from).length());
			Vector sideTo = side.times(eyes.minus(to).length());
			// At right angles to the side and to where the player looks, and as long as the side.
			Vector start = from.plus(side.cross(eyes.minus(from)));
			Vector end = to.minus(side.cross(eyes.minus(to)));
			corners.addAll(List.of(start.plus(sideFrom), end.plus(sideTo), end.minus(sideTo), start.minus(sideFrom)));
		}
		return corners;
	}

	private static boolean isSeen(Face face, Vector eyes) {
		return eyes.minus(vector(face.corners().getFirst())).dot(vector(face.out())) > 0;
	}

	private static List<Edge> edges(Face face) {
		List<Pos> corners = face.corners();
		List<Edge> edges = new ArrayList<>();
		for (int i = 0; i < corners.size(); i++) edges.add(Edge.of(corners.get(i), corners.get((i + 1) % corners.size())));
		return edges;
	}

	private static Vector vector(Pos pos) {
		return new Vector(pos.x(), pos.y(), pos.z());
	}
}
