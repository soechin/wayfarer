package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.RoadPlan.Next;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

class RoadPlanTest {
	private static final Pos START = new Pos(0, 1, 0);

	/** Open for the first two steps to the east, then stone. */
	private final TestGround ground = new TestGround(TestGround.STONE, 20).fill(START, new Pos(2, 2, 0), TestGround.AIR);
	private final RoadPlan plan = east(5);

	@Test
	void walksTheStepsBeforeTheFirstOneToDig() {
		assertEquals(new Next.Walk(List.of(at(1), at(2))), plan.next(ground, START));
		assertEquals(new Next.Walk(List.of(at(2))), plan.next(ground, at(1)), "from the middle of the road");
	}

	@Test
	void digsOneBlockWhereTheStepBegins() {
		assertEquals(new Next.Dig(at(3).up(1)), plan.next(ground, at(2)));
		ground.set(at(3).up(1), TestGround.AIR);
		assertEquals(new Next.Dig(at(3)), plan.next(ground, at(2)));
	}

	@Test
	void digsWhatHasComeDownAgain() {
		ground.set(at(1), TestGround.GRAVEL);
		assertEquals(new Next.Dig(at(1)), plan.next(ground, START));
	}

	@Test
	void walksToTheEndWhenNothingIsLeftToDig() {
		ground.fill(START, at(5).up(1), TestGround.AIR);
		assertEquals(new Next.Walk(List.of(at(1), at(2), at(3), at(4), at(5))), plan.next(ground, START));
	}

	@Test
	void usesOnlyTheBeginningOfARoad() {
		ground.fill(START, at(12).up(1), TestGround.AIR);
		assertEquals(RoadPlan.STEPS, assertInstanceOf(Next.Walk.class, east(12).next(ground, START)).route().size());
	}

	@Test
	void looksAgainWhenAStepIsNotPossibleAnyMore() {
		ground.set(at(2).down(1), TestGround.AIR);
		assertEquals(new Next.LookAgain(), plan.next(ground, START));
	}

	@Test
	void looksAgainWhenDragonsBreathComesOntoTheRoad() {
		ground.breathing(at(2));
		assertEquals(new Next.LookAgain(), plan.next(ground, START));
	}

	@Test
	void looksAgainWhenThePlayerIsAwayFromOrAtTheEndOfTheRoad() {
		assertEquals(new Next.LookAgain(), plan.next(ground, new Pos(1, 1, 2)));
		assertEquals(new Next.LookAgain(), plan.next(ground, at(5)));
	}

	@Test
	void whoLeanedOutToPlaceABlockWalksBackOntoTheRoad() {
		assertEquals(new Next.Walk(List.of(at(1))), plan.next(ground, new Pos(1, 1, 1)));
		assertEquals(new Next.LookAgain(), plan.next(ground, new Pos(4, 1, 1)), "not where it would have to dig for that");
		ground.set(at(1).down(1), TestGround.AIR).carrying(1);
		assertEquals(new Next.LookAgain(), plan.next(ground, new Pos(1, 1, 1)), "nor to place a floor");
	}

	@Test
	void placesTheFloorAfterTheDigging() {
		ground.set(at(1).down(1), TestGround.AIR).set(at(1), TestGround.STONE).carrying(1);
		assertEquals(new Next.Dig(at(1)), plan.next(ground, START));
		ground.set(at(1), TestGround.AIR);
		assertEquals(new Next.Place(at(1).down(1)), plan.next(ground, START));
	}

	@Test
	void walksAsFarAsThereIsAFloor() {
		ground.set(at(2).down(1), TestGround.AIR).carrying(1);
		assertEquals(new Next.Walk(List.of(at(1))), plan.next(ground, START));
	}

	@Test
	void placesTheFloorAheadAfterTheOtherSides() {
		TestGround air = TestGround.air(20, START).carrying(100);
		List<Pos> placed = new ArrayList<>();
		while (plan.next(air, START) instanceof Next.Place(Pos block)) {
			placed.add(block);
			air.set(block, TestGround.STONE);
		}
		assertEquals(4, placed.size());
		assertEquals(at(1).down(1), placed.getLast());
	}

