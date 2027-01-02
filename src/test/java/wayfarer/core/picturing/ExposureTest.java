package wayfarer.core.picturing;

import org.junit.jupiter.api.Test;
import wayfarer.core.picturing.Exposure.Frame;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExposureTest {
	private static final long BEGINS = 1_000_000;

	private final Exposure exposure = new Exposure();

	@Test
	void waitsUntilEverythingHasBeenDrawnForAMoment() {
		frame(Frame.WAIT, 0, false);
		frame(Frame.WAIT, 900, true);
		frame(Frame.WAIT, 1149, true);
		frame(Frame.COMPLETE, 1150, true);
	}

	@Test
	void startsAnewWhenMoreIsFound() {
		frame(Frame.WAIT, 0, true);
		frame(Frame.WAIT, 200, false);
		frame(Frame.WAIT, 300, true);
		frame(Frame.WAIT, 549, true);
		frame(Frame.COMPLETE, 550, true);
	}

	@Test
	void afterAWhileItIsTakenAnyway() {
		frame(Frame.WAIT, 0, false);
		frame(Frame.WAIT, 4999, false);
		frame(Frame.INCOMPLETE, 5000, false);
	}

	@Test
	void whatHasOnlyJustBeenDrawnThenIsNotSureToBeAll() {
		frame(Frame.WAIT, 0, false);
		frame(Frame.WAIT, 4900, true);
		frame(Frame.INCOMPLETE, 5000, true);
	}

	private void frame(Frame expected, long after, boolean drawn) {
		assertEquals(expected, exposure.frame(BEGINS + after, drawn));
	}
}
