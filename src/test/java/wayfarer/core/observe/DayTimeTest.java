package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DayTimeTest {
	private static void checkStart(DayTime before, DayTime time) {
		assertEquals(before, DayTime.at(time.start() - 1));
		assertEquals(time, DayTime.at(time.start()));
	}

	@Test
	void eachPartFollowsTheOneBefore() {
		checkStart(DayTime.DAY, DayTime.DUSK);
		checkStart(DayTime.DUSK, DayTime.NIGHT);
		checkStart(DayTime.NIGHT, DayTime.DAWN);
		checkStart(DayTime.DAWN, DayTime.DAY);
	}

	@Test
	void aNewDayGoesOnWithDay() {
		assertEquals(DayTime.DAY, DayTime.at(23999));
		assertEquals(DayTime.DAY, DayTime.at(24000));
	}

	@Test
	void laterDaysAreLikeTheFirst() {
		assertEquals(DayTime.DUSK, DayTime.at(3 * 24000 + DayTime.DUSK.start()));
	}

	@Test
	void countsTheDaysThatAreOver() {
		assertEquals(0, DayTime.daysOver(23999));
		assertEquals(1, DayTime.daysOver(24000));
	}

	@Test
	void isWrittenInSmallLetters() {
		assertEquals("dusk", DayTime.DUSK.toString());
	}
}
