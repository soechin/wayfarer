package wayfarer.core.going;

import org.junit.jupiter.api.Test;
import wayfarer.core.going.Journey.Next;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Around;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A ladder on the south side of its block, from the ground at height 1 up to a floor at height 6, with a closed trapdoor in the hole there. */
class TrapdoorsTest {
	private static final Cell LADDER = Cell.climbable(0, 1);
	private static final Pos FOOT = new Pos(0, 1, 0);
	private static final Pos HATCH = FOOT.up(4);
	/** Where the head is right below the trapdoor. */
	private static final Pos BELOW = HATCH.down(2);
	private static final Pos UP = new Pos(-2, 6, 0);
	private static final Pos DOWN = new Pos(-2, 1, 0);
	private static final Pos EDGE = new Pos(-1, 6, 0);
	/** As high as the floor around it. */
	private static final Door HIGH = hatch("oak_trapdoor", Cell.trapdoor(1, 0, 1), LADDER, true, null);
	/** 3/16 high, at the bottom of the hole. */
	private static final Door LOW = hatch("oak_trapdoor", Cell.trapdoor(Cell.LEAF, 0, 1), LADDER, true, null);
	private static final Door IRON = hatch("iron_trapdoor", Cell.trapdoor(1, 0, 1), LADDER, false, null);
	private static final Door ASKEW = hatch("oak_trapdoor", Cell.trapdoor(1, 1, 0), Cell.AVOID, true, null);
	private static final ToolResult NO_WAY = ToolResult.error(ErrorCode.NO_PATH, "no way", "look around");
	private static final ToolResult SWITCHED = ToolResult.ok("OK block=oak_trapdoor pos=0,5,0 state=open");
	private static final String MAKE_ONE = "call sail when water is in the way, otherwise make_path with the same target, which digs and places blocks";

	private final RouteSearch search = new RouteSearch();

	private static Door hatch(String id, Cell closed, Cell open, boolean byHand, String holds) {
		return new Door(HATCH, id, closed, open, byHand, Set.of(), holds);
	}