	@Test
	void placesWhatItSeesFromTheMiddleBeforeItLeansOut() {
		TestGround bridge = TestGround.air(20, START).fill(new Pos(0, 0, -1), new Pos(0, 0, 1), TestGround.STONE)
			.set(at(1).down(1), TestGround.STONE).carrying(100);
		List<Pos> placed = new ArrayList<>();
		while (east(1).next(bridge, at(1)) instanceof Next.Place(Pos block)) {
			placed.add(block);
			bridge.set(block, TestGround.STONE);
		}
		assertEquals(3, placed.size());
		assertEquals(at(2).down(1), placed.getLast(), "the other two are beside the sides of the place before");
	}

	@Test
	void digsThePlantsThatHideWhereToPlace() {
		ground.set(at(1).down(1), TestGround.AIR).fill(START, at(1).up(1), TestGround.VINE).carrying(1);
		List<Pos> dug = new ArrayList<>();
		while (plan.next(ground, START) instanceof Next.Dig(Pos plant)) {
			dug.add(plant);
			ground.set(plant, TestGround.AIR);
		}
		assertEquals(List.of(START.up(1), START, at(1).up(1), at(1)), dug);
		assertEquals(new Next.Place(at(1).down(1)), plan.next(ground, START));
	}

	@Test
	void placesTheBlockWhenAPlantCannotBeDug() {
		ground.set(at(1).down(1), TestGround.AIR).carrying(1);
		ground.set(START, new TestGround.Block(Cell.OPEN, new Material(true, false, false, false, Material.UNBREAKABLE)));
		assertEquals(new Next.Place(at(1).down(1)), plan.next(ground, START));
	}

	@Test
	void placesTheBlockIntoGrass() {
		TestGround grass = TestGround.flat(20).set(at(1), TestGround.GRASS).carrying(1);
		assertEquals(new Next.Place(at(1)), up().next(grass, START));
	}

	@Test
	void keepsThePartialBlockItStandsOn() {
		TestGround soulSand = TestGround.flat(20).set(START, TestGround.SOUL_SAND).carrying(1);
		assertEquals(new Next.Place(at(1)), up().next(soulSand, START));
	}

	@Test
	void aWalkStopsWhereTheSidesNeedBlocks() {
		assertEquals(new Next.Walk(List.of(at(1), at(2))), plan.next(ridge(), START), "at the third place both sides drop");
		assertInstanceOf(Next.Place.class, plan.next(ridge(), at(2)));
	}

	@Test
	void placesTheSidesAtTheEndOfTheRoad() {
		assertInstanceOf(Next.Place.class, plan.next(ridge(), at(5)));
	}

	@Test
	void withoutBlocksItWalksOnBesideADrop() {
		assertEquals(new Next.Walk(List.of(at(1), at(2), at(3), at(4), at(5))), plan.next(ridge().carrying(0), START));
	}

	@Test
	void whatIsLeftToDigIsWhatIsStillThere() {
		RoadPlan tunnel = new RoadPlan(List.of(step(1), step(2), digging(3), digging(4)), Trip.begin(START, at(20)));
		assertEquals(new RoadPlan.Left(List.of(at(3).up(1), at(3), at(4).up(1), at(4)), List.of(), List.of(at(1), at(2))), tunnel.left(ground, START));
		ground.set(at(3).up(1), TestGround.AIR);
		assertEquals(new RoadPlan.Left(List.of(at(3), at(4).up(1), at(4)), List.of(), List.of(at(2))), tunnel.left(ground, at(1)), "from the middle of the road");
		assertEquals(new RoadPlan.Left(List.of(at(3), at(4).up(1), at(4)), List.of(), List.of()), tunnel.left(ground, new Pos(1, 1, 1)),
			"all of it beside the road, but nothing to walk");
	}

	@Test
	void whatIsLeftToPlaceIsWhatIsNotThereYetAndEachPlaceOnce() {
		Pos floor = at(1).down(1);
		Pos side = floor.offset(0, 0, 1);
		Pos next = at(2).down(1);
		RoadPlan bridge = new RoadPlan(List.of(new Step(START, at(1), List.of(), List.of(floor), List.of(side, next), 0, 0),
			new Step(at(1), at(2), List.of(), List.of(next), List.of(), 0, 0)), Trip.begin(START, at(20)));
		TestGround air = TestGround.air(20, START).carrying(100);
		assertEquals(new RoadPlan.Left(List.of(), List.of(floor, side, next), List.of()), bridge.left(air, START));
		air.set(floor, TestGround.STONE);
		assertEquals(new RoadPlan.Left(List.of(), List.of(side, next), List.of(at(1))), bridge.left(air, START), "it can walk as far as there is a floor");
		assertEquals(new RoadPlan.Left(List.of(), List.of(side, next), List.of()), bridge.left(air, at(1)), "the sides are placed from there");
		air.set(side, TestGround.STONE).set(next, TestGround.STONE);
		assertEquals(new RoadPlan.Left(List.of(), List.of(), List.of(at(2))), bridge.left(air, at(1)));
	}

