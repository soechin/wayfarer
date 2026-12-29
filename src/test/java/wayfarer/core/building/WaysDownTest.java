package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WaysDownTest {
	private static final int ROOF = 6;
	/** Beside the roof, and as high as it. */
	private static final List<Pos> PILLAR = pillar(2, 1, ROOF);

	private static List<Pos> pillar(int x, int from, int to) {
		return IntStream.rangeClosed(from, to).mapToObj(y -> new Pos(x, y, 0)).toList();
	}

	/** A roof high above a floor, with these helper blocks. */
	private static TestGrid roof(List<Pos> helpers) {
		TestGrid grid = TestGrid.flat(-8, 8, 0);
		for (int x = -1; x <= 1; x++) grid.set(x, ROOF, 0, Cell.SOLID);
		helpers.forEach(block -> grid.set(block.x(), block.y(), block.z(), Cell.SOLID));
		return grid;
	}

	@Test
	void whoStandsOnAPillarGetsDownOverIt() {
		assertEquals(List.of(PILLAR), WaysDown.pillars(roof(PILLAR), PILLAR, new Pos(2, ROOF + 1, 0)));
	}

	@Test
	void whoIsOnTheRoofGetsDownOverThePillarBesideIt() {
		assertEquals(List.of(PILLAR), WaysDown.pillars(roof(PILLAR), PILLAR, new Pos(-1, ROOF + 1, 0)));
	}

	@Test
	void fromTheGroundNoneIsAWayDown() {
		assertEquals(List.of(), WaysDown.pillars(roof(PILLAR), PILLAR, new Pos(4, 1, 0)));
	}

	@Test
	void whoCouldJumpDownGetsDownOverItAllTheSame() {
		assertEquals(List.of(PILLAR), WaysDown.pillars(roof(PILLAR).withoutFallDamage(), PILLAR, new Pos(-1, ROOF + 1, 0)));
	}

	@Test
	void whoGetsDownAndUpWithoutItNeedsNone() {
		TestGrid grid = roof(PILLAR);
		for (int up = 1; up < ROOF; up++) grid.set(-1 - ROOF + up, up, 0, Cell.SOLID);
		assertEquals(List.of(), WaysDown.pillars(grid, PILLAR, new Pos(-1, ROOF + 1, 0)));
	}

	@Test
	void whatIsTooHighToBeTakenAwayFromItsFootGoesFromItsTopAllTheSame() {
		for (int roof : List.of(7, 8)) {
			List<Pos> pillar = pillar(2, 1, roof);
			TestGrid grid = TestGrid.flat(-10, 8, 0);
			for (int x = -1; x <= 1; x++) grid.set(x, roof, 0, Cell.SOLID);
			for (int up = 1; up < roof; up++) grid.set(-1 - roof + up, up, 0, Cell.SOLID);
			pillar.forEach(block -> grid.set(block.x(), block.y(), block.z(), Cell.SOLID));
			assertEquals(roof == 7 ? List.of() : List.of(pillar), WaysDown.pillars(grid, pillar, new Pos(-1, roof + 1, 0)));
		}
	}

	@Test
	void whatIsLeftOfAPillarInTheAirIsNoWayDown() {
		List<Pos> rest = pillar(2, 4, ROOF);
		assertEquals(List.of(), WaysDown.pillars(roof(rest), rest, new Pos(-1, ROOF + 1, 0)));
		assertEquals(List.of(), WaysDown.pillars(roof(rest), rest, new Pos(2, ROOF + 1, 0)), "on top of it");
	}

	@Test
	void aPillarThatNobodyGetsToIsNoWayDown() {
		List<Pos> far = pillar(6, 1, ROOF);
		assertEquals(List.of(), WaysDown.pillars(roof(far), far, new Pos(-1, ROOF + 1, 0)));
	}

	@Test
	void whatHoldsASlabIsNoWayDown() {
		TestGrid grid = roof(PILLAR).set(2, ROOF + 1, 0, Cell.of("oak_slab", false, false, 0.5));
		assertEquals(List.of(), WaysDown.pillars(grid, PILLAR, new Pos(-1, ROOF + 1, 0)));
		assertEquals(List.of(), WaysDown.pillars(grid, PILLAR, new Pos(2, ROOF + 1, 0)), "on the slab");
	}

	@Test
	void thoseOnTopOfEachOtherAreToldFromTheLowestOn() {
		List<Pos> upper = pillar(-1, ROOF + 1, ROOF + 5);
		List<Pos> all = Stream.concat(upper.stream(), PILLAR.stream()).toList();
		TestGrid grid = roof(all).set(-2, ROOF + 5, 0, Cell.SOLID);
		assertEquals(List.of(PILLAR, upper), WaysDown.pillars(grid, all, new Pos(-2, ROOF + 6, 0)));
	}
}
