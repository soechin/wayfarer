package wayfarer.core.marks;

import wayfarer.core.marks.Opening.Face;
import wayfarer.core.marks.Trail.Vector;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** A frame around each of some blocks, also where they touch: the edges of the sides that the player would see if nothing was before them. */
public final class Frames {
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
	public static List<Vector> of(Collection<Pos> blocks, Vector eyes, double halfWidth) {
		Set<Edge> edges = new LinkedHashSet<>();
		for (Pos block : blocks) {
			for (Face face : new Opening(List.of(block)).faces()) if (isSeen(face, eyes)) edges.addAll(edges(face));
		}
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
