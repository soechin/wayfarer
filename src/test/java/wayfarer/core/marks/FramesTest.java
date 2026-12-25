package wayfarer.core.marks;

import org.junit.jupiter.api.Test;
import wayfarer.core.marks.Trail.Vector;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FramesTest {
	private static final Pos BLOCK = new Pos(3, 64, 0);
	private static final double HALF_WIDTH = 0.001;
	/** Straight before the west side of the block. */
	private static final Vector BEFORE = new Vector(-2, 64.5, 0.5);

	/** One line of a frame, with its ends in the middle of its width. */
	private record Line(Vector from, Vector to, Vector sideFrom, Vector sideTo) {
	}

	@Test
	void onlyTheSidesTowardThePlayerHaveAFrame() {
		List<Line> front = lines(BEFORE, BLOCK);
		assertEquals(4, front.size());
		for (Line line : front) {
			assertEquals(3, line.from().x(), 1e-9);
			assertEquals(3, line.to().x(), 1e-9);
		}
		assertEquals(9, lines(new Vector(-2, 70, 9), BLOCK).size(), "three sides, which share three edges");
		assertTrue(lines(new Vector(3.5, 64.5, 0.5), BLOCK).isEmpty(), "in the block");
	}

	@Test
	void eachOfTheBlocksHasItsOwnFrame() {
		Vector between = new Vector(-2, 65, 0.5);
		assertEquals(7, lines(between, BLOCK, BLOCK.up(1)).size(), "with the edge between them, but only once");
		assertEquals(4 + 4, lines(BEFORE, BLOCK, BLOCK.offset(1, 0, 0)).size(), "one behind the other");
		assertTrue(lines(BEFORE).isEmpty());
	}

	@Test
	void theLinesFaceThePlayerAndLookEquallyWide() {
		Vector eyes = new Vector(-20, 80, 11);
		for (Line line : lines(eyes, BLOCK, BLOCK.offset(30, 0, 0))) {
			expectSide(eyes, line.from(), line.sideFrom());
			expectSide(eyes, line.to(), line.sideTo());
			assertEquals(1, line.to().minus(line.from()).length(), 1e-9);
			assertTrue(line.sideFrom().dot(line.sideTo()) > 0, "without a twist");
		}
	}

	@Test
	void anEdgeThatPointsAtTheEyesIsNotSeen() {
		List<Line> along = lines(new Vector(-2, 65, 1), BLOCK.offset(1, 1, 0));
		assertEquals(0, along.stream().filter(line -> line.sideFrom().length() > 0 && line.from().y() == 65 && line.to().y() == 65
			&& line.from().z() == 1 && line.to().z() == 1).count());
	}

	private static void expectSide(Vector eyes, Vector end, Vector side) {
		Vector toEyes = eyes.minus(end);
		assertEquals(0, side.dot(toEyes), 1e-9);
		assertEquals(toEyes.length() * HALF_WIDTH, side.length(), 1e-9);
	}

	private static List<Line> lines(Vector eyes, Pos... blocks) {
		List<Vector> corners = Frames.of(List.of(blocks), eyes, HALF_WIDTH);
		List<Line> lines = new ArrayList<>();
		for (int i = 0; i < corners.size(); i += 4) {
			Vector from = corners.get(i).plus(corners.get(i + 3)).times(0.5);
			Vector to = corners.get(i + 1).plus(corners.get(i + 2)).times(0.5);
			lines.add(new Line(from, to, corners.get(i).minus(from), corners.get(i + 1).minus(to)));
		}
		return lines;
	}
}