	@Test
	void sidesThatWillNotBePlacedAreNotLeft() {
		Pos north = at(1).offset(0, -1, -1);
		Pos south = at(1).offset(0, -1, 1);
		RoadPlan road = new RoadPlan(List.of(new Step(START, at(1), List.of(), List.of(), List.of(north, south), 0, 0), step(2)), Trip.begin(START, at(20)));
		TestGround ridge = TestGround.air(20, START).fill(at(1).down(1), at(2).down(1), TestGround.STONE).carrying(100);
		assertEquals(new RoadPlan.Left(List.of(), List.of(north, south), List.of(at(1))), road.left(ridge, START));
		ridge.set(north, TestGround.TORCH);
		assertEquals(new RoadPlan.Left(List.of(), List.of(south), List.of(at(1))), road.left(ridge, START), "where no block can be placed");
		assertEquals(new RoadPlan.Left(List.of(), List.of(), List.of(at(1), at(2))), road.left(ridge.carrying(0), START), "without blocks the road goes on");
	}

	@Test
	void knowsThePlaceBefore() {
		assertEquals(at(1), plan.before(at(2)));
		assertNull(plan.before(START));
	}

	@Test
	void onADetourItUsesTheRoadUntilItIsNearerThanEver() {
		ground.fill(START, at(12).up(1), TestGround.AIR);
		RoadPlan detour = east(12, Trip.begin(START, at(20)).at(at(9)));
		assertEquals(at(RoadPlan.STEPS), assertInstanceOf(Next.Walk.class, detour.next(ground, START)).route().getLast(), "in two walks");
		assertEquals(new Next.Walk(List.of(at(9), at(10))), detour.next(ground, at(RoadPlan.STEPS)));
	}

	@Test
	void aBlockBelowIsSeenFromTheMiddleToo() {
		for (Pos side : List.of(new Pos(1, 0, -1), new Pos(1, 0, 1), new Pos(2, 0, 0))) {
			TestGround pool = TestGround.air(20, START).set(at(1).down(1), TestGround.STONE).set(side, TestGround.LAVA)
				.set(side.down(1), TestGround.STONE).carrying(100);
			assertEquals(new Next.Place(side), east(1).next(pool, at(1)));
		}
	}

	/** The place so many blocks to the east of the start. */
	private static Pos at(int x) {
		return START.offset(x, 0, 0);
	}

	/** Flat ground that is only as wide as the road from the third place of it on. */
	private static TestGround ridge() {
		return TestGround.flat(20).fill(new Pos(2, 0, -20), new Pos(20, 0, 20), TestGround.AIR)
			.fill(new Pos(2, 0, 0), new Pos(20, 0, 0), TestGround.STONE).carrying(100);
	}

	/** One step up to the east. */
	private static RoadPlan up() {
		return new RoadPlan(List.of(new Step(START, at(1).up(1), List.of(), List.of(), List.of(), 0, 0)), Trip.begin(START, at(1).up(1)));
	}

	/** A road straight to the east. */
	private static RoadPlan east(int steps) {
		return east(steps, Trip.begin(START, at(20)));
	}

	private static RoadPlan east(int steps, Trip trip) {
		List<Step> road = new ArrayList<>();
		for (int x = 1; x <= steps; x++) road.add(step(x));
		return new RoadPlan(road, trip);
	}

	/** The step to the east that ends at x. */
	private static Step step(int x) {
		return new Step(at(x - 1), at(x), List.of(), List.of(), List.of(), 0, 0);
	}

	/** The same, with the room for the player to dig. */
	private static Step digging(int x) {
		return new Step(at(x - 1), at(x), List.of(at(x).up(1), at(x)), List.of(), List.of(), 0, 0);
	}
}
