package wayfarer.core.marks;

import org.junit.jupiter.api.Test;
import wayfarer.core.marks.Trail.Slice;
import wayfarer.core.nav.Way;
import wayfarer.core.nav.Way.Spot;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrailTest {
	private static final double FLOOR = 64 + Trail.ABOVE_FLOOR;
	private static final Spot FAR = new Spot(99.5, 64, 0.5);

	@Test
	void theLineBeginsHalfAStepBeforeThePlayer() {
		List<Slice> line = line(FAR, at(0, 64, 0), at(1, 64, 0), at(2, 64, 0));
		assertEquals(0, strengthAt(line, 0.5), 1e-9);
		assertEquals(0, strengthAt(line, 1), 1e-9);
		assertEquals(0.5, strengthAt(line, 1.25), 1e-9);
		assertEquals(1, strengthAt(line, 1.5), 1e-9);
		assertEquals(2.5, line.getLast().x(), 1e-9, "to the last step that is known");
		for (Slice slice : line) {
			assertEquals(0.5, slice.z(), 1e-9);
			assertEquals(FLOOR, slice.y(), 1e-9);
			assertEquals(0, slice.sideX(), 1e-9);
			assertEquals(Trail.HALF_WIDTH, slice.sideZ(), 1e-9);
		}
	}

	@Test
	void itEndsAtTheBlockOfTheGoal() {
		Spot goal = at(2, 64, 0);
		assertEquals(2, line(goal, at(0, 64, 0), at(1, 64, 0), goal).getLast().x(), 1e-9);
		assertTrue(line(goal, goal).isEmpty(), "in the goal");
	}

	@Test
	void theLastStepsFade() {
		Spot[] steps = new Spot[Trail.STEPS + 1];
		for (int x = 0; x < steps.length; x++) steps[x] = at(x, 64, 0);
		List<Slice> line = line(FAR, steps);
		assertEquals(1, strengthAt(line, 5.5), 1e-9);
		assertEquals(0.5, strengthAt(line, 7.5), 1e-9);
		assertEquals(0, strengthAt(line, 9.5), 1e-9);
	}

	@Test
	void nothingJumpsWhenThePlayerGetsToTheNextStep() {
		Spot[] steps = new Spot[Trail.STEPS + 2];
		for (int x = 0; x < steps.length; x++) steps[x] = at(x, 64, 0);
		for (double x : new double[]{1.3, 1.5}) {
			List<Slice> before = Trail.of(way(FAR, List.of(steps).subList(0, Trail.STEPS + 1)), x, 64, 0.5);
			List<Slice> after = Trail.of(way(FAR, List.of(steps).subList(1, Trail.STEPS + 2)), x, 64, 0.5);
			for (double place = 1.5; place <= 10.5; place += 0.25) {
				assertEquals(strengthAt(before, place), strengthAt(after, place), 1e-9, "at " + place + " for a player at " + x);
			}
		}
	}

	@Test
	void itGoesAroundACornerInACurve() {
		Slice middle = line(FAR, at(0, 64, 0), at(1, 64, 0), at(1, 64, 1)).get(Trail.PIECES);
		assertEquals(1.375, middle.x(), 1e-9, "nearer to the inside of the corner than the middle of the block");
		assertEquals(0.625, middle.z(), 1e-9);
		assertEquals(-Trail.HALF_WIDTH * Math.sqrt(0.5), middle.sideX(), 1e-9, "the side is across the line there, too");
		assertEquals(Trail.HALF_WIDTH * Math.sqrt(0.5), middle.sideZ(), 1e-9);
	}

	@Test
	void itRisesBeforeAHigherStepAndSinksAfterIt() {
		List<Slice> up = line(FAR, at(0, 64, 0), at(1, 64, 0), at(2, 65, 0));
		assertEquals(FLOOR, heightAt(up, 1.25), 1e-9, "far from the edge");
		assertTrue(heightAt(up, 1.75) > FLOOR && heightAt(up, 1.75) < FLOOR + 1, "on the way up");
		assertEquals(FLOOR + 1, heightAt(up, 2), 1e-9, "at the edge");
		assertEquals(FLOOR + 1, up.getLast().y(), 1e-9, "on the higher step");
		List<Slice> down = line(FAR, at(0, 65, 0), at(1, 64, 0), at(2, 64, 0));
		assertEquals(FLOOR + 1, heightAt(down, 1), 1e-9, "at the edge");
		assertTrue(heightAt(down, 1.25) > FLOOR && heightAt(down, 1.25) < FLOOR + 1, "on the way down");
		assertEquals(FLOOR, heightAt(down, 1.75), 1e-9, "on the lower step");
	}

	@Test
	void straightUpItStaysAsWide() {
		List<Slice> ladder = line(FAR, at(0, 64, 0), at(1, 64, 0), at(1, 65, 0), at(1, 66, 0));
		assertEquals(0, ladder.getLast().sideX(), 1e-9);
		assertEquals(Trail.HALF_WIDTH, ladder.getLast().sideZ(), 1e-9, "as on the way to the ladder");
		assertEquals(FLOOR + 2, ladder.getLast().y(), 1e-9);
		assertEquals(Trail.HALF_WIDTH, line(FAR, at(1, 64, 0), at(1, 65, 0)).getLast().sideX(), 1e-9, "also from its foot");
	}

	@Test
	void aRoadCanBeginWithTheSamePlaceTwice() {
		List<Slice> line = line(FAR, at(0, 64, 0), at(0, 64, 0), at(1, 64, 0));
		assertEquals(1.5, line.getLast().x(), 1e-9);
		assertEquals(1, line.getLast().strength(), 1e-9);
	}

	/** For a player who stands at the first of these steps. */
	private static List<Slice> line(Spot goal, Spot... ahead) {
		return Trail.of(way(goal, List.of(ahead)), ahead[0].x(), ahead[0].y(), ahead[0].z());
	}

	/** Of a line toward the east. */
	private static double strengthAt(List<Slice> line, double x) {
		return at(line, x).strength();
	}

	private static double heightAt(List<Slice> line, double x) {
		return at(line, x).y();
	}

	private static Slice at(List<Slice> line, double x) {
		return line.stream().filter(slice -> Math.abs(slice.x() - x) < 1e-9).findFirst().orElseThrow();
	}

	private static Way way(Spot goal, List<Spot> ahead) {
		return new Way(ahead, goal, 0, 100);
	}

	/** The middle of the block. */
	private static Spot at(int x, double y, int z) {
		return new Spot(x + 0.5, y, z + 0.5);
	}
}
