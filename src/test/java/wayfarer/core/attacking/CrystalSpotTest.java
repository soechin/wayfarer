package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrystalSpotTest {
	/** On pillars that begin at 64 and are 10 blocks high. */
	private static final Pos CRYSTAL = new Pos(0, 75, 0);

	/** As in vanilla ({@code EndSpikeFeature.placeSpike}): so large, with a floor around it, and bedrock below the crystal. */
	private static TestGrid pillar(int radius) {
		TestGrid grid = TestGrid.flat(-10, 10, 63);
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				if (x * x + z * z <= radius * radius + 1) grid.column(x, 64, z, 10);
			}
		}
		return grid.set(0, 74, 0, Cell.SOLID);
	}

	/** To the east. */
	private static CrystalSpot east(TestGrid grid) {
		return CrystalSpot.around(grid, CRYSTAL).stream().filter(spot -> spot.stand().x() > 0).findFirst().orElseThrow();
	}

	@Test
	void besideASmallPillarThePlayerGetsStraightUpToWhereTheyHitIt() {
		CrystalSpot spot = east(pillar(2));
		assertEquals(new CrystalSpot(CRYSTAL, new Pos(3, 75, 0), new Pos(3, 64, 0), new Pos(3, 75, 0)), spot);
		assertEquals(new Pos(2, 75, 0), spot.cover());
		assertEquals(new Pos(3, 74, 0), spot.near());
		assertEquals(11, spot.height());
	}

	@Test
	void besideALargerOneTheyStepOntoIt() {
		assertEquals(new CrystalSpot(CRYSTAL, new Pos(3, 75, 0), new Pos(4, 64, 0), new Pos(4, 74, 0)), east(pillar(3)));
		CrystalSpot largest = east(pillar(5));
		assertEquals(new Pos(6, 64, 0), largest.foot());
		assertEquals(new Pos(6, 74, 0), largest.top());
		assertEquals(11, largest.height(), "10 beside the pillar, and one on it");
	}

	@Test
	void thereIsOneToEachSide() {
		assertEquals(List.of(new Pos(0, 75, -3), new Pos(3, 75, 0), new Pos(0, 75, 3), new Pos(-3, 75, 0)),
			CrystalSpot.around(pillar(2), CRYSTAL).stream().map(CrystalSpot::stand).toList());
	}

	@Test
	void whoeverIsOnThePillarNeedsOneBlockUnderTheirFeet() {
		CrystalSpot spot = east(pillar(4)).onTop();
		assertEquals(new CrystalSpot(CRYSTAL, new Pos(3, 75, 0), new Pos(3, 74, 0), new Pos(3, 74, 0)), spot);
		assertEquals(1, spot.height());
	}

	@Test
	void theFootIsOnWhateverIsBelow() {
		TestGrid grid = pillar(2).column(3, 64, 0, 4);
		assertEquals(new Pos(3, 68, 0), east(grid).foot());
		assertEquals(7, east(grid).height());
	}

	@Test
	void sidesWithoutRoomOrAFloorAreLeftOut() {
		assertEquals(3, CrystalSpot.around(pillar(2).set(3, 76, 0, Cell.SOLID), CRYSTAL).size(), "something above where they stand");
		assertEquals(3, CrystalSpot.around(pillar(3).set(4, 75, 0, Cell.SOLID), CRYSTAL).size(), "something above the way up");
		assertEquals(3, CrystalSpot.around(pillar(2).set(3, 63, 0, Cell.HARMFUL), CRYSTAL).size(), "nothing to stand on");
		assertEquals(3, CrystalSpot.around(pillar(2).set(3, 63, 0, Cell.OPEN), CRYSTAL).size(), "no floor at all");
	}

	@Test
	void aCrystalOnSomethingElseHasNone() {
		assertEquals(List.of(), CrystalSpot.around(TestGrid.flat(-10, 10, 63), CRYSTAL), "nothing that the cover could lie on");
		assertEquals(List.of(), CrystalSpot.around(TestGrid.flat(-10, 10, 73), CRYSTAL), "no edge to come up over");
	}

	@Test
	void whatHidesThePlayerIsPlacedOnAnotherBlock() {
		TestGrid grid = pillar(2);
		CrystalSpot spot = east(grid);
		assertEquals(List.of(), spot.toDig(grid));
		assertEquals(List.of(new Pos(2, 74, 0), new Pos(2, 75, 0)), spot.toPlace(grid));
		assertEquals(List.of(new Pos(2, 75, 0)), spot.toPlace(grid.set(2, 74, 0, Cell.SOLID)));
		grid.set(2, 75, 0, Cell.SOLID);
		assertEquals(List.of(), spot.toPlace(grid));
		assertEquals(List.of(), spot.toDig(grid));
	}

	/** Iron bars are no whole blocks. */
	@Test
	void theCageIsOpenedWhereThePlayerLooksThrough() {
		TestGrid grid = pillar(2);
		for (int y = 74; y <= 77; y++) grid.set(2, y, 0, Cell.AVOID);
		CrystalSpot spot = east(grid);
		assertEquals(List.of(new Pos(2, 76, 0), new Pos(2, 75, 0)), spot.toDig(grid));
		assertEquals(List.of(new Pos(2, 75, 0)), spot.toPlace(grid), "it lies on the bars below");
	}

	@Test
	void theWayUpIsAboveItsFoot() {
		CrystalSpot spot = east(pillar(2));
		assertTrue(spot.isOnTheWay(new Pos(3, 64, 0)));
		assertTrue(spot.isOnTheWay(new Pos(3, 75, 0)));
		assertFalse(spot.isOnTheWay(new Pos(3, 63, 0)));
		assertFalse(spot.isOnTheWay(new Pos(3, 76, 0)));
		assertFalse(spot.isOnTheWay(new Pos(4, 70, 0)));
	}
}
