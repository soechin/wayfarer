package wayfarer.core.marks;

import org.junit.jupiter.api.Test;
import wayfarer.core.marks.Trail.Slice;
import wayfarer.core.marks.Trail.Vector;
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
		assertEquals(2.5, line.getLast().middle().x(), 1e-9, "to the last step that is known");
		for (Slice slice : line) {
			assertEquals(0.5, slice.middle().z(), 1e-9);
			assertEquals(FLOOR, slice.middle().y(), 1e-9);
			expectSide(0, 0, Trail.HALF_WIDTH, slice);
		}
	}

	@Test
	void itTellsWhereThePlayerSprints() {
		List<Slice> line = sprinted(4, toTheEast(12));
		assertEquals(1, sprintAt(line, 1), 1e-9);
		assertEquals(1, sprintAt(line, 4), 1e-9);
		assertEquals(0.5, sprintAt(line, 4.25), 1e-9, "where the one goes over into the other");
		assertEquals(0, sprintAt(line, 4.5), 1e-9, "the middle of the step");
		assertEquals(0, line.getLast().sprint(), 1e-9);
		for (Slice slice : sprinted(0, toTheEast(12))) assertEquals(0, slice.sprint(), 1e-9);
	}

	@Test
	void itEndsAtTheBlockOfTheGoal() {
		Spot goal = at(2, 64, 0);
		assertEquals(2, line(goal, at(0, 64, 0), at(1, 64, 0), goal).getLast().middle().x(), 1e-9);
		assertTrue(line(goal, goal).isEmpty(), "in the goal");
	}

	@Test
	void itGoesOnToAGoalFarAwayWithoutFading() {
		List<Slice> line = line(at(60, 64, 0), toTheEast(61));
		assertEquals(60, line.getLast().middle().x(), 1e-9);
		for (Slice slice : line) if (slice.middle().x() > 1.5) assertEquals(1, slice.strength(), 1e-9);
		assertTrue(line.size() < 100, "with few pieces where it goes straight on: " + line.size());
	}

	@Test
	void farAwayItFacesThePlayerAndIsWider() {
		Spot[] around = new Spot[60];
		for (int i = 0; i < around.length; i++) around[i] = i < 40 ? at(i, 64, 0) : at(39, 64, i - 39);
		Vector eyes = new Vector(0.5, 66, 0.5);
		List<Slice> line = Trail.of(way(FAR, List.of(around)), new Vector(0.5, 64, 0.5), eyes);
		expectSide(0, 0, Trail.HALF_WIDTH, at(line, 2));
		Slice last = line.getLast();
		Vector toEyes = eyes.minus(last.middle());
		assertEquals(0, last.side().dot(toEyes), 1e-9, "at right angles to where the player looks");
		assertEquals(0, last.side().z(), 1e-9, "and to where the line goes");
		assertEquals(toEyes.length() * Trail.HALF_LEAST_WIDTH, last.side().length(), 1e-9);
		assertTrue(last.side().length() > Trail.HALF_WIDTH);
	}

	/** Up from below the eyes to above them, where the side that faces them turns the other way round. */
	@Test
	void itDoesNotTwistWhereItRisesOverTheEyes() {
		Spot[] stairs = new Spot[30];
		for (int i = 0; i < stairs.length; i++) stairs[i] = i < 10 ? at(i, 64, 0) : at(10, 64 + (i - 10) / 2, i - 10);
		List<Slice> line = line(FAR, stairs);
		for (int i = 1; i < line.size(); i++) {
			assertTrue(line.get(i).side().dot(line.get(i - 1).side()) > 0, "between " + line.get(i - 1) + " and " + line.get(i));
		}
	}

	@Test
	void nothingJumpsWhenThePlayerGetsToTheNextStep() {
		List<Spot> steps = List.of(toTheEast(12));
		for (double x : new double[]{1.3, 1.5}) {
			List<Slice> before = Trail.of(way(FAR, steps), new Vector(x, 64, 0.5), new Vector(x, 65.62, 0.5));
			List<Slice> after = Trail.of(way(FAR, steps.subList(1, steps.size())), new Vector(x, 64, 0.5), new Vector(x, 65.62, 0.5));
			for (double place = 1.5; place <= 3; place += 0.25) {
				assertEquals(strengthAt(before, place), strengthAt(after, place), 1e-9, "at " + place + " for a player at " + x);
			}
			assertEquals(before.getLast(), after.getLast());
		}
	}

	@Test
	void itGoesAroundACornerInACurve() {
		Slice middle = line(FAR, at(0, 64, 0), at(1, 64, 0), at(1, 64, 1)).get(Trail.PIECES);
		assertEquals(1.375, middle.middle().x(), 1e-9, "nearer to the inside of the corner than the middle of the block");
		assertEquals(0.625, middle.middle().z(), 1e-9);
		// Across the line there, too.
		expectSide(-Trail.HALF_WIDTH * Math.sqrt(0.5), 0, Trail.HALF_WIDTH * Math.sqrt(0.5), middle);
	}

	@Test
	void itRisesBeforeAHigherStepAndSinksAfterIt() {
		List<Slice> up = line(FAR, at(0, 64, 0), at(1, 64, 0), at(2, 65, 0));
		assertEquals(FLOOR, heightAt(up, 1.25), 1e-9, "far from the edge");
		assertTrue(heightAt(up, 1.75) > FLOOR && heightAt(up, 1.75) < FLOOR + 1, "on the way up");
		assertEquals(FLOOR + 1, heightAt(up, 2), 1e-9, "at the edge");
		assertEquals(FLOOR + 1, up.getLast().middle().y(), 1e-9, "on the higher step");
		List<Slice> down = line(FAR, at(0, 65, 0), at(1, 64, 0), at(2, 64, 0));
		assertEquals(FLOOR + 1, heightAt(down, 1), 1e-9, "at the edge");
		assertTrue(heightAt(down, 1.25) > FLOOR && heightAt(down, 1.25) < FLOOR + 1, "on the way down");
		assertEquals(FLOOR, heightAt(down, 1.75), 1e-9, "on the lower step");
	}

	@Test
	void straightUpItStaysAsWide() {
		List<Slice> ladder = line(FAR, at(0, 64, 0), at(1, 64, 0), at(1, 65, 0), at(1, 66, 0));
		expectSide(0, 0, Trail.HALF_WIDTH, ladder.getLast());
		assertEquals(FLOOR + 2, ladder.getLast().middle().y(), 1e-9);
		// Also from its foot.
		expectSide(Trail.HALF_WIDTH, 0, 0, line(FAR, at(1, 64, 0), at(1, 65, 0)).getLast());
	}

	@Test
	void aRoadCanBeginWithTheSamePlaceTwice() {
		List<Slice> line = line(FAR, at(0, 64, 0), at(0, 64, 0), at(1, 64, 0));
		assertEquals(1.5, line.getLast().middle().x(), 1e-9);
		assertEquals(1, line.getLast().strength(), 1e-9);
	}

	/** For a player who stands at the first of these steps, with their eyes as high above it as in vanilla. */
	private static List<Slice> line(Spot goal, Spot... ahead) {
		Spot first = ahead[0];
		return Trail.of(way(goal, List.of(ahead)), new Vector(first.x(), first.y(), first.z()), new Vector(first.x(), first.y() + 1.62, first.z()));
	}

	/** The same for one who sprints to the step with this index. */
	private static List<Slice> sprinted(int to, Spot... ahead) {
		return Trail.of(new Way(List.of(ahead), FAR, 0, 100, to), new Vector(0.5, 64, 0.5), new Vector(0.5, 65.62, 0.5));
	}

	private static Spot[] toTheEast(int count) {
		Spot[] steps = new Spot[count];
		for (int x = 0; x < count; x++) steps[x] = at(x, 64, 0);
		return steps;
	}

	private static void expectSide(double x, double y, double z, Slice slice) {
		assertEquals(x, slice.side().x(), 1e-9);
		assertEquals(y, slice.side().y(), 1e-9);
		assertEquals(z, slice.side().z(), 1e-9);
	}

	/** Of a line toward the east. */
	private static double strengthAt(List<Slice> line, double x) {
		return at(line, x).strength();
	}

	private static double sprintAt(List<Slice> line, double x) {
		return at(line, x).sprint();
	}

	private static double heightAt(List<Slice> line, double x) {
		return at(line, x).middle().y();
	}

	private static Slice at(List<Slice> line, double x) {
		return line.stream().filter(slice -> Math.abs(slice.middle().x() - x) < 1e-9).findFirst().orElseThrow();
	}

	private static Way way(Spot goal, List<Spot> ahead) {
		return new Way(ahead, goal, 0, 100);
	}

	/** The middle of the block. */
	private static Spot at(int x, double y, int z) {
		return new Spot(x + 0.5, y, z + 0.5);
	}
}
