package wayfarer.core.mining;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.nav.TestGrid;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WayInTest {
	private static final Pos START = new Pos(0, 1, 0);

	private static Region region() {
		return Region.around(TestGrid.flat(-20, 20, 0), START, 10_000);
	}

	@Test
	void itBeginsWhereTheRockIsNearestToTheTarget() {
		assertEquals(new Pos(5, 1, 0), WayIn.to(new Pos(12, -6, 0), START, region()));
	}

	@Test
	void itBeginsWhereThePlayerIsWhenAWalkBringsThemNoNearer() {
		assertEquals(START, WayIn.to(new Pos(0, -6, 0), START, region()));
	}

	@Test
	void aLongWalkForOneBlockLessIsNotWorthIt() {
		Region region = new Region(Map.of(START, 0.0, new Pos(1, 1, 0), WayIn.STEP + 1), true);
		assertEquals(START, WayIn.to(new Pos(9, 1, 0), START, region));
		Region shorter = new Region(Map.of(START, 0.0, new Pos(1, 1, 0), WayIn.STEP - 1), true);
		assertEquals(new Pos(1, 1, 0), WayIn.to(new Pos(9, 1, 0), START, shorter));
	}

	@Test
	void whoCanWalkNowhereBeginsWhereTheyAre() {
		assertEquals(START, WayIn.to(new Pos(9, 1, 0), START, new Region(Map.of(), true)));
	}
}
