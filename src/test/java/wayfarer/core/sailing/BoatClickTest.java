package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.sailing.BoatClick.State;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BoatClickTest {
	private final BoatClick click = new BoatClick();

	private void assertTicks(State expected, int ticks, boolean clicked) {
		for (int i = 0; i < ticks; i++) assertEquals(expected, click.tick(clicked, false), "after " + i + " ticks");
	}

	@Test
	void clicksOnceAndWaitsForWhatComesOfIt() {
		assertTicks(State.CLICKING, 5, false);
		assertTicks(State.WAITING, 1, true);
		assertTicks(State.WAITING, 50, false);
		assertEquals(State.DONE, click.tick(false, true));
	}

	/** Derived: 3 seconds. */
	@Test
	void givesUpWhenItCannotClick() {
		assertTicks(State.CLICKING, 59, false);
		assertTicks(State.BLOCKED, 1, false);
	}

	/** Derived: 5 seconds. */
	@Test
	void givesUpWhenNothingComesOfIt() {
		assertTicks(State.CLICKING, 50, false);
		assertTicks(State.WAITING, 99, true);
		assertTicks(State.NOTHING, 1, false);
	}
}