	private static TestGrid house(Cell inTheHole) {
		TestGrid grid = TestGrid.flat(-3, 3, 0).column(0, 1, 1, 4);
		for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) grid.set(x, 5, z, Cell.SOLID);
		for (int y = 1; y < 5; y++) grid.set(0, y, 0, LADDER);
		return grid.set(HATCH.x(), HATCH.y(), HATCH.z(), inTheHole);
	}

	/** The same with the ladder going on above the trapdoor, up to one more floor, from which nobody drops onto the one below. */
	private static TestGrid tower(Cell inTheHole) {
		TestGrid grid = house(inTheHole).column(0, 6, 1, 4).set(-1, 9, 0, Cell.SOLID);
		for (int y = 6; y < 10; y++) grid.set(0, y, 0, LADDER);
		return grid;
	}

	private static Doors doors(TestGrid house, Door hatch) {
		return new Doors(house, at -> hatch.has(at) ? hatch : null, List.of(), Lift.NONE);
	}

	private RouteSearch.Found find(Door hatch, Pos from, Pos to) {
		return find(house(hatch.closed()), hatch, from, to);
	}

	private RouteSearch.Found find(TestGrid house, Door hatch, Pos from, Pos to) {
		return search.find(house, at -> hatch.has(at) ? hatch : null, Lift.NONE, from, Goal.at(to));
	}

	@Test
	void theTrapdoorIsOneBlock() {
		assertTrue(LOW.isHatch());
		assertFalse(DoorScene.door(0, 0).isHatch());
		assertTrue(LOW.has(HATCH));
		assertFalse(LOW.has(HATCH.up(1)));
	}

	@Test
	void upwardsItIsOpenedFromTheLadderAndClosedFromBesideIt() {
		for (Door hatch : List.of(HIGH, LOW)) {
			Route route = find(hatch, DOWN, UP).route();
			assertEquals(List.of(DOWN, new Pos(-1, 1, 0), FOOT, FOOT.up(1), BELOW, HATCH.down(1), HATCH, EDGE, UP), route.places());
			assertEquals(List.of(new Route.Passage(hatch, 5, false, false)), route.doors());
			assertEquals(Set.of(5, 6), route.doorways());
			assertEquals(BELOW, route.places().get(route.doors().getFirst().from()));
			assertEquals(EDGE, route.places().get(route.beyond(5)));
		}
	}

	@Test
	void downwardsItIsOpenedFromBesideItAndClosedFromTheLadder() {
		for (Door hatch : List.of(HIGH, LOW)) {
			Route route = find(hatch, UP, DOWN).route();
			assertEquals(List.of(new Route.Passage(hatch, 2, false, false)), route.doors());
			assertEquals(EDGE, route.places().get(route.doors().getFirst().from()));
			assertEquals(BELOW, route.places().get(route.beyond(2)));
		}
	}

	@Test
	void thePlayerStopsToOpenItAndToCloseIt() {
		Journey journey = new Journey(search, find(LOW, DOWN, UP).route());
		assertEquals(new Next.Walk(DOWN, List.of(new Pos(-1, 1, 0), FOOT, FOOT.up(1), BELOW)), journey.next());
		journey.walked();
		assertEquals(new Next.Open(LOW), journey.next());
		journey.opened(SWITCHED, true);
		assertEquals(new Next.Walk(BELOW, List.of(HATCH.down(1), HATCH, EDGE)), journey.next());
		journey.walked();
		assertEquals(new Next.Close(LOW), journey.next());
		journey.closed(SWITCHED, false);
		assertEquals(new Next.Walk(EDGE, List.of(UP)), journey.next());
	}

	@Test
	void theLadderUpToItAndTheTrapdoorAreTwoHurdles() {
		Predicate<Pos> stands = place -> !List.of(FOOT, FOOT.up(1), BELOW, HATCH.down(1), HATCH).contains(place);
		Hurdle.Leg up = find(LOW, DOWN, UP).route().leg(stands);
		assertEquals(new Hurdle.Narrow(new Pos(-1, 1, 0), List.of(FOOT, FOOT.up(1), BELOW)), up.next());
		assertEquals(new Hurdle.Leg(List.of(), new Hurdle.Shut(BELOW, LOW)), find(LOW, BELOW, UP).route().leg(stands));
	}

	@Test
	void whoeverWalksOverItLeavesItClosed() {
		for (Door hatch : List.of(HIGH, LOW)) {
			TestGrid house = house(hatch.closed());
			for (int y = 6; y < 9; y++) for (int z = -3; z <= 3; z++) if (z != 0) house.set(0, y, z, Cell.SOLID);
			Route route = find(house, hatch, UP, new Pos(2, 6, 0)).route();
			assertEquals(List.of(), route.doors());
			assertEquals(4, route.last(), "straight on");
		}
	}

	@Test
	void whoeverStandsOnItStepsOffFirst() {
		Route route = find(LOW, HATCH, DOWN).route();
		Pos aside = route.places().get(1);
		assertEquals(EDGE.y(), aside.y());
		assertEquals(List.of(HATCH, aside, HATCH, HATCH.down(1), BELOW), route.places().subList(0, 5));
		assertEquals(List.of(new Route.Passage(LOW, 2, false, false)), route.doors());
		assertEquals(2, find(HIGH, HATCH.up(1), DOWN).route().doors().getFirst().doorway(), "on one as high as the floor");
	}

	/** Past a floor in the middle of a long ladder. From there they also get on in both directions. */
	@Test
	void theLadderCanGoOnAboveIt() {
		Pos top = new Pos(-1, 10, 0);
		for (Door hatch : List.of(HIGH, LOW)) {
			TestGrid tower = tower(hatch.closed());
			Route up = find(tower, hatch, DOWN, top).route();
			assertEquals(List.of(BELOW, HATCH.down(1), HATCH, HATCH.up(1), HATCH.up(2)), up.places().subList(4, 9));
			assertEquals(List.of(new Route.Passage(hatch, 5, false, false)), up.doors());
			assertEquals(8, up.beyond(5), "closed from the ladder above it");
			Route down = find(tower, hatch, top, DOWN).route();
			int in = down.doors().getFirst().doorway();
			assertEquals(List.of(HATCH.up(2), HATCH.up(1), HATCH, HATCH.down(1), BELOW), down.places().subList(in - 1, in + 4));
			assertEquals(in + 3, down.beyond(in));
			assertEquals(1, find(tower, hatch, DOWN, UP).route().doors().size(), "from below to the floor there");
			assertEquals(1, find(tower, hatch, UP, DOWN).route().doors().size(), "and back");
			assertEquals(UP, find(tower, hatch, top, UP).route().places().getLast(), "from above to the floor there");
		}
		assertEquals(List.of(), find(tower(HIGH.closed()), HIGH, UP, top).route().doors(), "from that floor up it is as a floor");
		assertEquals(1, find(tower(LOW.closed()), LOW, UP, top).route().doors().size(), "nobody gets from one so low to the ladder above it while it is closed");
	}

	/** With one rung between them. Where the player waits below the upper one is where the way through the lower one begins. */
	@Test
	void oneCanComeRightAfterAnother() {
		Door upper = new Door(HATCH.up(4), "oak_trapdoor", Cell.trapdoor(1, 0, 1), LADDER, true, Set.of(), null);
		Pos top = new Pos(-1, 10, 0);
		for (Door hatch : List.of(HIGH, LOW)) {
			TestGrid tower = tower(hatch.closed()).set(0, 9, 0, upper.closed());
			for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (x != 0 || z != 0) tower.column(x, 6, z, 2);
			Function<Pos, Door> closed = at -> hatch.has(at) ? hatch : upper.has(at) ? upper : null;
			assertEquals(List.of(hatch, upper), search.find(tower, closed, Lift.NONE, DOWN, Goal.at(top)).route().doors().stream().map(Route.Passage::door).toList());
			assertEquals(List.of(upper, hatch), search.find(tower, closed, Lift.NONE, top, Goal.at(DOWN)).route().doors().stream().map(Route.Passage::door).toList());
		}
	}

	/** Across that floor, nobody opens it. */
	@Test
	void whoeverWalksPastSuchALadderLeavesItClosed() {
		for (Door hatch : List.of(HIGH, LOW)) assertEquals(List.of(), find(tower(hatch.closed()), hatch, UP, new Pos(2, 6, 0)).route().doors());
	}

	@Test
	void theFloorsBesideItCanBeOfDifferentHeights() {
		Pos higher = new Pos(2, 7, 0);
		for (Door hatch : List.of(HIGH, LOW)) {
			TestGrid house = house(hatch.closed());
			for (int x = 1; x <= 3; x++) for (int z = -3; z <= 3; z++) house.set(x, 6, z, Cell.SOLID);
			for (Pos to : List.of(higher, UP)) {
				assertEquals(1, find(house, hatch, DOWN, to).route().doors().size());
				assertEquals(1, find(house, hatch, to, DOWN).route().doors().size());
			}
		}
	}

	/** Two blocks below it is water, and one rung above that. */
	@Test
	void whereNobodyCanWaitForItToOpenThereIsNoWay() {
		TestGrid house = house(LOW.closed()).set(0, 1, 0, Cell.WATER).set(0, 2, 0, Cell.WATER).set(0, 3, 0, Cell.WATER);
		assertNull(find(house, LOW, BELOW, UP).route());
		assertNull(find(house, LOW, UP, FOOT).route());
	}

	@Test
	void theWayCanEndOnIt() {
		for (Pos on : List.of(HATCH, HATCH.up(1))) {
			Route route = find(on.equals(HATCH) ? LOW : HIGH, DOWN, on).route();
			assertEquals(on, route.places().getLast());
			assertTrue(route.beyond(5) < route.last(), "after closing it");
		}
		RouteSearch.Found found = search.find(house(LOW.closed()), at -> LOW.has(at) ? LOW : null, Lift.NONE, UP, new Goal(HATCH.x(), null, HATCH.z()));
		assertEquals(HATCH, found.route().places().getLast());
		assertEquals(List.of(), found.route().doors(), "not in the cellar below it");
	}

	/** Closed, the lower one would be a place to stop, and it is nearer to the goal. */
	@Test
	void noPartOfAWayEndsInIt() {
		TestGrid house = house(LOW.closed());
		assertTrue(PartWay.mayStop(house, HATCH));
		Route route = find(house, LOW, UP, DOWN).route();
		assertEquals(EDGE, new PartWay(house, route.upTo(3, 0, null), new Goal(3, null, 0), false).ofKnown().places().getLast());
	}

	@Test
	void whoeverHangsRightBelowTheUpperHalfClimbsDownFirst() {
		Route route = find(HIGH, HATCH.down(1), UP).route();
		assertEquals(List.of(HATCH.down(1), BELOW, HATCH.down(1), HATCH, EDGE, UP), route.places());
		assertEquals(List.of(new Route.Passage(HIGH, 2, false, false)), route.doors());
		assertEquals(PathFinder.Failure.START_NOT_STANDABLE, find(house(Cell.SOLID), DoorScene.door(3, 3), HATCH.down(1), UP).result().failure(), "without a trapdoor");
		Doors doors = doors(house(HIGH.closed()), HIGH);
		assertTrue(doors.hangs(HATCH.down(1)));
		assertTrue(doors.hangs(BELOW));
		assertFalse(doors.hangs(EDGE), "beside it");
	}

	@Test
	void whoeverWalksAroundForLongerGoesAroundIt() {
		assertTrue(doors(house(LOW.closed()), LOW).steps(BELOW).leadTo(EDGE));
		assertFalse(search.doors(house(LOW.closed()), at -> LOW.has(at) ? LOW : null).steps(BELOW).leadTo(EDGE));
	}

	@Test
	void whatStaysClosedOnTheWayIsNamed() {
		assertNull(find(IRON, DOWN, UP).route());
		assertEquals("ERR NO_PATH | no way; iron_trapdoor at 0,5,0 stays closed, because it does not open by hand | hint=look around", search.withReasons(NO_WAY).text());
		assertEquals("switch the lever beside the trapdoor that is named here with switch_block, or place one right beside it with place_block first, then call goto"
			+ " again; when that fails too, " + MAKE_ONE, search.otherwise(Goal.at(UP)));
	}

	/** Whoever looks for a place hears of each that is asked for, such as what would be in the way there. */
	@Test
	void theSearchForAPlaceAmongManyAsksOnlyForThoseThatThePlayerGetsTo() {
		List<Pos> asked = new ArrayList<>();
		Around above = new Around(UP, 1, place -> {
			asked.add(place);
			return place.equals(UP);
		});
		assertNull(search.find(house(IRON.closed()), at -> IRON.has(at) ? IRON : null, DOWN, above).route());
		assertEquals(List.of(), asked.stream().filter(place -> place.y() > HATCH.y()).toList());
		assertEquals(NO_WAY, search.withReasons(NO_WAY));
	}

	@Test
	void withItsHingeOnAnotherSideItIsNoWayAlsoWhenItIsOpen() {
		assertNull(find(ASKEW, DOWN, UP).route());
		assertEquals("ERR NO_PATH | no way; oak_trapdoor at 0,5,0 is in the way, open or closed: nobody climbs on in it without a ladder right below that hangs on"
			+ " the side of its hinge | hint=look around", search.withReasons(NO_WAY).text());
		assertEquals(MAKE_ONE, search.otherwise(Goal.at(UP)), "to open it is no help");
	}

	@Test
	void withoutALadderBelowItIsAFloorLikeAnyOther() {
		TestGrid house = house(IRON.closed()).set(0, 4, 0, Cell.OPEN);
		assertNull(find(house, IRON, UP, DOWN).route());
		assertEquals(NO_WAY, search.withReasons(NO_WAY));
		assertEquals(HATCH.up(1), find(house, IRON, UP, HATCH.up(1)).route().places().getLast());
	}

	@Test
	void whatIsNotOnTheWayIsNotNamed() {
		Pos outside = new Pos(3, 6, 3);
		TestGrid house = house(IRON.closed()).set(2, 6, 3, Cell.AVOID).set(3, 6, 2, Cell.AVOID).set(2, 7, 3, Cell.AVOID).set(3, 7, 2, Cell.AVOID);
		assertNull(find(house, IRON, DOWN, outside).route());
		assertEquals(NO_WAY, search.withReasons(NO_WAY));
	}

	/** The way leads up through two trapdoors, of which only the upper one stays closed. Beside the start is an open door. */
	@Test
	void whatTheyWouldOpenOnThatWayIsNotNamed() {
		Door iron = new Door(HATCH.up(4), "iron_trapdoor", Cell.trapdoor(1, 0, 1), LADDER, false, Set.of(), null);
		TestGrid tower = tower(LOW.closed()).set(0, 9, 0, iron.closed()).door(-3, 1, 0, 0, 1);
		assertNull(search.find(tower, at -> LOW.has(at) ? LOW : iron.has(at) ? iron : null, Lift.NONE, DOWN, Goal.at(new Pos(-1, 10, 0))).route());
		assertEquals("ERR NO_PATH | no way; iron_trapdoor at 0,9,0 stays closed, because it does not open by hand | hint=look around", search.withReasons(NO_WAY).text());
	}

	/** The iron door on the way opens by itself. It is no reason, and stays a way. */
	@Test
	void aDoorWithAPressurePlateOnThatWayIsNotNamed() {
		Door iron = new Door(DOWN, "iron_door", Cell.doorway(-1, 0), Cell.doorway(0, 1), false, Set.of(DOWN.offset(-1, 0, 0)), null);
		TestGrid house = house(IRON.closed()).door(-2, 1, 0, -1, 0);
		for (int z = -3; z <= 3; z++) if (z != 0) house.column(-2, 1, z, 4);
		house.column(-2, 3, 0, 2);
		Pos outside = new Pos(-3, 1, 0);
		assertNull(search.find(house, at -> iron.has(at) ? iron : IRON.has(at) ? IRON : null, Lift.NONE, outside, Goal.at(UP)).route());
		assertEquals("ERR NO_PATH | no way; iron_trapdoor at 0,5,0 stays closed, because it does not open by hand | hint=look around", search.withReasons(NO_WAY).text());
		assertEquals(1, search.find(house, at -> iron.has(at) ? iron : null, Lift.NONE, outside, Goal.at(FOOT)).route().doors().size());
	}

	@Test
	void whatWouldComeOffKeepsItShut() {
		assertNull(find(hatch("oak_trapdoor", Cell.trapdoor(1, 0, 1), LADDER, true, "torch at 0,6,0"), DOWN, UP).route());
		assertEquals("ERR NO_PATH | no way; oak_trapdoor at 0,5,0 stays closed, because torch at 0,6,0 would come off or down with it; switch_block opens it all the"
			+ " same | hint=look around", search.withReasons(NO_WAY).text());
		assertEquals("open the trapdoor that is named here with switch_block, then call goto again; when that fails too, " + MAKE_ONE, search.otherwise(Goal.at(UP)));
	}

	@Test
	void oneThatDidNotOpenIsAFloorFromThenOn() {
		search.shut(LOW, "a mob is in the way");
		assertNull(find(LOW, DOWN, UP).route());
		assertEquals(HATCH, find(LOW, UP, HATCH).route().places().getLast());
	}
}
