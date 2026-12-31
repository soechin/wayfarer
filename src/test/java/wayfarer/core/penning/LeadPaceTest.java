package wayfarer.core.penning;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.penning.LeadPace.State;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LeadPaceTest {
	private static final double TAUT = 6;

	private final LeadPace pace = new LeadPace();

	/** The state after so many ticks at that distance. */
	private State after(int ticks, double distance) {
		State state = null;
		for (int i = 0; i < ticks; i++) state = pace.tick(distance, TAUT);
		return state;
	}

	@Test
	void goesOnWhileTheLeadIsSlack() {
		assertEquals(State.WALK, after(1000, TAUT));
	}

	@Test
	void waitsForOneThatFallsBehind() {
		assertEquals(State.WAIT, after(1, 6.1));
		assertEquals(State.WALK, after(1, 5.9));
	}

	@Test
	void waitsForASlowOneAsLongAsItComes() {
		for (double distance = 30; distance > TAUT; distance -= 0.5) assertEquals(State.WAIT, after(WaitLimits.BLOCKED, distance));
	}

	@Test
	void goesBackToOneThatDoesNotCome() {
		assertEquals(State.WAIT, after(1 + WaitLimits.BLOCKED, 7));
		assertEquals(State.FETCH, after(1, 6.6), "hardly nearer");
		assertEquals(State.FETCH, after(1, 3.1), "not back at it yet");
		assertEquals(State.WALK, after(1, 3));
	}

	@Test
	void givesUpOneThatNeverComes() {
		for (int i = 0; i < LeadPace.MOST_FETCHES; i++) {
			assertEquals(State.FETCH, after(2 + WaitLimits.BLOCKED, 7));
			assertEquals(State.WALK, after(1, 2));
		}
		assertEquals(State.GIVE_UP, after(2 + WaitLimits.BLOCKED, 7));
		assertEquals(State.GIVE_UP, after(1, 2));
	}

	@Test
	void givesUpOneThatTheyDoNotGetBackTo() {
		assertEquals(State.WAIT, after(1, 7));
		for (int i = 0; i < LeadPace.MOST_FETCHES; i++) {
			assertEquals(State.FETCH, after(1 + WaitLimits.BLOCKED, 7));
			assertEquals(State.FETCH, after(LeadPace.LONGEST_FETCH, 7));
			assertEquals(State.WAIT, after(1, 7), "that takes too long");
		}
		assertEquals(State.GIVE_UP, after(1 + WaitLimits.BLOCKED, 7));
	}

	@Test
	void givesUpOneToWhichThereIsNoWay() {
		assertEquals(State.WAIT, after(1, 7));
		for (int i = 0; i < LeadPace.MOST_FETCHES; i++) {
			assertEquals(State.FETCH, after(1 + WaitLimits.BLOCKED, 7));
			pace.noWay();
			assertEquals(State.WAIT, after(1, 7), "it may still come");
		}
		assertEquals(State.GIVE_UP, after(1 + WaitLimits.BLOCKED, 7));
	}
}
