package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartTest {
	private static final Pos PLACE = new Pos(5, 64, -3);
	private static final int LOWEST = 59;

	@Test
	void theShellComesFirstThenWhatIsInsideThenTheDoors() {
		assertEquals(Part.INSIDE, Part.SHELL.next());
		assertEquals(Part.DOORS, Part.INSIDE.next());
		assertNull(Part.DOORS.next());
	}

	@Test
	void eachBlockBelongsToOnePart() {
		Pos wall = PLACE, chest = PLACE.offset(1, 0, 0), door = PLACE.offset(2, 0, 0), gate = PLACE.offset(3, 0, 0);
		assertEquals(Map.of(wall, Part.SHELL, chest, Part.INSIDE, door, Part.DOORS, gate, Part.DOORS),
			Part.of(List.of(wall, chest, door, gate), Set.of(door, gate)::contains, Set.of(chest, gate)::contains, pos -> pos.y() < PLACE.y()));
	}

	@Test
	void whatHangsFromALaterPartAloneComesWithIt() {
		Pos chest = PLACE, slab = PLACE.up(1), post = PLACE.up(2), door = PLACE.offset(3, 0, 0), lintel = door.up(1);
		List<Pos> places = List.of(chest, slab, post, door, lintel);
		assertEquals(Map.of(chest, Part.INSIDE, slab, Part.INSIDE, post, Part.INSIDE, door, Part.DOORS, lintel, Part.DOORS),
			Part.of(places, door::equals, chest::equals, pos -> pos.y() < PLACE.y()));
		assertEquals(Map.of(chest, Part.INSIDE, slab, Part.SHELL, post, Part.SHELL, door, Part.DOORS, lintel, Part.SHELL),
			Part.of(places, door::equals, chest::equals, pos -> pos.y() < PLACE.y() || pos.x() == PLACE.x() - 1 || pos.equals(lintel.up(1))), "but not what a wall holds, too");
	}

	@Test
	void whatNothingHoldsStaysWhereItIs() {
		Pos floats = PLACE.up(5);
		assertEquals(Map.of(PLACE, Part.INSIDE, floats, Part.SHELL), Part.of(List.of(PLACE, floats), _ -> false, PLACE::equals, pos -> pos.y() < PLACE.y()));
	}

	@Test
	void aRowOfAWallWaitsForTheOneBelowIt() {
		Pos below = PLACE.down(1);
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				Pos missing = PLACE.offset(x, -1, z);
				assertEquals(Math.abs(x) + Math.abs(z) < 2, Part.waits(PLACE, LOWEST, below::equals, missing::equals, _ -> true), missing.toString());
			}
		}
		assertFalse(Part.waits(PLACE, LOWEST, below::equals, PLACE.offset(1, 0, 0)::equals, _ -> true), "one in the same row");
	}

	@Test
	void aWallIsPlacedFromTheTopWhereNobodyGetsAtItsFoot() {
		Pos below = PLACE.down(1), beside = below.offset(1, 0, 0);
		assertFalse(Part.waits(PLACE, LOWEST, below::equals, Set.of(below, beside)::contains, _ -> false));
		assertTrue(Part.waits(PLACE, LOWEST, below::equals, Set.of(below, beside)::contains, beside::equals), "one beside it is in reach");
	}

	@Test
	void aBlockOverNothingWaitsForAllAroundItOneLayerBelow() {
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				Pos missing = PLACE.offset(x, -1, z);
				assertEquals(Math.abs(x) < 2 && Math.abs(z) < 2, Part.waits(PLACE, LOWEST, _ -> false, missing::equals, _ -> true), missing.toString());
			}
		}
		assertFalse(Part.waits(PLACE, LOWEST, _ -> false, PLACE.offset(1, 0, 0)::equals, _ -> true), "one in the same layer");
	}

	@Test
	void aCeilingWaitsForTheFloorUnderIt() {
		Pos floor = PLACE.down(PLACE.y() - LOWEST), table = PLACE.down(2);
		assertTrue(Part.waits(PLACE, LOWEST, floor::equals, floor::equals, _ -> false), "also when nobody gets at it yet");
		assertFalse(Part.waits(PLACE, LOWEST, floor::equals, _ -> false, _ -> true), "it is there");
		assertFalse(Part.waits(PLACE, LOWEST, Set.of(floor, table)::contains, floor::equals, _ -> true), "something else is right under the ceiling");
		assertFalse(Part.waits(PLACE, LOWEST + 1, floor::equals, floor::equals, _ -> true), "it is no part of the building");
	}
}
