package wayfarer.core.others;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedtimeTest {
	private final Bedtime bedtime = new Bedtime();

	@Test
	void theFirstToGoToBedIsTold() {
		assertTrue(bedtime.says(3, 1, 2));
		assertEquals("player_to_bed name=Alex sleeping=1 needed=2 hint=\"the night passes as soon as needed= players sleep; to be one of them, call sleep\"",
			bedtime.matter(List.of("Alex")).line());
	}

	@Test
	void whoseNameIsNotKnownIsToldWithoutOne() {
		bedtime.says(3, 2, 3);
		assertEquals("player_to_bed sleeping=2 needed=3", bedtime.matter(List.of()).event());
		assertEquals("player_to_bed name=Alex,Sam sleeping=2 needed=3", bedtime.matter(List.of("Alex", "Sam")).event());
	}

	@Test
	void whoGetsUpAndLiesDownAgainInTheSameNightIsNotToldAgain() {
		bedtime.says(3, 1, 3);
		assertFalse(bedtime.says(3, 0, 3));
		assertFalse(bedtime.says(3, 1, 3));
		assertTrue(bedtime.says(3, 2, 3));
	}

	@Test
	void theNextNightIsToldAgain() {
		bedtime.says(3, 1, 2);
		assertTrue(bedtime.says(4, 1, 2));
	}

	@Test
	void itIsOverWhenAllAreUpOrTheNightHasPassed() {
		assertTrue(bedtime.isOver(3));
		bedtime.says(3, 1, 2);
		assertFalse(bedtime.isOver(3));
		assertTrue(bedtime.isOver(4));
		bedtime.says(3, 0, 2);
		assertTrue(bedtime.isOver(3));
	}
}
