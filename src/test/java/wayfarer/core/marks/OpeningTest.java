package wayfarer.core.marks;

import org.junit.jupiter.api.Test;
import wayfarer.core.marks.Opening.Face;
import wayfarer.core.nav.Pos;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpeningTest {
	private static final Pos BLOCK = new Pos(3, 64, 0);
	private static final Pos NORTH = new Pos(0, 0, -1);

	/** In a wall that begins at z = 0, and seen from the north. */
	private static Opening inAWall(Pos... dig) {
		return new Opening(List.of(dig), pos -> pos.z() >= 0);
	}

	@Test
	void onlyTheSidesInFrontOfTheWallAreShown() {
		assertEquals(Set.of(new Face(BLOCK, NORTH), new Face(BLOCK.up(1), NORTH)), new HashSet<>(inAWall(BLOCK, BLOCK.up(1)).faces()));
	}

	@Test
	void theSideBetweenTwoBlocksToDigIsNotShown() {
		Opening both = new Opening(List.of(BLOCK, BLOCK.up(1)), _ -> false);
		assertEquals(10, both.faces().size(), "five of each block");
		assertFalse(both.faces().contains(new Face(BLOCK, new Pos(0, 1, 0))));
		assertFalse(both.faces().contains(new Face(BLOCK.up(1), new Pos(0, -1, 0))));
	}

	@Test
	void whatIsHiddenIsNotShown() {
		assertTrue(inAWall(new Pos(3, 64, 1)).faces().isEmpty());
	}

	@Test
	void everySideFacesOutward() {
		Opening alone = new Opening(List.of(BLOCK), _ -> false);
		assertEquals(6, alone.faces().size());
		for (Face face : alone.faces()) {
			List<Pos> corners = face.corners();
			assertEquals(4, new HashSet<>(corners).size());
			assertEquals(face.out(), cross(minus(corners.get(1), corners.get(0)), minus(corners.get(2), corners.get(1))), "counterclockwise: " + face);
			for (Pos corner : corners) {
				Pos from = minus(corner, BLOCK);
				assertEquals(Math.max(0, dot(face.out(), new Pos(1, 1, 1))), dot(from, new Pos(Math.abs(face.out().x()), Math.abs(face.out().y()), Math.abs(face.out().z()))),
					"on that side of the block: " + face);
			}
		}
	}

	private static Pos minus(Pos a, Pos b) {
		return new Pos(a.x() - b.x(), a.y() - b.y(), a.z() - b.z());
	}

	private static int dot(Pos a, Pos b) {
		return a.x() * b.x() + a.y() * b.y() + a.z() * b.z();
	}

	private static Pos cross(Pos a, Pos b) {
		return new Pos(a.y() * b.z() - a.z() * b.y(), a.z() * b.x() - a.x() * b.z(), a.x() * b.y() - a.y() * b.x());
	}
}
