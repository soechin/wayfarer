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

	private record Line(End from, End to) {
	}

	/**
	 * One end of a line.
	 *
	 * @param corner of the block
	 * @param past   how far the line goes past it
	 * @param side   from the middle of the line to its border
	 */
	private record End(Vector corner, Vector past, Vector side) {
		/** The lines are thin and near enough that the corner is the closest point with whole numbers. */
		static End of(Vector border, Vector otherBorder) {
			Vector middle = border.plus(otherBorder).times(0.5);
			Vector corner = new Vector(Math.rint(middle.x()), Math.rint(middle.y()), Math.rint(middle.z()));
			return new End(corner, middle.minus(corner), border.minus(middle));
		}
	}

	@Test
	void onlyTheSidesTowardThePlayerHaveAFrame() {
		List<Line> front = lines(BEFORE, BLOCK);
		assertEquals(4, front.size());
		for (Line line : front) {
			assertEquals(3, line.from().corner().x());
			assertEquals(3, line.to().corner().x());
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
			expectWidth(eyes, line.from(), line.from().side());
			expectWidth(eyes, line.to(), line.to().side());
			assertEquals(1, line.to().corner().minus(line.from().corner()).length());
			assertTrue(line.from().side().dot(line.to().side()) > 0, "without a twist");
		}
	}

	@Test
	void theLinesGoPastTheCornersByHalfOfTheirWidth() {
		Vector eyes = new Vector(-20, 80, 11);
		for (Line line : lines(eyes, BLOCK)) {
			Vector edge = line.to().corner().minus(line.from().corner());
			expectWidth(eyes, line.from(), line.from().past());
			expectWidth(eyes, line.to(), line.to().past());
			assertEquals(0, line.from().past().dot(line.from().side()), 1e-9);
			assertTrue(line.from().past().dot(edge) < 0, "away from the edge");
			assertTrue(line.to().past().dot(edge) > 0, "away from the edge");
		}
	}

	@Test
	void anEdgeThatPointsAtTheEyesIsNotSeen() {
		List<Line> along = lines(new Vector(-2, 65, 1), BLOCK.offset(1, 1, 0));
		assertEquals(0, along.stream().filter(line -> line.from().side().length() > 0 && line.from().corner().y() == 65 && line.to().corner().y() == 65
			&& line.from().corner().z() == 1 && line.to().corner().z() == 1).count());
	}

	/** Half of the width of a line, at right angles to where the player looks. */
	private static void expectWidth(Vector eyes, End end, Vector half) {
		Vector toEyes = eyes.minus(end.corner());
		assertEquals(0, half.dot(toEyes), 1e-9);
		assertEquals(toEyes.length() * HALF_WIDTH, half.length(), 1e-9);
	}

	private static List<Line> lines(Vector eyes, Pos... blocks) {
		List<Vector> corners = Frames.of(List.of(blocks), eyes, HALF_WIDTH);
		List<Line> lines = new ArrayList<>();
		for (int i = 0; i < corners.size(); i += 4) {
			lines.add(new Line(End.of(corners.get(i), corners.get(i + 3)), End.of(corners.get(i + 1), corners.get(i + 2))));
		}
		return lines;
	}
}
