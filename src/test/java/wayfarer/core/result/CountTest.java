package wayfarer.core.result;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CountTest {
	@Test
	void anyNumberFromOneToTheMostIsFine() {
		assertNull(Count.refusal("count", 1, 64));
		assertNull(Count.refusal("count", 64, 64));
	}

	@Test
	void nothingHasToBeSaid() {
		assertNull(Count.refusal("count", null, 64));
		assertNull(Count.refusal("count", null));
	}

	@Test
	void anyOtherIsRefusedWithTheRange() {
		assertEquals("ERR INVALID_ARGUMENT | count must be from 1 to 64", Count.refusal("count", 0, 64).text());
		assertEquals("ERR INVALID_ARGUMENT | option must be from 1 to 3", Count.refusal("option", 4, 3).text());
	}

	@Test
	void withoutAMostOnlyLessThanOneIsRefused() {
		assertNull(Count.refusal("count", 1));
		assertNull(Count.refusal("count", Integer.MAX_VALUE));
		assertEquals("ERR INVALID_ARGUMENT | page must be at least 1", Count.refusal("page", 0).text());
	}
}
