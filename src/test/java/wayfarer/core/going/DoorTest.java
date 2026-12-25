package wayfarer.core.going;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DoorTest {
	private static final Door DOOR = DoorScene.door(0, 0);
	private static final Pos IN = DOOR.pos();
	private static final Pos NORTH = IN.offset(0, 0, -1);
	private static final Pos SOUTH = IN.offset(0, 0, 1);
	private static final Pos WEST = IN.offset(-1, 0, 0);
	private static final Pos EAST = IN.offset(1, 0, 0);

	@Test
	void itHasTwoHalves() {
		assertTrue(DOOR.has(IN));
		assertTrue(DOOR.has(IN.up(1)));
		assertFalse(DOOR.has(IN.up(2)));
		assertFalse(DOOR.has(IN.down(1)));
	}

	@Test
	void theLeafIsInTheWayOnItsSideInBothDirections() {
		assertTrue(DOOR.bars(IN, NORTH, SOUTH));
		assertTrue(DOOR.bars(IN, SOUTH, NORTH));
		assertFalse(DOOR.bars(IN, WEST, SOUTH), "past it");
		assertTrue(DOOR.barsWhenOpen(IN, NORTH, WEST));
		assertTrue(DOOR.barsWhenOpen(IN, WEST, SOUTH));
		assertFalse(DOOR.barsWhenOpen(IN, NORTH, EAST));
	}

	@Test
	void whoSetsOutInTheDoorwayComesFromNoSide() {
		assertTrue(DOOR.bars(IN, null, NORTH));
		assertFalse(DOOR.bars(IN, null, SOUTH));
	}

	@Test
	void aPressurePlateOpensItOnlyForWhoStandsOnIt() {
		Door iron = DoorScene.iron(0, 0, NORTH);
		assertTrue(iron.opensByItself(NORTH));
		assertTrue(iron.opensFrom(NORTH));
		assertFalse(iron.opensFrom(SOUTH), "behind it");
		assertFalse(iron.opensFrom(null), "in the doorway");
		assertFalse(DOOR.opensByItself(NORTH));
		assertTrue(DOOR.opensFrom(NORTH), "with a click");
		assertTrue(DOOR.opensFrom(null), "with a click from the doorway");
	}

	@Test
	void theWalkBreaksNothingThatHoldsOnToADoor() {
		assertNull(DOOR.refusal(null));
		assertEquals("ERR NOT_ALLOWED | wall_torch at 0,2,-1 would come off or down with it; switch_block opens it all the same | hint="
			+ ErrorCode.NOT_ALLOWED.hint(), DOOR.refusal("wall_torch at 0,2,-1").text());
		assertEquals("wall_torch at 0,2,-1 would come off or down with it", DoorScene.iron(0, 0).refusal("wall_torch at 0,2,-1").reason(), "no click opens it");
	}

	@Test
	void aClosedDoorIsNoTarget() {
		assertEquals("ERR NO_PATH | 0,1,0 is not a place to stand, because the oak_door there is closed | hint=pick a place in front of the door or behind it",
			DOOR.noTarget("0,1,0").text());
	}
}
