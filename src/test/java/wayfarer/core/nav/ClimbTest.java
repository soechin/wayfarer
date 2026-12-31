package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** On the north side of a wall, whose top is at height 5. The ladder hangs on it from height 1 to 4, and the floor is at height 1. */
class ClimbTest {
	private static final Cell LADDER = Cell.climbable(0, 1);
	private static final Cell VINE = Cell.climbable(0, 0);
	private static final Pos FOOT = new Pos(0, 1, 0);
	private static final Pos TOP_RUNG = new Pos(0, 4, 0);
	private static final Pos ON_THE_WALL = new Pos(0, 5, 1);

	private final TestGrid grid = tower(LADDER);

	@Test
	void leadsUpAndDownBlockByBlock() {
		assertEquals(Set.of(FOOT.up(1)), climbs(FOOT));
		assertEquals(Set.of(FOOT, FOOT.up(2)), climbs(FOOT.up(1)));
		assertEquals(List.of(FOOT.up(1), FOOT.up(2), TOP_RUNG, ON_THE_WALL), route(FOOT, ON_THE_WALL));
		assertEquals(List.of(TOP_RUNG, FOOT.up(2), FOOT.up(1), FOOT), route(ON_THE_WALL, FOOT));
	}

	/** Derived from vanilla: 0.1176 and 0.15 blocks per tick. */
	@Test
	void upTakesALittleLongerThanDown() {
		assertEquals(8.5, ticks(FOOT, FOOT.up(1)), 0.01);
		assertEquals(6.67, ticks(FOOT.up(1), FOOT), 0.01);
		assertEquals(Moves.ticks(0) + 8.5, ticks(TOP_RUNG, ON_THE_WALL), 0.01, "up the last block and onto the floor");
		assertEquals(Moves.ticks(0) + 6.67, ticks(ON_THE_WALL, TOP_RUNG), 0.01, "over the edge and down the first one");
	}

	@Test
	void theBodyNeedsRoomAllTheWayUp() {
		grid.set(0, 5, 0, Cell.SOLID);
		assertEquals(Set.of(FOOT.up(1)), climbs(FOOT.up(2)), "the head would be in the block above the top rung");
		grid.set(0, 5, 0, Cell.AVOID);
		assertEquals(Set.of(FOOT.up(1)), climbs(FOOT.up(2)), "nor in a closed trapdoor");
	}

	@Test
	void nobodyGetsUpAcrossAGap() {
		grid.set(0, 3, 0, Cell.OPEN);
		assertEquals(Set.of(FOOT), climbs(FOOT.up(1)));
		assertFalse(PathFinder.find(grid, FOOT, Goal.at(ON_THE_WALL)).found());
	}

	/** They hold on to the rung below when they have slid out of the one above. */
	@Test
	void downAcrossAGapTheyAreCaughtByWhatComesNext() {
		grid.set(0, 3, 0, Cell.OPEN);
		assertEquals(Set.of(FOOT.up(1), ON_THE_WALL), climbs(TOP_RUNG));
		assertEquals(6.67 + Body.fallTicks(1), ticks(TOP_RUNG, FOOT.up(1)), 0.01);
	}

	@Test
	void theyLetGoOnlyWhereTheFallIsSafe() {
		for (int y = 1; y <= 3; y++) grid.set(0, y, 0, Cell.OPEN);
		assertEquals(Set.of(FOOT, ON_THE_WALL), climbs(TOP_RUNG), "3 blocks");
		assertTrue(grid.slidesToFloor(TOP_RUNG));
		grid.set(0, 0, 0, Cell.OPEN).set(0, -1, 0, Cell.SOLID);
		assertEquals(Set.of(ON_THE_WALL), climbs(TOP_RUNG), "4 blocks");
		assertFalse(grid.slidesToFloor(TOP_RUNG));
		grid.withoutFallDamage();
		assertEquals(Set.of(FOOT.down(1), ON_THE_WALL), climbs(TOP_RUNG), "for whom no fall hurts");
	}

	@Test
	void theyDoNotLetGoAboveWhatIsNoFloor() {
		grid.set(0, 1, 0, Cell.OPEN).set(0, 0, 0, Cell.HARMFUL);
		assertEquals(Set.of(FOOT.up(2)), climbs(FOOT.up(1)), "lava");
		assertFalse(grid.slidesToFloor(FOOT.up(1)));
		grid.set(0, 0, 0, Cell.of("farmland", false, false, 0.9375));
		assertEquals(Set.of(FOOT.up(2)), climbs(FOOT.up(1)), "a field, which they would trample");
		grid.set(0, 0, 0, Cell.SOLID).set(0, 1, 0, Cell.climbable(1, 0)).set(0, 2, 0, Cell.OPEN);
		assertEquals(Set.of(FOOT, FOOT.up(3)), climbs(FOOT.up(2)), "another ladder catches them");
	}

	@Test
	void aJumpReachesTheRungAboveTheFloorAndNotTheOneAfterIt() {
		grid.set(0, 1, 0, Cell.OPEN);
		assertEquals(Set.of(FOOT.up(1)), climbs(FOOT));
		grid.set(0, 2, 0, Cell.OPEN);
		assertEquals(Set.of(), climbs(FOOT));
	}

