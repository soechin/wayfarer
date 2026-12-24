package wayfarer.core.marks;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Way;
import wayfarer.core.nav.Way.Spot;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrailTest {
	private static final double FLOOR = 64 + Trail.ABOVE_FLOOR;
	private static final Spot FAR = new Spot(99.5, 64, 0.5);

	@Test
	void threeLightsForEachStepAfterTheOneReachedLast() {
		List<Mote> motes = Trail.of(way(FAR, at(0, 64, 0), at(1, 64, 0), at(2, 64, 0)));
		assertEquals(2 * Trail.MOTES_PER_STEP, motes.size());
		for (Mote mote : motes) {
			assertTrue(mote.x() > 1, "none in the block that the player is in: " + mote);
			assertEquals(0.5, mote.z(), 1e-9);
			assertEquals(FLOOR, mote.y(), 1e-9);
		}
	}

	@Test
	void noLightsAtTheGoal() {
		Spot goal = at(2, 64, 0);
		List<Mote> motes = Trail.of(way(goal, at(0, 64, 0), at(1, 64, 0), goal));
		assertEquals(Trail.MOTES_PER_STEP, motes.size());
		for (Mote mote : motes) assertTrue(mote.x() < 2, "outside the block of the goal: " + mote);
		assertTrue(Trail.of(way(goal, goal)).isEmpty(), "in the goal");
	}

	@Test
	void theyGoAroundACornerInACurve() {
		List<Mote> motes = Trail.of(way(FAR, at(0, 64, 0), at(1, 64, 0), at(1, 64, 1)));
		Mote middle = motes.get(1);
		assertEquals(1.375, middle.x(), 1e-9, "nearer to the inside of the corner than the middle of the block");
		assertEquals(0.625, middle.z(), 1e-9);
	}

	@Test
	void theyRiseBeforeAHigherStepAndSinkAfterIt() {
		List<Mote> up = Trail.of(way(FAR, at(0, 64, 0), at(1, 64, 0), at(2, 65, 0)));
		assertEquals(FLOOR, up.get(0).y(), 1e-9, "far from the edge");
		assertTrue(up.get(1).y() > FLOOR && up.get(1).y() < up.get(2).y() && up.get(2).y() < FLOOR + 1, "on the way up");
		assertEquals(FLOOR + 1, up.get(3).y(), 1e-9, "on the higher step");
		List<Mote> down = Trail.of(way(FAR, at(0, 65, 0), at(1, 64, 0), at(2, 64, 0)));
		assertTrue(down.get(0).y() < FLOOR + 1 && down.get(0).y() > down.get(1).y() && down.get(1).y() > FLOOR, "on the way down");
		assertEquals(FLOOR, down.get(2).y(), 1e-9, "on the lower step");
	}

	@Test
	void theLastOnesAreSmallerUnlessTheyEndAtTheGoal() {
		Spot[] steps = new Spot[Trail.STEPS + 1];
		for (int x = 0; x < steps.length; x++) steps[x] = at(x, 64, 0);
		assertSizes(new double[]{1, 1, 1, 1, 1, 1, 1, 0.75, 0.5, 0.25}, Trail.of(way(FAR, steps)));
		assertSizes(new double[]{1, 1, 1, 1, 1, 1, 1, 1, 1}, Trail.of(way(steps[Trail.STEPS], steps)));
	}

	/** @param expected the sizes of the large lights in the middle of each step, as a part of the first one */
	private static void assertSizes(double[] expected, List<Mote> motes) {
		double[] sizes = new double[motes.size() / Trail.MOTES_PER_STEP];
		for (int step = 0; step < sizes.length; step++) {
			int middle = step * Trail.MOTES_PER_STEP + 1;
			sizes[step] = motes.get(middle).size() / motes.get(1).size();
			assertTrue(motes.get(middle - 1).size() < motes.get(middle).size() && motes.get(middle + 1).size() < motes.get(middle).size());
		}
		assertArrayEquals(expected, sizes, 1e-9);
	}

	private static Way way(Spot goal, Spot... ahead) {
		return new Way(List.of(ahead), goal, 0, 100);
	}

	/** The middle of the block. */
	private static Spot at(int x, double y, int z) {
		return new Spot(x + 0.5, y, z + 0.5);
	}
}
