package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CorridorTest {
	private static final Pos FROM = new Pos(0, 5, 0);

	@Test
	void followsTheStraightLineOneBlockToASideAtATime() {
		assertEquals(List.of("0,0", "1,0", "1,1", "2,1", "2,2", "3,2"), columns(new Corridor(FROM, new Pos(3, 9, 2), 99, 0)));
		assertEquals(List.of("-3,-2", "-2,-2", "-2,-1", "-1,-1", "-1,0", "0,0"), columns(new Corridor(FROM, new Pos(-3, 9, -2), 99, 0)));
	}

	@Test
	void isAsWideAsItsRadiusOnEachSide() {
		Corridor corridor = new Corridor(FROM, new Pos(3, 5, 0), 99, 4);
		for (Pos in : List.of(new Pos(-4, 0, -4), new Pos(7, 9, 4))) assertTrue(corridor.contains(in), "contains " + in);
		for (Pos out : List.of(new Pos(-5, 5, 0), new Pos(8, 5, 0), new Pos(0, 5, 5), new Pos(0, 5, -5))) {
			assertFalse(corridor.contains(out), "contains " + out);
		}
	}

	@Test
	void endsAfterItsLength() {
		assertEquals(List.of("0,0", "1,0", "2,0"), columns(new Corridor(FROM, new Pos(5, 5, 0), 2, 0)));
	}

	@Test
	void leadsFromOneEndOfTheWorldToTheOther() {
		int edge = 30_000_000;
		Corridor corridor = new Corridor(new Pos(-edge, 5, -edge), new Pos(edge, 5, edge), 40, 0);
		assertTrue(corridor.contains(new Pos(20 - edge, 5, 20 - edge)));
	}

	/** Its columns near the origin, from west to east and from north to south. */
	private static List<String> columns(Corridor corridor) {
		List<String> columns = new ArrayList<>();
		for (int x = -9; x <= 9; x++) {
			for (int z = -9; z <= 9; z++) {
				if (corridor.contains(new Pos(x, 0, z))) columns.add(x + "," + z);
			}
		}
		return columns;
	}
}
