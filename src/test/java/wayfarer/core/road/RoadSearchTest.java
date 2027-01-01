package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.RoadSearch.Failure;
import wayfarer.core.road.RoadSearch.Result;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoadSearchTest {

	private static final Pos START = new Pos(0, 1, 0);
	private static final int NARROW = Corridor.RADII.getFirst();
	private static final int ALL = RoadSearch.MAX_VISITED + 1;

	@Test
	void walksStraightWhereItCan() {
		Result result = search(TestGround.flat(9), new Pos(4, 1, 0));
		assertTrue(result.found());
		assertEquals(List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0), new Pos(4, 1, 0)), places(result));
		for (Step step : result.steps()) assertEquals(List.of(), step.dig());
	}

	@Test
	void digsStraightThroughRock() {
		Result result = search(TestGround.rock(9, START), new Pos(4, 1, 0));
		assertEquals(List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0), new Pos(4, 1, 0)), places(result));
		for (Step step : result.steps()) assertFalse(step.dig().isEmpty());
	}

	@Test
	void walksAroundWhatTakesLongerToDigThrough() {
		TestGround ground = TestGround.flat(9).fill(new Pos(2, 1, -1), new Pos(2, 5, 1), TestGround.STONE);
		assertTrue(search(ground, new Pos(4, 1, 0)).steps().stream().anyMatch(step -> !step.dig().isEmpty()), "a turn takes time, too");
		ground.fill(new Pos(2, 1, -1), new Pos(3, 5, 1), TestGround.STONE).fill(new Pos(4, 1, -1), new Pos(6, 5, 1), TestGround.STONE);
		assertTrue(search(ground, new Pos(8, 1, 0)).steps().stream().allMatch(step -> step.dig().isEmpty()), "five blocks deep");
	}

	@Test
	void goesAroundWhatItMustNotDig() {
		TestGround ground = TestGround.rock(9, START).fill(new Pos(2, -9, -2), new Pos(2, 9, 2), TestGround.PLANKS);
		Result result = search(ground, new Pos(4, 1, 0));
		assertTrue(result.found());
		for (Pos place : places(result)) assertFalse(place.x() == 2 && Math.abs(place.z()) <= 2, "through the planks at " + place);
	}

	@Test
	void turnsOnlyOnceOnTheWayToACorner() {
		List<Pos> places = places(search(TestGround.flat(9), new Pos(5, 1, 5)));
		assertEquals(1, turns(places), places.toString());
	}

	@Test
	void goesOnInTheDirectionItCameFrom() {
		TestGround ground = TestGround.flat(9);
		for (Pos side : List.of(new Pos(1, 1, 0), new Pos(0, 1, 1))) {
			Pos before = new Pos(-side.x(), 1, -side.z());
			Result result = new RoadSearch(ground, Trip.begin(START, new Pos(5, 1, 5)), before, START, NARROW).advance(ALL);
			assertEquals(side, result.steps().getFirst().to());
		}
	}

	@Test
	void keepsAwayFromWhatHurts() {
		TestGround ground = TestGround.flat(9).fill(new Pos(3, 0, 1), new Pos(5, 0, 1), TestGround.LAVA);
		for (Pos place : places(search(ground, new Pos(8, 1, 0)))) {
			assertFalse(place.z() == 0 && place.x() >= 2 && place.x() <= 6, "beside lava at " + place);
		}
	}

	@Test
	void putsOutTheFiresInTheWayInsteadOfLeadingAroundThem() {
		Pos target = new Pos(8, 1, 0);
		TestGround one = TestGround.flat(9).set(new Pos(4, 1, 0), TestGround.FIRE);
		assertEquals(List.of(new Pos(4, 1, 0)), dug(search(one, target)), "on open ground");
		TestGround lane = TestGround.flat(9).carrying(64).fill(new Pos(3, 1, 0), new Pos(5, 1, 0), TestGround.FIRE);
		for (int z : List.of(-1, 1)) lane.fill(new Pos(-9, 1, z), new Pos(9, 2, z), TestGround.BEDROCK);
		assertEquals(List.of(new Pos(3, 1, 0), new Pos(4, 1, 0), new Pos(5, 1, 0)), dug(search(lane, target)), "three in a row between walls that it could climb");
	}

	@Test
	void staysNearTheSlopeFromWhereThePlayerSetOut() {
		Pos target = new Pos(100, 1, 2);
		TestGround ground = TestGround.flat(40);
		// Beside the start and as far as the target, the ground goes up to 10 blocks higher and stays there.
		for (int x = 1; x <= 40; x++) ground.fill(new Pos(x, 1, 1), new Pos(x, Math.min(x, 10), 40), TestGround.STONE);
		assertEquals(1, places(search(ground, target)).getLast().y());
		Trip fromAbove = Trip.begin(new Pos(-100, 101, 2), target);
		assertEquals(11, places(new RoadSearch(ground, fromAbove, null, START, NARROW).advance(ALL)).getLast().y());
	}

	@Test
	void doesNotCutThroughItselfOnTheWayUp() {
		List<Pos> places = places(search(TestGround.rock(20, START), START.up(16)));
		assertEquals(START.up(16), places.getLast());
		for (Pos a : places) {
			for (Pos b : places) assertTrue(a.equals(b) || !a.sameColumn(b) || Math.abs(a.y() - b.y()) >= 4, a + " and " + b);
		}
	}

	@Test
	void doesNotPlaceItsFloorIntoTheRoomOfAPlaceBefore() {
		Pos target = START.up(6);
		TestGround shaft = new TestGround(TestGround.PLANKS, 9).fill(START, START.offset(1, 8, 1), TestGround.AIR).carrying(1000);
		assertEquals(Failure.NO_WAY, search(shaft, target).failure(), "four steps up it is above the start, with the block below the floor in the way");
		assertTrue(search(shaft.fill(START, START.offset(1, 8, 2), TestGround.AIR), target).found(), "six steps up there is room");
	}

	@Test
	void walksAroundASmallGap() {
		TestGround ground = TestGround.flat(9).carrying(100).fill(new Pos(3, 0, -1), new Pos(5, 0, 1), TestGround.AIR);
		assertTrue(search(ground, new Pos(8, 1, 0)).steps().stream().noneMatch(Step::paves));
	}

	@Test
	void bridgesAGapWithAllTheBlocksItNeedsOrNotAtAll() {
		TestGround gap = TestGround.air(9, START).fill(new Pos(4, 0, -9), new Pos(9, 0, 9), TestGround.STONE);
		Pos beyond = new Pos(6, 1, 0);
		// Three around the start, and for three places a floor with a block on both sides.
		assertTrue(search(gap.carrying(12), beyond).found());
		Result result = search(gap.carrying(11), beyond);
		assertEquals(Failure.NO_WAY, result.failure());
		assertEquals(Set.of(Obstacle.NO_BLOCKS), result.obstacles());
	}

	@Test
	void countsNoSideWhereThePlaceBeforeHasItsRoom() {
		TestGround air = TestGround.air(9, START);
		Pos target = START.offset(2, 2, 0);
		// Four around the start, and for two places a floor with a block on the three other sides; those ahead hold the next floor.
		assertTrue(search(air.carrying(12), target).found());
		assertFalse(search(air.carrying(11), target).found());
	}

	@Test
	void walksBesideADropWithTooFewBlocksForTheSides() {
		TestGround ridge = TestGround.air(9, START).fill(START.down(1), new Pos(6, 0, 0), TestGround.STONE).carrying(2);
		assertTrue(search(ridge, new Pos(6, 1, 0)).found());
	}

	@Test
	void lavaBelowABridgeWithBlocksOnBothSidesIsNoDanger() {
		TestGround lake = TestGround.flat(12).fill(new Pos(3, 0, -2), new Pos(4, 0, 2), TestGround.LAVA).carrying(100);
		assertEquals(2, search(lake, new Pos(7, 1, 0)).steps().stream().filter(Step::paves).count(), "straight across, not around it");
		Result result = search(seaFrom(0, TestGround.STONE), new Pos(100, 5, 0));
		assertTrue(places(result).stream().allMatch(place -> place.y() == 1), "nor does it go up to get away from the lava");
	}

	@Test
	void doesNotLeadOutIntoTheAirHighAboveTheTarget() {
		TestGround.Block hard = new TestGround.Block(TestGround.STONE.cell(), new Material(true, false, false, false, 60));
		// A steep mountain on one side, nothing on the other.
		TestGround cliff = TestGround.air(40, START).carrying(1000).fill(new Pos(-40, -40, 1), new Pos(40, 40, 40), hard);
		assertTrue(search(cliff, new Pos(100, 1, 0)).steps().getLast().paves(), "on the same height");
		assertFalse(search(cliff, new Pos(100, -60, 0)).steps().getLast().paves(), "there is no way down from there");
	}

	@Test
	void crossesAShaftHighAboveTheTarget() {
		TestGround shaft = TestGround.rock(40, START).fill(new Pos(2, -40, 0), new Pos(3, 2, 0), TestGround.AIR).carrying(100);
		assertTrue(search(shaft, new Pos(100, -60, 0)).steps().stream().anyMatch(Step::paves));
	}

	@Test
	void overASeaOfLavaItStaysAtTheHeightOfTheTarget() {
		assertEquals(1, places(search(seaFrom(0, TestGround.STONE), new Pos(100, 1, 0))).getLast().y());
		assertEquals(5, places(search(seaFrom(0, TestGround.STONE), new Pos(20, 5, 0))).getLast().y(), "higher where the target is");
	}

	@Test
	void getsDownFromACliffBeforeItLeadsOutOnABridge() {
		Pos cliff = START.up(6);
		Result result = search(seaFrom(6, TestGround.STONE), cliff, new Pos(100, 1, 0));
		assertTrue(result.steps().getLast().paves());
		assertEquals(1, places(result).getLast().y());
	}

	@Test
	void leadsOutOnABridgeAboveTheTargetWhenThereIsNoOtherWay() {
		Pos cliff = START.up(6);
		Result result = search(seaFrom(6, TestGround.PLANKS), cliff, new Pos(100, 1, 0));
		assertTrue(result.steps().getLast().paves());
		assertEquals(cliff.y(), places(result).getLast().y());
	}

	@Test
	void staysLowWhenEveryBridgeIsAboveTheTarget() {
		assertEquals(1, places(search(seaFrom(0, TestGround.STONE), new Pos(100, 0, 0))).getLast().y());
	}

	@Test
	void looksForNoHigherBridgeOnceOneLeadsOnAboveTheTarget() {
		RoadSearch search = new RoadSearch(seaFrom(0, TestGround.STONE), Trip.begin(START, new Pos(100, 0, 0)), null, START, NARROW);
		assertNotNull(search.advance(RoadSearch.MAX_VISITED / 2), "it does not try them all");
	}

	@Test
	void bridgesOverAWallInTheSeaThatItCannotGoAround() {
		TestGround sea = seaFrom(0, TestGround.STONE).fill(new Pos(12, -9, -40), new Pos(12, 2, 40), TestGround.PLANKS);
		Result result = search(sea, new Pos(100, 0, 0));
		assertTrue(result.steps().getLast().paves());
		assertEquals(3, places(result).getLast().y(), "as high as the wall, from which no step leads down");
	}

	@Test
	void doesNotClimbToALedgeFartherAboveTheTargetThanTheBridge() {
		Pos cliff = START.up(20);
		TestGround ledge = seaFrom(20, TestGround.PLANKS).fill(new Pos(22, 36, -3), new Pos(28, 36, 3), TestGround.STONE);
		assertEquals(cliff.y(), places(search(ledge, cliff, new Pos(100, 6, 0))).getLast().y());
	}

	@Test
	void doesNotDigUnderTheSeaFartherBelowTheTargetThanTheBridgeIsAbove() {
		TestGround sea = seaFrom(0, TestGround.STONE).fill(new Pos(-40, -20, -40), new Pos(40, -10, 40), TestGround.STONE);
		assertEquals(1, places(search(sea, new Pos(100, 0, 0))).getLast().y());
	}

	@Test
	void ratherEndsOnFirmGroundThanOnABridgeOfTheSameHeight() {
		Pos cliff = START.up(6);
		// Beside the straight bridge, so that this is found first.
		TestGround rock = seaFrom(6, TestGround.PLANKS).set(26, 6, 2, TestGround.STONE);
		assertEquals(new Pos(26, cliff.y(), 2), places(search(rock, cliff, new Pos(100, 1, 0))).getLast());
	}

	@Test
	void getsRightAboveAndBelowTheStart() {
		for (Pos target : List.of(START.up(3), START.down(3))) assertTrue(search(TestGround.rock(9, START), target).found(), "to " + target);
	}

	@Test
	void doesNotDigItsOwnFloorAwayToGetRightBelowTheStart() {
		TestGround rock = TestGround.rock(9, START);
		assertFalse(search(rock, START.down(2)).found());
		rock.set(START, TestGround.SOUL_SAND).set(START.up(2), TestGround.AIR);
		assertTrue(search(rock, START.down(2)).found(), "that floor is a block higher");
	}

	@Test
	void turnsBeforeItIsRightBelowTheTarget() {
		assertTrue(search(TestGround.rock(12, START), new Pos(4, 6, 0)).found(), "straight on it would dig away the floor there");
	}

	@Test
	void doesNotGoOnFromWhereTheTargetNeedsTheFloorForItsRoom() {
		TestGround rock = TestGround.rock(9, START).fill(new Pos(1, -1, -1), new Pos(1, 0, -1), TestGround.PLANKS);
		assertTrue(search(rock, new Pos(1, -1, 0)).found(), "from another side than from right above");
	}

	@Test
	void findsOnlyTheNextPartOfALongRoad() {
		Pos target = new Pos(100, 1, 0);
		assertEquals(100 - RoadSearch.AHEAD, Trip.begin(START, target).left(places(search(TestGround.flat(40), target)).getLast()));
	}

	@Test
	void onADetourItGoesOnPastTheClosestPlaceSoFar() {
		Trip trip = Trip.begin(START, new Pos(100, 1, 0)).at(new Pos(7, 1, 0));
		Result result = new RoadSearch(TestGround.flat(40), trip, null, START, NARROW).advance(ALL);
		assertEquals(93 - RoadSearch.AHEAD, trip.left(places(result).getLast()));
	}

	@Test
	void staysInTheCorridor() {
		TestGround ground = TestGround.flat(20).fill(new Pos(2, 1, -6), new Pos(2, 3, 6), TestGround.PLANKS);
		Trip trip = Trip.begin(START, new Pos(4, 1, 0));
		assertEquals(Failure.NO_WAY, new RoadSearch(ground, trip, null, START, NARROW).advance(ALL).failure());
		assertTrue(new RoadSearch(ground, trip, null, START, 8).advance(ALL).found(), "around the end of the wall");
	}

	@Test
	void theStartMustBeAPlaceToStand() {
		assertEquals(Failure.START_NOT_STANDABLE, search(new TestGround(TestGround.AIR, 9), new Pos(4, 1, 0)).failure());
	}

	@Test
	void withoutAWayItTellsHowFarItGotAndWhatIsInTheWay() {
		TestGround ground = TestGround.flat(20).fill(new Pos(3, 1, -20), new Pos(3, 3, 20), TestGround.PLANKS);
		Result result = search(ground, new Pos(5, 1, 0));
		assertFalse(result.found());
		assertEquals(Failure.NO_WAY, result.failure());
		assertEquals(new Pos(2, 1, 0), result.nearest());
		assertEquals(Set.of(Obstacle.NOT_NATURAL, Obstacle.NO_BLOCKS), result.obstacles(), "with blocks it could climb over the wall");
	}

	@Test
	void givesUpAfterTheSearchLimit() {
		Pos target = START.up(20);
		TestGround ground = TestGround.rock(20, START).set(target, TestGround.PLANKS);
		assertEquals(Failure.SEARCH_LIMIT, new RoadSearch(ground, Trip.begin(START, target), null, START, 16).advance(ALL).failure());
	}

	@Test
	void canBeDoneInPortions() {
		TestGround ground = TestGround.rock(9, START);
		Trip trip = Trip.begin(START, new Pos(4, 3, 2));
		RoadSearch search = new RoadSearch(ground, trip, null, START, NARROW);
		assertNull(search.advance(1));
		assertEquals(new RoadSearch(ground, trip, null, START, NARROW).advance(ALL), search.advance(ALL));
	}

	@Test
	void whatItDugCanBeWalkedThereAndBack() {
		Pos start = new Pos(-8, 1, 0);
		Pos target = new Pos(8, 8, 3);
		TestGround ground = TestGround.rock(12, start)
			.fill(new Pos(-5, 0, -3), new Pos(-1, 4, 3), TestGround.AIR) // a cave, its floor a block lower
			.fill(new Pos(1, 2, -1), new Pos(2, 4, 1), TestGround.LAVA)
			.fill(new Pos(5, 5, 2), new Pos(6, 7, 5), TestGround.PLANKS);
		Result result = new RoadSearch(ground, Trip.begin(start, target), null, start, NARROW).advance(ALL);
		assertEquals(target, places(result).getLast());
		result.steps().forEach(ground::dig);
		assertTrue(PathFinder.find(ground, start, Goal.at(target)).found(), "there");
		assertTrue(PathFinder.find(ground, target, Goal.at(start)).found(), "back");
	}

	@Test
	void namesThePlaceNearTheTargetThatWillDoWhenNoRoadLeadsToTheTargetItself() {
		Pos ore = new Pos(5, 1, 0);
		List<TestGround> blocked = List.of(
			TestGround.rock(9, START).set(5, 3, 0, TestGround.LAVA),
			TestGround.rock(9, START).set(5, 2, 1, TestGround.LAVA),
			TestGround.rock(9, START).fill(new Pos(5, 2, 0), new Pos(5, 3, 0), TestGround.PLANKS),
			TestGround.rock(9, START).fill(new Pos(5, -6, 0), new Pos(5, 0, 0), TestGround.AIR));
		for (TestGround ground : blocked) {
			Result result = near(ground, ore, place -> place.straight(ore) <= 2);
			assertEquals(new Pos(4, 1, 0), result.near(), "beside it");
			assertTrue(search(ground, result.near()).found(), "a road leads there");
			assertNull(near(ground, ore, _ -> false).near(), "only the target itself will do");
		}
		assertEquals(new Pos(3, 1, 0), near(blocked.getFirst(), ore, place -> place.x() <= 3).near(), "the nearest of those that will do");
		assertNull(near(TestGround.rock(9, START), ore, _ -> true).near(), "a road leads to the target itself");
	}

	private static Result near(TestGround ground, Pos target, Predicate<Pos> near) {
		return new RoadSearch(ground, Trip.begin(START, target, near), null, START, NARROW).advance(ALL);
	}

	/** A shore with its top at {@code height}, made of that block, and lava from three blocks away as far as one can see. */
	private static TestGround seaFrom(int height, TestGround.Block shore) {
		return TestGround.air(40, START).carrying(1000).fill(new Pos(-40, -9, -40), new Pos(2, height, 40), shore)
			.fill(new Pos(3, -9, -40), new Pos(40, 0, 40), TestGround.LAVA);
	}

	private static Result search(TestGround ground, Pos target) {
		return search(ground, START, target);
	}

	private static Result search(TestGround ground, Pos start, Pos target) {
		return new RoadSearch(ground, Trip.begin(start, target), null, start, NARROW).advance(ALL);
	}

	private static List<Pos> dug(Result result) {
		return result.steps().stream().flatMap(step -> step.dig().stream()).toList();
	}

	private static List<Pos> places(Result result) {
		return result.steps().stream().map(Step::to).toList();
	}

	private static int turns(List<Pos> places) {
		List<Pos> all = new ArrayList<>(places);
		all.addFirst(START);
		int turns = 0;
		for (int i = 1; i + 1 < all.size(); i++) {
			if (!all.get(i).straightOn(all.get(i - 1), all.get(i + 1))) turns++;
		}
		return turns;
	}
}
