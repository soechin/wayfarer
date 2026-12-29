package wayfarer.core.shooting;

import org.junit.jupiter.api.Test;
import wayfarer.core.shooting.Motion.Point;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MotionTest {
	private final Motion motion = new Motion();

	/** The client shows it 0, 1 or 2 ticks late, by turns. */
	@Test
	void isEvenAlthoughTheClientShowsItInJumps() {
		for (int tick = 0; tick < 12; tick++) {
			int told = tick / Motion.EVERY * Motion.EVERY;
			motion.add(0.2 * told, 5 - 0.1 * told, 0.3 * told);
			if (tick < Motion.EVERY) continue;
			int then = tick - Motion.AGE;
			expect(0.2, -0.1, 0.3, motion.drift());
			// By then it has not always been told where it is now, but as often one tick more as one less.
			if (tick % Motion.EVERY == 2) expect(0.2 * (then - 1), 5 - 0.1 * (then - 1), 0.3 * (then - 1), motion.place());
		}
	}

	@Test
	void standsStillAsLongAsNothingElseIsKnown() {
		motion.add(1, 2, 3);
		expect(1, 2, 3, motion.place());
		motion.add(4, 2, 3);
		expect(0, 0, 0, motion.drift());
		expect(2.5, 2, 3, motion.place());
	}

	private static void expect(double x, double y, double z, Point actual) {
		assertEquals(x, actual.x(), 1e-9);
		assertEquals(y, actual.y(), 1e-9);
		assertEquals(z, actual.z(), 1e-9);
	}
}
