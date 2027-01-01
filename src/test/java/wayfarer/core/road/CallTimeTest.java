package wayfarer.core.road;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CallTimeTest {
	private final CallTime time = new CallTime(10, 14);

	private void pass(int ticks) {
		for (int i = 0; i < ticks; i++) assertFalse(time.tick());
	}

	@Test
	void nothingIsBegunOnceTheTimeForWorkIsUp() {
		pass(9);
		assertTrue(time.hasTimeFor(0));
		pass(1);
		assertFalse(time.hasTimeFor(0));
	}

	@Test
	void whatWouldTakeLongerThanAllIsNotBegunAndNothingAfterIt() {
		pass(9);
		assertTrue(time.hasTimeFor(5));
		assertFalse(time.hasTimeFor(6));
		assertFalse(time.hasTimeFor(0));
	}

	@Test
	void theLastTickIsTold() {
		assertEquals(0, time.ticks());
		pass(13);
		assertTrue(time.tick());
		assertEquals(14, time.ticks());
	}

	@Test
	void whenSomethingHasHappenedNothingMoreIsBegun() {
		assertFalse(time.windsUp());
		time.windUp();
		assertTrue(time.windsUp());
		assertFalse(time.hasTimeFor(0));
		assertFalse(time.tick());
	}
}
