package wayfarer.core.nav;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Ground.Column;
import wayfarer.core.nav.Ground.Landing;
import wayfarer.core.nav.Ground.Side;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player stands on a floor at height 0, with the feet in {@link #FEET}, and something is in the column to the east. */
class GroundTest {
	private static final Pos FEET = new Pos(0, 1, 0);

	@Test
	void isFreeWhereTheyWalkOrFall() {
		assertColumn(Side.FREE, new Pos(1, 1, 0), 1, flat());
		assertColumn(Side.FREE, new Pos(1, 1, 0), 1.5, flat().set(1, 1, 0, Cell.floor(0.5)));
		assertColumn(Side.FREE, new Pos(1, -2, 0), -2, new TestGrid(-5, 5).set(0, 0, 0, Cell.SOLID).set(1, -3, 0, Cell.SOLID));
		assertEquals(new Column(Side.FREE, FEET, 1, Gap.WHOLE), new Ground(flat()).column(FEET, 0, 0), "where they are");
	}

	@Test
	void isAClimbWhenTheyHaveToJump() {
		assertColumn(Side.CLIMB, new Pos(1, 2, 0), 2, flat().set(1, 1, 0, Cell.SOLID));
	}

	@Test
	void isAWallWhenItIsTooHighOrThereIsNoRoom() {
		assertColumn(Side.WALL, null, Double.POSITIVE_INFINITY, flat().column(1, 1, 0, 2));
		assertColumn(Side.WALL, null, Double.POSITIVE_INFINITY, flat().set(1, 1, 0, Cell.SOLID).set(1, 3, 0, Cell.SOLID));
	}

	@Test
	void isDangerWhenItHurtsOrIsTooDeep() {
		assertColumn(Side.DANGER, null, Double.NEGATIVE_INFINITY, flat().set(1, 1, 0, Cell.HARMFUL));
		assertColumn(Side.DANGER, null, Double.NEGATIVE_INFINITY, flat().set(1, 0, 0, Cell.HARMFUL));
		assertColumn(Side.DANGER, null, Double.NEGATIVE_INFINITY, new TestGrid(-5, 5).set(0, 0, 0, Cell.SOLID).set(1, -4, 0, Cell.SOLID));
	}

	@Test
	void isDangerWhereThereIsNoWayBackUp() {
		TestGrid two = new TestGrid(-5, 5).set(0, 0, 0, Cell.SOLID).set(1, -2, 0, Cell.SOLID);
		assertEquals(Side.FREE, new Ground(two).column(FEET, 1, 0).side());
		assertEquals(Side.DANGER, Ground.andBack(two).column(FEET, 1, 0).side());
		assertEquals(Side.FREE, Ground.andBack(new TestGrid(-5, 5).set(0, 0, 0, Cell.SOLID).set(1, -1, 0, Cell.SOLID)).column(FEET, 1, 0).side());
	}

	@Test
	void isDangerWhereSomethingElseHurts() {
		Pos east = new Pos(1, 1, 0);
		assertColumn(Side.DANGER, null, Double.NEGATIVE_INFINITY, flat().hurting(east));
		assertColumn(Side.FREE, east, 1, flat().hurting(east).hurting(FEET));
	}

	@Test
	void isDangerWhereDragonsBreathIsUnlessTheyAreInItAlready() {
		Pos east = new Pos(1, 1, 0);
		assertColumn(Side.DANGER, null, Double.NEGATIVE_INFINITY, flat().breathing(east));
		assertColumn(Side.FREE, east, 1, flat().breathing(east, FEET));
	}

	@Test
	void isAvoidedWhenItDoesNotHurt() {
		for (Cell avoided : List.of(Cell.WATER, Cell.WATERFALL, Cell.AVOID)) {
			assertColumn(Side.AVOIDED, null, Double.NEGATIVE_INFINITY, flat().set(1, 1, 0, avoided));
			assertColumn(Side.AVOIDED, null, Double.NEGATIVE_INFINITY, flat().set(1, 0, 0, avoided));
		}
		assertFalse(new Ground(flat().set(1, 1, 0, Cell.AVOID)).isClear(FEET, 0.5, 0.5, new Pos(2, 1, 0)));
	}

	/** For whoever would rather fall than be struck: a fall from up to 23 blocks leaves some of 20 health or just none. */
	@Test
	void isADropWhereTheFallHurtsAndTheFloorDoesNot() {
		assertDrop(Side.FREE, 3, Cell.SOLID);
		assertDrop(Side.DROP, 4, Cell.SOLID);
		assertDrop(Side.DROP, 23, Cell.SOLID);
		assertDrop(Side.DANGER, 24, Cell.SOLID);
		assertDrop(Side.DANGER, 4, Cell.HARMFUL);
		assertDrop(Side.DANGER, 4, Cell.WATER);
		TestGrid drop = drop(4, Cell.SOLID);
		assertEquals(new Column(Side.DROP, new Pos(1, -3, 0), -3, Gap.WHOLE), Ground.withDrops(drop).column(FEET, 1, 0));
		assertEquals(FEET.down(4), Ground.withDrops(TestGrid.flat(-5, 5, -4)).below(FEET));
		assertFalse(Ground.withDrops(drop.set(2, 0, 0, Cell.SOLID)).isClear(FEET, 0.5, 0.5, new Pos(1, -3, 0)), "no way leads down there");
	}

	private static void assertDrop(Side side, int blocks, Cell floor) {
		assertEquals(side, Ground.withDrops(drop(blocks, floor)).column(FEET, 1, 0).side(), blocks + " blocks");
	}

	/** The column to the east is that much deeper. */
	private static TestGrid drop(int blocks, Cell floor) {
		return new TestGrid(-5, 5).set(0, 0, 0, Cell.SOLID).set(1, -blocks, 0, floor);
	}

	@Test
	void theEdgeHoldsThemUpUntilAllOfTheBodyIsOverTheDrop() {
		Ground ground = Ground.withDrops(drop(4, Cell.SOLID));
		assertEquals(FEET, ground.onward(FEET, 1.2, 0.5));
		assertEquals(new Pos(1, -3, 0), ground.onward(FEET, 1.4, 0.5));
	}

	@Test
	void theEdgeHoldsThemUpAboveAStepDownToo() {
		for (int blocks = 1; blocks <= 3; blocks++) {
			Ground ground = new Ground(drop(blocks, Cell.SOLID));
			assertEquals(FEET, ground.onward(FEET, 1.2, 0.5), blocks + " blocks");
			assertEquals(new Pos(1, 1 - blocks, 0), ground.onward(FEET, 1.4, 0.5), blocks + " blocks");
		}
	}

	@Test
	void findsThePlaceBelowOneInTheAir() {
		Ground ground = new Ground(flat());
		assertEquals(FEET, ground.below(FEET));
		assertEquals(FEET, ground.below(FEET.up(3)));
		assertNull(ground.below(FEET.up(4)), "they would be hurt");
	}

	@Test
	void followsTheFeetFromBlockToBlock() {
		Ground ground = new Ground(flat().set(1, 1, 0, Cell.SOLID).column(-1, 1, 0, 2));
		assertEquals(new Pos(1, 2, 0), ground.onward(FEET, 1.5, 0.5));
		assertEquals(new Pos(1, 2, 0), ground.onward(FEET.up(2), 1.5, 0.5), "from above the ground");
		assertNull(ground.onward(FEET, -0.5, 0.5), "a wall");
		assertNull(ground.onward(FEET.up(9), 1.5, 0.5), "too deep a fall");
	}

	/** From x = 3 on there is no ground. */
	@Test
	void whoIsThrownFallsOverAnEdgeUnlessAWallStopsThem() {
		TestGrid edge = edge(3);
		assertEquals(0, thrown(edge, 0.5, 1, 2));
		assertEquals(Double.POSITIVE_INFINITY, thrown(edge, 0.5, 1, 3));
		assertEquals(Double.POSITIVE_INFINITY, thrown(edge, 0.5, 1, 9));
		assertEquals(0, thrown(edge, 0.5, -1, 3));
		assertEquals(0, thrown(edge.column(2, 1, 0, 2), 0.5, 1, 3));
		assertEquals(List.of(), new Ground(edge).whenThrown(FEET.up(9), 0.5, 0.5, 1, 0, 3, 0), "who is that high up falls anyway");
	}

	/** The edge is right behind them, so that only a part of the body is over it after each block. */
	@Test
	void whoIsThrownOverAnEdgeRightBesideThemIsOverItAltogether() {
		assertEquals(List.of(new Landing(1, Double.POSITIVE_INFINITY)), whole(new Ground(edge(1)).whenThrown(FEET, 0.2, 0.5, 1, 0, 3, 0).getFirst()));
	}

	/** To the north of where they come down, the ground is 6 blocks deeper. */
	@Test
	void whoIsThrownFallsWithAsMuchOfTheBodyAsIsOverIt() {
		TestGrid beside = flat().set(1, 0, -1, Cell.OPEN).set(1, -6, -1, Cell.SOLID);
		List<Landing> falls = new Ground(beside).whenThrown(FEET, 0.5, 0.15, 1, 0, 1, 0).getFirst();
		assertEquals(1, falls.size());
		assertEquals(0.25, falls.getFirst().likely(), 1e-9);
		assertEquals(3, falls.getFirst().damage());
	}

	/** Water, a cobweb or a fence does not hurt, but lava and what is not known may. */
	@Test
	void whoIsThrownDoesNotCareAboutWhatTheyOnlyAvoid() {
		for (Cell avoided : List.of(Cell.WATER, Cell.WATERFALL, Cell.AVOID, Cell.PORTAL)) {
			TestGrid grid = flat().set(2, 1, 0, avoided);
			assertEquals(0, thrown(grid, 0.5, 1, 3));
			assertTrue(new Ground(grid).danger(new Pos(1, 1, 0), 1.8, 0.5, false) > 0, "but does not walk into it");
		}
		for (Cell harmful : List.of(Cell.HARMFUL, Cell.UNLOADED)) assertEquals(Double.POSITIVE_INFINITY, thrown(flat().set(2, 1, 0, harmful), 0.5, 1, 3));
	}

	/** Vanilla: the first 3 blocks from where the fall begins are free. */
	@Test
	void aFallCostsAsMuchAsItIsDeep() {
		assertEquals(0, thrown(edge(1).set(1, -3, 0, Cell.SOLID), 0.5, 1, 1));
		assertEquals(1, thrown(edge(1).set(1, -4, 0, Cell.SOLID), 0.5, 1, 1));
		assertEquals(5, thrown(edge(1).set(1, -8, 0, Cell.SOLID), 0.5, 1, 1));
		assertEquals(4, thrown(edge(1).set(1, -7, 0, Cell.floor(0.75)), 0.5, 1, 1), "onto a floor of less than a block");
		assertEquals(5, thrown(edge(1).set(1, -8, 0, Cell.AVOID), 0.5, 1, 1), "onto a fence");
		assertEquals(0, thrown(edge(1).set(1, -8, 0, Cell.WATER), 0.5, 1, 1), "into water");
		assertEquals(0, thrown(edge(1).set(1, -8, 0, Cell.SOLID).set(1, -6, 0, Cell.climbable(0, 1)), 0.5, 1, 1), "onto a ladder");
		assertEquals(Double.POSITIVE_INFINITY, thrown(edge(1).set(1, -8, 0, Cell.HARMFUL), 0.5, 1, 1), "into lava");
		assertEquals(Double.POSITIVE_INFINITY, thrown(edge(1).set(1, -8, 0, Cell.SOLID).hurting(new Pos(1, -7, 0)), 0.5, 1, 1), "onto something else that hurts");
		assertEquals(2, new Ground(edge(1).set(1, -3, 0, Cell.SOLID)).whenThrown(FEET, 0.5, 0.5, 1, 0, 1, 2).getFirst().getFirst().damage(), "thrown 2 blocks up first");
	}

	@Test
	void whomNoFallHurtsCanBeThrownAnywhere() {
		assertEquals(0, thrown(edge(1).set(1, -8, 0, Cell.SOLID).withoutFallDamage(), 0.5, 1, 1));
	}

	/** There is a hole behind a step up, on which they come down. Seen from there it is a block deeper, but they began to fall below it. */
	@Test
	void whoIsThrownOntoAStepFliesOnFromThere() {
		TestGrid step = flat().set(1, 1, 0, Cell.SOLID).set(2, 0, 0, Cell.OPEN).set(2, -4, 0, Cell.SOLID);
		assertEquals(1, thrown(step, 0.5, 1, 2));
	}

	/** Without ground to the east from there on. */
	private static TestGrid edge(int from) {
		TestGrid edge = new TestGrid(-5, 5);
		for (int x = -5; x < from; x++) edge.set(x, 0, 0, Cell.SOLID).set(x, 0, 1, Cell.SOLID).set(x, 0, -1, Cell.SOLID);
		return edge;
	}

	/** The most that it costs whoever is thrown along x from the middle of the block. */
	private static double thrown(TestGrid grid, double z, int toX, int blocks) {
		return new Ground(grid).whenThrown(FEET, 0.5, z, toX, 0, blocks, 0).stream().flatMap(List::stream).mapToDouble(Landing::damage).max().orElse(0);
	}

	/** All that cost the same as one. */
	private static List<Landing> whole(List<Landing> falls) {
		assertEquals(1, falls.stream().map(Landing::damage).distinct().count());
		return List.of(new Landing(Math.round(falls.stream().mapToDouble(Landing::likely).sum() * 1e9) / 1e9, falls.getFirst().damage()));
	}

	@Test
	void theBodyTouchesWhatIsWithinHalfItsWidth() {
		Ground ground = new Ground(flat().column(1, 1, 0, 2));
		assertTrue(ground.touches(FEET, 0.71, 0.5, Side.WALL));
		assertFalse(ground.touches(FEET, 0.7, 0.5, Side.WALL), "right at it");
		assertFalse(ground.touches(FEET, 0.71, 0.5, Side.DANGER), "it is something else");
		assertTrue(ground.touches(FEET, 0.71, 1.2, Side.WALL), "at the corner");
	}

	@Test
	void theBodyRunsIntoWhatIsHigherThanItsFeet() {
		Ground step = new Ground(flat().set(1, 1, 0, Cell.SOLID));
		assertTrue(step.isBlocked(FEET, 0.71, 0.5, 1.9));
		assertFalse(step.isBlocked(FEET, 0.71, 0.5, 2));
		assertFalse(step.isBlocked(FEET, 0.7, 0.5, 1));
		assertTrue(new Ground(flat().column(1, 1, 0, 2)).isBlocked(FEET, 0.71, 0.5, 9), "a wall has no top that they get to");
	}

	@Test
	void theBodyLandsOnTheHighestFloorBelowIt() {
		Ground step = new Ground(flat().set(1, 1, 0, Cell.SOLID));
		assertEquals(2, step.floor(FEET, 0.71, 0.5, 2.3));
		assertEquals(1, step.floor(FEET, 0.71, 0.5, 1.9), "it is still beside the step");
		assertEquals(1, step.floor(FEET, 0.7, 0.5, 2.3));
		assertEquals(Double.NEGATIVE_INFINITY, step.floor(FEET, 0.7, 0.5, 0.5));
	}

	@Test
	void dangerIsThePartOfTheBodyOverIt() {
		Ground ground = new Ground(flat().set(1, 0, 0, Cell.HARMFUL));
		assertEquals(0, ground.danger(FEET, 0.7, 0.5, false), 1e-9);
		assertEquals(0.5, ground.danger(FEET, 1, 0.5, false), 1e-9);
		assertEquals(0.25, ground.danger(FEET, 1, 1, false), 1e-9, "at the corner");
	}

	@Test
	void aWayIsClearWithoutAWallOrDangerBesideIt() {
		Pos to = new Pos(3, 1, 3);
		assertTrue(isClear(flat(), to));
		assertTrue(isClear(flat().set(2, 0, 0, Cell.HARMFUL).column(0, 1, 2, 2), to), "it is not on the way");
		assertFalse(isClear(flat().set(2, 0, 1, Cell.HARMFUL), to), "the side of the body would be over it");
		assertFalse(isClear(flat().column(2, 1, 2, 2), to), "a wall");
		assertTrue(isClear(flat(), FEET), "they are there");
	}

	@Test
	void aWayIsClearOverStepsButNotToAnotherFloor() {
		TestGrid step = flat();
		for (int x = 2; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) step.set(x, 1, z, Cell.SOLID);
		}
		assertTrue(isClear(step, new Pos(4, 2, 0)));
		assertFalse(isClear(step, new Pos(4, 5, 0)), "it is above");
	}

	@Test
	void aWayIsLevelWithoutAStepUpOrDown() {
		Pos to = new Pos(3, 1, 3);
		assertTrue(isLevel(flat(), to));
		assertTrue(isLevel(flat().set(2, 0, 1, Cell.floor(0.9375)), to), "a dirt path");
		assertFalse(isLevel(flat().set(2, 0, 1, Cell.floor(0.875)), to), "soul sand");
		assertFalse(isLevel(flat().set(2, 1, 1, Cell.floor(0.125)), to), "up by as much");
		assertFalse(isLevel(flat().set(2, 1, 1, Cell.SOLID), to), "a step up");
		assertFalse(isLevel(flat().set(2, 0, 1, Cell.OPEN).set(2, -1, 1, Cell.SOLID), to), "a step down");
		assertFalse(isLevel(flat().column(2, 1, 1, 2), to), "a wall");
		assertFalse(isLevel(flat().set(2, 0, 1, Cell.HARMFUL), to), "danger");
		assertTrue(isLevel(flat().set(3, 0, 1, Cell.HARMFUL), to), "danger beside it");
		assertTrue(isLevel(flat().set(2, 0, 1, Cell.HOT), to), "a floor that burns");
		assertFalse(isLevel(flat(), to.up(1)), "above the ground");
	}

	/** On the edge of the carpet, the feet are an eighth of a block above the dirt path. */
	@Test
	void aWayIsNotLevelOverWhatIsHardlyHigherAndHardlyLower() {
		Pos to = new Pos(3, 1, 3);
		assertTrue(isLevel(flat().set(1, 1, 1, Cell.floor(0.0625)), to), "a carpet");
		assertFalse(isLevel(flat().set(1, 1, 1, Cell.floor(0.0625)).set(2, 0, 2, Cell.floor(0.9375)), to), "and a dirt path");
	}

	/** On the way to the middle of 3, 3, a corner of the body gets 0.16 blocks into the column at 1, 0. */
	@Test
	void aWayIsNotLevelThroughTheCornerOfABlock() {
		Pos to = new Pos(3, 1, 3);
		Ground corner = new Ground(flat().set(1, 1, 0, Cell.HARMFUL));
		assertFalse(corner.isLevel(FEET, 0.35, 0.68, to, 0));
		assertTrue(corner.isLevel(FEET, 0.35, 1.1, to, 0), "past it");
	}

	@Test
	void whatTheBodyIsOverNowBelongsToTheWay() {
		Ground ground = new Ground(flat().set(-1, 0, 0, Cell.HARMFUL));
		Pos east = new Pos(3, 1, 0);
		assertFalse(ground.isLevel(FEET, 0.29, 0.5, east, 0));
		assertTrue(ground.isLevel(FEET, 0.3, 0.5, east, 0), "right beside it");
		assertFalse(ground.isLevel(FEET, 0.29, 0.5, FEET, 0), "a way to where they are");
		Pos there = new Pos(3, 1, 3);
		assertTrue(new Ground(flat().set(0, 1, 0, Cell.HARMFUL)).isLevel(there, 3.5, 3.5, there, 0.3), "right where they are");
	}

	@Test
	void aWayIsOpenWithoutDangerBesideIt() {
		Pos to = new Pos(3, 1, 3);
		assertTrue(isOpen(flat(), to, 0));
		assertFalse(isOpen(flat().set(2, 1, 1, Cell.floor(0.5)), to, 0), "it is not level");
		assertFalse(isOpen(flat().set(3, 0, 1, Cell.HARMFUL), to, 0), "fire");
		assertFalse(isOpen(flat().set(3, 0, 1, Cell.OPEN), to, 0), "a deep drop");
		assertFalse(isOpen(flat().set(2, 0, 2, Cell.HOT), to, 0), "a floor that burns below it");
		assertTrue(isOpen(flat().set(3, 0, 1, Cell.HOT), to, 0), "one that burns beside it");
		assertFalse(isOpen(flat().hurting(new Pos(3, 1, 1)), to, 0), "something that is no block");
		assertTrue(isOpen(flat().set(3, 1, 0, Cell.HARMFUL), new Pos(1, 1, 3), 0), "it is far enough away");
	}

	@Test
	void aWayIsOpenOnlyWithTheRoomThatItNeeds() {
		TestGrid wall = flat().column(1, 1, 1, 2);
		Pos east = new Pos(3, 1, 0);
		assertTrue(isOpen(wall, east, 0.2), "right at the wall");
		assertFalse(isOpen(wall, east, 0.21));
		Pos south = new Pos(0, 1, 3);
		assertTrue(isOpen(wall, south, 0.2), "on the other side");
		assertFalse(isOpen(wall, south, 0.21));
		assertTrue(isOpen(flat().column(-1, 1, 0, 2).column(4, 1, 0, 2), east, 0.3), "none behind it or past its end");
		assertTrue(isOpen(flat().column(0, 1, -1, 2).column(0, 1, 4, 2), south, 0.3), "nor on this one");
	}

	/** Seen along the way, the middles of the wall and of the body are 1.41 blocks apart, and 1.13 when they touch. */
	@Test
	void aWayAtAnAngleHasRoomOnBothSides() {
		Pos to = new Pos(3, 1, 3);
		for (Pos wall : List.of(new Pos(2, 1, 0), new Pos(0, 1, 2))) {
			assertTrue(isOpen(flat().column(wall.x(), 1, wall.z(), 2), to, 0.28), "beside " + wall);
			assertFalse(isOpen(flat().column(wall.x(), 1, wall.z(), 2), to, 0.29), "beside " + wall);
		}
	}

	/** The leaf is on the south side of the column to the east. The body gets there from 0.7 on, and to the leaf from 0.5125 on. */
	@Test
	void theLeafOfADoorIsAWallAndTheRestOfItsColumnIsFree() {
		Ground ground = new Ground(flat().door(1, 1, 0, 0, 1));
		assertEquals(new Column(Side.FREE, new Pos(1, 1, 0), 1, new Gap(0, 0, 1, 13.0 / 16)), ground.column(FEET, 1, 0));
		assertFalse(ground.touches(FEET, 0.9, 0.51, Side.WALL), "beside it");
		assertTrue(ground.touches(FEET, 0.9, 0.52, Side.WALL));
		assertFalse(ground.touches(FEET, 0.7, 0.52, Side.WALL), "not in that column yet");
		assertFalse(ground.isBlocked(FEET, 0.9, 0.51, 1));
		assertTrue(ground.isBlocked(FEET, 0.9, 0.52, 1));
		assertEquals(1, ground.floor(FEET, 0.9, 0.52, 1), "the leaf holds nobody up");
	}

	@Test
	void theLeafIsAWallOnWhicheverSideItIs() {
		for (Pos leaf : FEET.beside()) {
			Ground ground = new Ground(flat().door(0, 1, 0, leaf.x(), leaf.z()));
			for (Pos side : FEET.beside()) {
				assertEquals(side.equals(leaf), ground.touches(FEET, 0.5 + 0.02 * side.x(), 0.5 + 0.02 * side.z(), Side.WALL), "toward " + side + ", leaf at " + leaf);
			}
		}
	}

	@Test
	void aStraightWayLeadsThroughNoDoorway() {
		Pos to = new Pos(3, 1, 3);
		TestGrid onIt = flat().door(1, 1, 1, 0, 1);
		assertFalse(isClear(onIt, to));
		assertFalse(isLevel(onIt, to));
		assertFalse(isOpen(onIt, to, 0));
		assertFalse(isClear(flat().door(0, 1, 0, 0, 1), to), "from inside one");
		TestGrid beside = flat().door(3, 1, 0, 0, 1);
		assertTrue(isClear(beside, to));
		assertTrue(isLevel(beside, to));
		assertTrue(isOpen(beside, to, 0));
	}

	@Test
	void aDoorwayKeepsNobodyOutOfWhatIsUnderIt() {
		assertFalse(isOpen(flat().door(3, 1, 1, 1, 0).set(3, 0, 1, Cell.HARMFUL), new Pos(3, 1, 3), 0));
	}

	private static boolean isLevel(Grid grid, Pos to) {
		return new Ground(grid).isLevel(FEET, 0.5, 0.5, to, 0);
	}

	private static boolean isOpen(Grid grid, Pos to, double room) {
		return new Ground(grid).isOpen(FEET, 0.5, 0.5, to, room);
	}

	private static boolean isClear(Grid grid, Pos to) {
		return new Ground(grid).isClear(FEET, 0.5, 0.5, to);
	}

	private static TestGrid flat() {
		return TestGrid.flat(-5, 5, 0);
	}

	private static void assertColumn(Side side, Pos feet, double floor, Grid grid) {
		assertEquals(new Column(side, feet, floor, Gap.WHOLE), new Ground(grid).column(FEET, 1, 0));
	}
}