	@Test
	void theyGetOnFromALedgeBesideItAndOffToIt() {
		Pos ledge = new Pos(1, 3, 0);
		grid.set(1, 2, 0, Cell.SOLID);
		assertEquals(Set.of(FOOT.up(2)), climbs(ledge));
		assertTrue(climbs(FOOT.up(2)).contains(ledge), "from the rung at the same height");
		assertTrue(climbs(FOOT.up(1)).contains(ledge), "from the one below");
		assertFalse(climbs(TOP_RUNG).contains(ledge), "they slide down to it first");
	}

	/** They would slide out of it in the first tick, however deep it is there. */
	@Test
	void ontoTheLowestRungNobodyStepsFromTheSide() {
		Pos ledge = new Pos(1, 3, 0);
		grid.set(1, 2, 0, Cell.SOLID).set(0, 2, 0, Cell.OPEN).set(0, 1, 0, Cell.OPEN);
		assertEquals(Set.of(), climbs(ledge));
		assertTrue(climbs(FOOT.up(2)).contains(ledge), "but off it");
		grid.set(0, 2, 0, Cell.SOLID);
		assertTrue(route(ledge, ON_THE_WALL).contains(FOOT.up(2)), "with a floor under it they walk there");
	}

	@Test
	void aLowWallAtTheTopIsSteppedOntoFromTheEdgeOfTheLadder() {
		grid.set(0, 5, 1, Cell.floor(0.5));
		assertTrue(climbs(TOP_RUNG).contains(ON_THE_WALL), "half a block above the edge");
		TestGrid vines = tower(VINE).set(0, 5, 1, Cell.floor(0.5));
		assertEquals(Set.of(FOOT.up(2)), climbs(vines, TOP_RUNG), "vines have no edge");
	}

	@Test
	void whatHangsOnASideIsInTheWayThere() {
		Pos behind = new Pos(0, 3, 1);
		grid.set(0, 3, 1, Cell.OPEN).set(0, 4, 1, Cell.OPEN);
		assertFalse(climbs(FOOT.up(2)).contains(behind), "through the ladder");
		assertEquals(Set.of(), climbs(behind));
		TestGrid vines = tower(VINE).set(0, 3, 1, Cell.OPEN).set(0, 4, 1, Cell.OPEN);
		assertTrue(climbs(vines, FOOT.up(2)).contains(behind), "through vines");
	}

	@Test
	void nobodyClimbsRightIntoADoorwayOrOutOfIt() {
		grid.set(1, 2, 0, Cell.SOLID).door(1, 3, 0, 0, 1);
		assertFalse(climbs(FOOT.up(2)).contains(new Pos(1, 3, 0)));
		assertEquals(Set.of(), climbs(new Pos(1, 3, 0)));
	}

	@Test
	void whereTheFloorGoesOnTheyWalkPastIt() {
		assertEquals(Set.of(), climbs(new Pos(-1, 1, 0)));
		assertFalse(Climb.leads(grid, new Pos(-1, 1, 0), FOOT));
		assertTrue(Climb.leads(grid, FOOT, FOOT.up(1)));
		assertFalse(Climb.leads(grid, FOOT, FOOT.up(2)), "no move at all");
	}

	@Test
	void scaffoldingIsStoodOnInEachBlock() {
		TestGrid tower = TestGrid.flat(-3, 3, 0);
		for (int y = 1; y <= 4; y++) tower.set(0, y, 0, Cell.SCAFFOLDING);
		Pos top = new Pos(0, 5, 0);
		assertEquals(Set.of(FOOT.up(1)), climbs(tower, FOOT));
		assertEquals(Set.of(FOOT, FOOT.up(2)), climbs(tower, FOOT.up(1)));
		assertEquals(Set.of(top.down(1)), climbs(tower, top));
		assertFalse(tower.hangs(FOOT.up(1)));
		tower.set(1, 2, 0, Cell.SOLID);
		assertEquals(List.of(FOOT.up(1), FOOT.up(2), new Pos(1, 3, 0)), route(tower, FOOT, new Pos(1, 3, 0)), "walks off it to a side");
	}

	/** Vanilla: with a floor only above it, no jump leads onto it from outside, and with a bottom there is none through it. */
	@Test
	void ontoScaffoldingNobodyJumps() {
		TestGrid beside = TestGrid.flat(-3, 3, 0).set(1, 1, 0, Cell.SCAFFOLDING);
		assertTrue(Double.isNaN(Moves.step(beside, FOOT, new Pos(1, 2, 0))), "they walk into it");
		beside.set(1, 1, 0, Cell.PLATFORM);
		assertEquals(Set.of(), Set.copyOf(route(beside, FOOT, new Pos(1, 2, 0))));
		assertTrue(Double.isNaN(Moves.step(beside, FOOT, new Pos(1, 1, 0))), "nor do they walk through its bottom");
		TestGrid level = TestGrid.flat(-3, 3, 0).set(1, 0, 0, Cell.PLATFORM);
		assertEquals(0, Moves.step(level, FOOT, new Pos(1, 1, 0)), "at the same height it is a floor");
		level.set(0, 0, 0, Cell.floor(15.0 / 16));
		assertTrue(Double.isNaN(Moves.step(level, FOOT, new Pos(1, 1, 0))), "and from the least bit below it none");
	}

