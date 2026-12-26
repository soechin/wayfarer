package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LevelAreaTest {
	private static final LevelArea AREA = LevelArea.of(18, 0, 10, -8, 63, 3);

	@Test
	void bothCornersBelongToItAndTheFloorDoesNotCountAsHeight() {
		assertEquals(new Box(10, 63, -8, 18, 63, 0), AREA.floor());
		assertEquals(new Box(10, 64, -8, 18, 66, 0), AREA.free());
		assertEquals(new Box(10, 63, -8, 18, 66, 0), AREA.all());
	}

	@Test
	void whatIsAboveTheFloorGetsFree() {
		for (Pos inside : new Pos[] {new Pos(10, 64, -8), new Pos(18, 66, 0), new Pos(14, 65, -4)}) assertTrue(AREA.frees(inside), inside.toString());
		for (Pos outside : new Pos[] {new Pos(9, 65, -4), new Pos(19, 65, -4), new Pos(14, 63, -4), new Pos(14, 67, -4), new Pos(14, 65, -9), new Pos(14, 65, 1)}) {
			assertFalse(AREA.frees(outside), outside.toString());
		}
	}

	@Test
	void anAreaThatIsTooLongIsRefused() {
		assertNull(LevelArea.refusal(0, 0, 31, -31, 32));
		assertEquals("ERR INVALID_ARGUMENT | the area is 33 by 1 blocks, and at most 32 by 32 are allowed | hint=call level_ground once for each part of the area",
			LevelArea.refusal(0, 0, -32, 0, 3).text());
		assertEquals("ERR INVALID_ARGUMENT | the area is 1 by 33 blocks, and at most 32 by 32 are allowed | hint=call level_ground once for each part of the area",
			LevelArea.refusal(5, 40, 5, 8, 3).text());
		assertTrue(LevelArea.refusal(Integer.MIN_VALUE, 0, Integer.MAX_VALUE, 0, 3).text().contains("4294967296 by 1"));
	}

	@Test
	void aHeightOfNothingOrTooMuchIsRefused() {
		assertNull(LevelArea.refusal(0, 0, 0, 0, 1));
		assertEquals("ERR INVALID_ARGUMENT | height=0, and it can be from 1 to 32 | hint=write how many blocks from the floor up are to be free, such as 3 for a room",
			LevelArea.refusal(0, 0, 0, 0, 0).text());
		assertEquals("ERR INVALID_ARGUMENT | height=33, and it can be from 1 to 32 | hint=begin with the highest 32 blocks: call level_ground with a higher floor_y first,"
			+ " then again for what is below", LevelArea.refusal(0, 0, 0, 0, 33).text());
	}

	@Test
	void moreThanTheLimitCannotBeLeft() {
		assertNull(LevelArea.tooMuch(4000));
		assertEquals("ERR INVALID_ARGUMENT | there are 4001 blocks to dig and to place, and at most 4000 are allowed in one area | hint=call level_ground once for each"
			+ " part of the area", LevelArea.tooMuch(4001).text());
	}
}
