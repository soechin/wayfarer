package wayfarer.core.farming;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FieldAreaTest {
	@Test
	void theCropsStandOnTopOfTheGroundBetweenTheCorners() {
		FieldArea area = FieldArea.of(8, -3, 0, 5, 63);
		assertEquals(new Box(0, 63, -3, 8, 63, 5), area.ground());
		assertEquals(new Box(0, 64, -3, 8, 64, 5), area.crops());
	}

	@Test
	void whoStandsInTheRowAroundTheAreaIsStillBesideIt() {
		FieldArea area = FieldArea.of(0, 0, 8, 4, 63);
		for (Pos beside : List.of(new Pos(4, 63, 2), new Pos(-1, 64, -1), new Pos(9, 64, 5))) assertTrue(area.isBeside(beside), beside.toString());
		for (Pos far : List.of(new Pos(-2, 63, 2), new Pos(10, 63, 2), new Pos(4, 63, -2), new Pos(4, 63, 6))) assertFalse(area.isBeside(far), far.toString());
	}

	@Test
	void aFieldThatIsTooLongIsRefused() {
		assertNull(FieldArea.refusal(0, 0, 31, -31));
		assertEquals("ERR INVALID_ARGUMENT | the area is 33 by 4 blocks, and at most 32 by 32 are allowed | hint=call farm once for each part of the area",
			FieldArea.refusal(0, 0, 32, 3).text());
	}
}
