package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaysTest {
	private static final Pos START = new Pos(0, 1, 0);

	@Test
	void theyLeadToWhatOneCanWalkToAndBack() {
		TestGrid grid = TestGrid.flat(-2, 2, 0).column(1, 1, 1, 3);
		Ways ways = new Ways(grid.andBack(), START);
		assertTrue(ways.leadTo(new Pos(2, 1, 2)));
		assertTrue(ways.leadBackFrom(new Pos(2, 1, 2)));
		assertTrue(ways.leadTo(START));
		assertTrue(ways.leadBackFrom(START));
		assertFalse(ways.leadTo(new Pos(1, 4, 1)), "on top of a wall");
		assertFalse(ways.leadBackFrom(new Pos(1, 4, 1)));
	}

	@Test
	void outOfAFieldTheyDoNotLeadBack() {
		// The field is as deep as a jump gets the player up, and the ground beyond the way is as high as that.
		TestGrid grid = TestGrid.flat(-2, 2, 0);
		for (int z = -2; z <= 2; z++) grid.set(-1, 0, z, Cell.of("farmland", false, false, 0.9375)).set(0, 1, z, Cell.SOLID).set(1, 1, z, Cell.SOLID);
		Pos field = new Pos(-1, 0, 0);
		Pos ground = new Pos(1, 2, 0);
		Ways out = new Ways(grid.andBack(), field);
		assertTrue(out.leadTo(ground));
		assertFalse(out.leadBackFrom(ground), "the way there begins with a step up");
		assertFalse(new Ways(grid.andBack(), ground).leadTo(field));
	}

	@Test
	void oneSideOfAWallIsCutFromTheOtherWithoutAGapInIt() {
		TestGrid grid = TestGrid.flat(-3, 3, 0);
		for (int x = -3; x <= 3; x++) grid.column(x, 1, 1, 3);
		Pos behind = new Pos(0, 1, 2);
		assertTrue(new Ways(grid.andBack(), START).isCutFrom(behind, START), "the smaller side is behind it");
		assertTrue(new Ways(grid.andBack(), behind).isCutFrom(START, behind), "the smaller side is before it");
		Grid gap = grid.with(Map.of(new Pos(3, 1, 1), Cell.OPEN, new Pos(3, 2, 1), Cell.OPEN)).andBack();
		assertFalse(new Ways(gap, START).isCutFrom(behind, START));
		assertFalse(new Ways(gap, behind).isCutFrom(START, behind));
		assertFalse(new Ways(gap, START).isCutFrom(START, START));
	}

	/** A corridor from the west to the east with a doorway at the start, and nobody who comes in from the west goes on to the east. */
	private static TestGrid corridor() {
		TestGrid ground = TestGrid.flat(-1, 1, 0);
		for (int x = -1; x <= 1; x++) ground.column(x, 1, -1, 3).column(x, 1, 1, 3);
		return ground;
	}

	private static Grid withADoorway(Grid ground) {
		return new PathFinderTest.Toll(ground, START, Double.POSITIVE_INFINITY);
	}

	@Test
	void whereTheyLeadFromADoorwayDependsOnTheSideFromWhichOneComesIn() {
		Pos west = START.offset(-1, 0, 0);
		Pos east = START.offset(1, 0, 0);
		Ways ways = new Ways(withADoorway(corridor()), west);
		assertTrue(ways.leadTo(START));
		assertFalse(ways.leadTo(east));
		ways = new Ways(withADoorway(corridor()), east);
		assertTrue(ways.leadTo(west));
		assertFalse(ways.leadBackFrom(west), "on the way back one comes in from the west");
		Pos north = START.offset(0, 0, -1);
		Grid room = withADoorway(corridor().set(north.x(), 1, north.z(), Cell.OPEN).set(north.x(), 2, north.z(), Cell.OPEN));
		assertTrue(new Ways(room, west).leadTo(east), "whoever turns round to the north comes in from there");
	}

	/** Whoever comes into the doorway from the west does not get on to the east, as one does who is in it already. */
	@Test
	void nobodyGetsBackIntoADoorwayAsIfTheySetOutThere() {
		Ways ways = new Ways(withADoorway(corridor()), START);
		assertTrue(ways.leadTo(START.offset(1, 0, 0)));
		assertTrue(ways.leadTo(START.offset(-1, 0, 0)));
		assertFalse(ways.leadBackFrom(START.offset(-1, 0, 0)));
		assertTrue(ways.leadBackFrom(START));
	}

	@Test
	void overAPlaceThatIsLeftOutTheyGoOnFromTheSideFromWhichOneComes() {
		Pos west = START.offset(-1, 0, 0);
		Pos east = START.offset(1, 0, 0);
		Set<Pos> near = Set.of(west, START, east);
		Grid corridor = withADoorway(corridor());
		assertEquals(Set.of(START), Ways.next(corridor, west, near, _ -> false));
		assertEquals(Set.of(west, east), Ways.next(corridor, east, near, START::equals), "through it, and back");
		assertEquals(Set.of(west), Ways.next(corridor, west, near, START::equals), "only back");
		assertEquals(Set.of(), Ways.next(corridor, START, Set.of(START), _ -> false), "to no other place than these");
	}

	@Test
	void theyEndAfterSoManyPlaces() {
		int side = 90;
		assertTrue((2 * side + 1) * (2 * side + 1) > PathFinder.MAX_VISITED);
		Ways ways = new Ways(TestGrid.flat(-side, side, 0), START);
		assertFalse(ways.leadTo(new Pos(side, 1, side)));
		assertTrue(ways.leadTo(new Pos(0, 1, side)), "nearer");
	}
}