	/** Vanilla: whoever does not sneak stands on the scaffolding, and whoever sneaks holds on to the vines. */
	@Test
	void fromVinesNobodyGetsDownIntoScaffolding() {
		TestGrid tower = TestGrid.flat(-3, 3, 0).set(0, 1, 0, Cell.SCAFFOLDING);
		assertEquals(Set.of(FOOT), climbs(tower, FOOT.up(1)));
		tower.set(0, 2, 0, VINE).set(0, 3, 0, VINE);
		assertEquals(Set.of(FOOT.up(2)), climbs(tower, FOOT.up(1)));
	}

	@Test
	void aHoleWithNoFloorInItIsClimbedIntoFromEverySideButThatOfTheLadder() {
		for (Pos from : List.of(new Pos(-1, 5, 0), new Pos(1, 5, 0), new Pos(0, 5, -1))) {
			grid.set(from.x(), 4, from.z(), Cell.SOLID);
			assertEquals(Set.of(TOP_RUNG), climbs(from));
			assertEquals(FOOT, route(from, FOOT).getLast());
		}
	}

	@Test
	void theRouteEndsOnAFloorAndNotOnTheLadder() {
		assertEquals(PathFinder.Failure.GOAL_NOT_STANDABLE, PathFinder.find(grid, new Pos(-1, 1, 0), Goal.at(TOP_RUNG)).failure());
		assertEquals(FOOT, route(new Pos(-1, 1, 0), FOOT).getLast(), "at its foot there is one");
	}

	@Test
	void whoeverHangsSetsOutFromThere() {
		assertEquals(List.of(FOOT.up(1), FOOT), route(FOOT.up(2), FOOT));
		assertEquals(List.of(TOP_RUNG, ON_THE_WALL), route(FOOT.up(2), ON_THE_WALL));
		assertEquals(List.of(FOOT.up(1), FOOT), PathFinder.nearest(grid, FOOT.up(2), grid::standable).steps(), "as near as the top, but they find it first");
	}

	@Test
	void whoeverHangsWithNoWayOutIsTold() {
		TestGrid shaft = new TestGrid(-1, 1).set(0, 3, 0, VINE);
		PathFinder.Result result = PathFinder.find(shaft, new Pos(0, 3, 0), Goal.at(FOOT));
		assertFalse(result.found());
	}

	@Test
	void dangerBesideALadderCountsAsAnywhere() {
		assertFalse(Danger.isBesideHarm(grid, FOOT.up(2)));
		grid.set(1, 3, 0, Cell.HARMFUL).set(1, 2, 0, Cell.SOLID);
		assertTrue(Danger.isBesideHarm(grid, FOOT.up(2)));
		for (int y = 1; y <= 4; y++) grid.set(-3, y, 0, LADDER);
		assertTrue(route(FOOT, ON_THE_WALL).contains(new Pos(-3, 3, 0)), "the other one is safer");
	}

	/** Whoever slips there hangs on the ladder. */
	@Test
	void aShaftWithALadderIsNoDeepDrop() {
		grid.set(0, 0, 0, Cell.OPEN).set(0, -1, 0, Cell.OPEN);
		assertEquals(1, Danger.beside(grid, 0, 5, 0));
		for (int y = 1; y <= 4; y++) grid.set(0, y, 0, Cell.OPEN);
		assertTrue(Danger.beside(grid, 0, 5, 0) > 1);
		grid.set(0, 1, 0, LADDER).set(0, -1, 0, Cell.HARMFUL);
		for (int y : List.of(3, 5)) assertEquals(10, Danger.beside(grid, 0, y, 0), "nor is what is below it forgotten, from " + y);
	}

	private static TestGrid tower(Cell climbed) {
		TestGrid grid = TestGrid.flat(-3, 3, 0);
		for (int x = -3; x <= 3; x++) grid.column(x, 1, 1, 4);
		for (int y = 1; y <= 4; y++) grid.set(0, y, 0, climbed);
		return grid;
	}

	private Set<Pos> climbs(Pos from) {
		return climbs(grid, from);
	}

	private static Set<Pos> climbs(Grid grid, Pos from) {
		return Moves.from(grid, from).stream().filter(Moves.Move::climbs).map(Moves.Move::to).collect(Collectors.toSet());
	}

	private double ticks(Pos from, Pos to) {
		return Moves.from(grid, from).stream().filter(move -> move.climbs() && move.to().equals(to)).min(Comparator.comparingDouble(Moves.Move::ticks)).orElseThrow().ticks();
	}

	private List<Pos> route(Pos from, Pos to) {
		return route(grid, from, to);
	}

	private static List<Pos> route(Grid grid, Pos from, Pos to) {
		return PathFinder.find(grid, from, Goal.at(to)).steps();
	}
}
