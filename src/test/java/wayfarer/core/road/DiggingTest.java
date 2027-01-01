package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiggingTest {
	private static final Pos START = new Pos(0, 1, 0);
	/** The neighbor to the east on the same height. */
	private static final Pos EAST = new Pos(1, 1, 0);

	/** All stone around a player at the start. */
	private final TestGround rock = TestGround.rock(5, START);

	@Test
	void whereNothingIsInTheWayItOnlyWalks() {
		Step step = step(TestGround.flat(5), EAST);
		assertEquals(List.of(), step.dig());
		assertEquals(0, step.digTicks());
	}

	@Test
	void theWalkTakesAsLongAsForGoto() {
		assertEquals(Moves.ticks(1), step(rock, EAST.up(1)).walkTicks());
		assertEquals(Moves.ticks(0), step(rock, EAST).walkTicks());
		assertEquals(Moves.ticks(-1), step(rock, EAST.down(1)).walkTicks());
	}

	@Test
	void digsTheRoomForTheBodyFromTheTopDown() {
		assertEquals(List.of(EAST.up(1), EAST), step(rock, EAST).dig());
		rock.set(EAST.up(1), TestGround.AIR);
		assertEquals(List.of(EAST), step(rock, EAST).dig(), "only what is in the way");
	}

	@Test
	void onTheWayUpItDigsAboveTheHeadFirst() {
		assertEquals(List.of(START.up(2), EAST.up(2), EAST.up(1)), step(rock, EAST.up(1)).dig());
	}

	@Test
	void onTheWayDownItDigsRoomForTheBodyAtTheHeightOfTheStart() {
		assertEquals(List.of(EAST.up(1), EAST, EAST.down(1)), step(rock, EAST.down(1)).dig());
	}

	@Test
	void aPartialFloorIsKept() {
		rock.set(EAST, TestGround.SOUL_SAND);
		assertEquals(List.of(START.up(2), EAST.up(2), EAST.up(1)), step(rock, EAST).dig());
	}

	@Test
	void goesUpAndDownAsFarAsAJump() {
		assertEquals(List.of(EAST.up(1), EAST, EAST.down(1)), targets(rock));
	}

	@Test
	void whatIsWithinAJumpDependsOnTheHeightOfTheFeet() {
		rock.set(START, TestGround.SOUL_SAND);
		assertEquals(List.of(EAST.up(2), EAST.up(1), EAST), targets(rock));
	}

	@Test
	void goesDownOntoAPartialFloorAsFarAsAJump() {
		rock.set(EAST.down(2), TestGround.SOUL_SAND);
		assertEquals(List.of(EAST.up(1), EAST, EAST.down(2)), targets(rock));
	}

	@Test
	void theLowSideOfStairsIsHalfABlockLower() {
		rock.set(START, floor(0.5)).set(EAST.up(1), floor(Cell.stairs(-1, 0)));
		assertTrue(targets(rock).contains(EAST.up(2)), "1.5 blocks up, and half a block less on that side");
		rock.set(EAST.up(1), floor(Cell.stairs(1, 0)));
		assertFalse(targets(rock).contains(EAST.up(2)), "from behind");
	}

	@Test
	void aPartialFloorCanBeTooHighForAJump() {
		rock.set(EAST.up(1), TestGround.SOUL_SAND);
		assertNull(step(rock, EAST.up(1)));
	}

	@Test
	void doesNotStepOffALedgeThatItCannotClimbAgain() {
		TestGround ground = TestGround.flat(5).set(0, 1, 0, TestGround.STONE).set(0, 2, 0, TestGround.STONE);
		assertEquals(List.of(), new Digging(ground).steps(START.up(2), false, _ -> true));
	}

	@Test
	void doesNotStepUpFromFarmlandThatTheWayBackWouldTrample() {
		rock.set(START, TestGround.FARMLAND);
		assertNull(step(rock, EAST.up(2)));
		assertNotNull(step(rock, EAST.up(1)), "onto ground as high as the farmland");
	}

	@Test
	void withoutAFloorAndWithoutBlocksThereIsNoStep() {
		assertStays(Obstacle.NO_BLOCKS, rock.set(EAST.down(1), TestGround.AIR), EAST);
	}

	@Test
	void placesAFloorOnceTheRoomIsDug() {
		Step step = step(rock.set(EAST.down(1), TestGround.AIR).carrying(1), EAST);
		assertEquals(List.of(EAST.up(1), EAST), step.dig());
		assertEquals(List.of(EAST.down(1)), step.floor());
	}

	@Test
	void aPlaceThatGetsAFloorNeedsAllOfItsSides() {
		TestGround air = TestGround.air(5, START);
		assertStays(Obstacle.NO_BLOCKS, air.carrying(3), EAST);
		Step step = step(air.carrying(4), EAST);
		assertEquals(Set.of(new Pos(2, 0, 0), new Pos(1, 0, 1), new Pos(1, 0, -1)), Set.copyOf(step.sides()), "there is a floor where it comes from");
	}

	@Test
	void ontoAFloorItGoesWithTooFewBlocksForTheSides() {
		assertEquals(3, step(TestGround.air(5, START).set(EAST.down(1), TestGround.STONE).carrying(1), EAST).sides().size());
	}

	@Test
	void aPlaceThatGetsItsFloorOnTheWayHasSteps() {
		TestGround air = new TestGround(TestGround.AIR, 5).carrying(100);
		assertEquals(4, new Digging(air).steps(START, true, side -> side.sameColumn(EAST) || side.sameColumn(new Pos(0, 1, 1))).size(),
			"on the same height and up, to two sides");
	}

	@Test
	void gravelOverOpenSpaceIsNoFloorWhereItDigs() {
		rock.set(EAST.down(1), TestGround.GRAVEL);
		assertNotNull(step(rock, EAST), "on stone");
		rock.set(EAST.down(2), TestGround.AIR);
		assertStays(Obstacle.LOOSE, rock, EAST);
		rock.set(EAST, TestGround.AIR).set(EAST.up(1), TestGround.AIR);
		assertNotNull(step(rock, EAST), "nothing changes when it is only walked over");
	}

	@Test
	void stoneOverOpenSpaceIsAFloor() {
		assertNotNull(step(rock.set(EAST.down(2), TestGround.AIR), EAST));
	}

	@Test
	void aPlaceWithoutAFloorHasNoSteps() {
		rock.set(START.down(1), TestGround.AIR);
		assertNull(step(rock, EAST));
		assertEquals(List.of(), targets(rock));
	}

	@Test
	void leavesOutTheColumnsThatAreNotAllowed() {
		for (Step step : new Digging(rock).steps(START, false, side -> !side.equals(EAST))) assertTrue(step.to().x() <= 0, "to " + step.to());
	}

	@Test
	void doesNotDigWhereTheWorldIsNotLoaded() {
		Digging digging = new Digging(TestGround.rock(0, START));
		assertEquals(List.of(), digging.steps(START, false, _ -> true));
		assertEquals(Set.of(Obstacle.NOT_LOADED), digging.obstacles());
	}

	@Test
	void doesNotDigWhatAPlayerMayHaveBuilt() {
		assertStays(Obstacle.NOT_NATURAL, rock.set(EAST, TestGround.PLANKS), EAST);
	}

	@Test
	void doesNotDigWhatThePlayerCannotBreak() {
		assertStays(Obstacle.UNBREAKABLE, rock.set(EAST, TestGround.TOO_HARD), EAST);
		assertStays(Obstacle.UNBREAKABLE, rock.set(EAST, TestGround.BEDROCK), EAST);
	}

	@Test
	void doesNotLetAFluidOut() {
		assertStays(Obstacle.FLUID, rock.set(EAST.offset(1, 0, 0), TestGround.LAVA), EAST);
	}

	@Test
	void doesNotLetAnythingFallOnThePlayer() {
		assertStays(Obstacle.LOOSE, rock.set(START.up(3), TestGround.GRAVEL), EAST.up(1));
	}

	@Test
	void whatFallsOnThePlayerDependsOnWhereTheyDigFrom() {
		Digging digging = new Digging(rock.set(EAST.up(2), TestGround.GRAVEL));
		assertNotNull(digging.step(START, EAST), "from the side");
		assertNull(digging.step(EAST.down(1), EAST.offset(1, 0, 0)), "from below");
	}

	@Test
	void whatComesDownBesideTheWayDoesNotMatter() {
		double nothing = step(rock, EAST).digTicks();
		rock.set(EAST.offset(0, 0, 1), TestGround.ANVIL).set(EAST.offset(0, -1, 1), TestGround.AIR);
		assertEquals(nothing, step(rock, EAST).digTicks());
	}

	@Test
	void doesNotTakeTheFloorFromUnderThePlayer() {
		rock.set(START.down(1), TestGround.GRAVEL).set(START.down(2), TestGround.AIR);
		assertStays(Obstacle.LOOSE, rock, EAST.down(1));
	}

	@Test
	void whatComesDownInTheWayMustBeAllowedToGoToo() {
		assertStays(Obstacle.NOT_NATURAL, rock.set(EAST.up(2), TestGround.ANVIL), EAST);
	}

	@Test
	void whatIsLooseAboveAPlaceIsGoneWhenThePlayerGetsThere() {
		TestGround gravel = rock.set(EAST.up(2), TestGround.GRAVEL).set(EAST.up(3), TestGround.GRAVEL);
		Pos next = EAST.offset(1, 1, 0);
		assertEquals(List.of(next.up(1), next), new Digging(gravel).step(EAST, next).dig(), "its room and the gravel were dug before");
	}

	@Test
	void whatFloatsInAPlaceIsGoneToo() {
		TestGround gravel = rock.set(EAST, TestGround.AIR).set(EAST.up(1), TestGround.GRAVEL);
		assertNotNull(new Digging(gravel).step(EAST, EAST.offset(1, 0, 0)), "it does not fall on the player there");
	}

	@Test
	void aBlockThatTakesLongerCostsMore() {
		double stone = step(rock, EAST).digTicks();
		rock.set(EAST, new TestGround.Block(Cell.SOLID, new Material(true, false, false, false, 17)));
		assertEquals(stone + 7, step(rock, EAST).digTicks());
	}

	@Test
	void eachBlockThatComesDownCostsMoreThanOneThatIsThereAlready() {
		double none = step(rock, EAST).digTicks();
		double one = step(rock.set(EAST.up(2), TestGround.GRAVEL), EAST).digTicks();
		double two = step(rock.set(EAST.up(3), TestGround.GRAVEL), EAST).digTicks();
		assertTrue(one > none * 1.5, "two blocks are there");
		assertEquals(one - none, two - one);
	}

	@Test
	void aFloorThatSomebodyCanStandOnCostsMore() {
		double inRock = step(rock, EAST).digTicks();
		rock.set(EAST.up(2), TestGround.AIR);
		assertEquals(inRock, step(rock, EAST).digTicks(), "one block of room above it");
		rock.set(EAST.up(3), TestGround.AIR);
		assertTrue(step(rock, EAST).digTicks() > inRock);
	}

	@Test
	void aFloorInTheRoomAboveAnotherOneCostsMore() {
		TestGround air = TestGround.air(5, START).carrying(100);
		double overNothing = step(air, EAST).digTicks();
		assertEquals(overNothing, step(air.set(EAST.down(5), TestGround.STONE), EAST).digTicks(), "three blocks of room are left");
		assertTrue(step(air.set(EAST.down(4), TestGround.STONE), EAST).digTicks() > overNothing);
	}

	@Test
	void doesNotStepIntoDragonsBreathButOutOfIt() {
		assertStays(Obstacle.BREATH, TestGround.flat(5).breathing(EAST), EAST);
		assertStays(Obstacle.BREATH, TestGround.rock(5, START).breathing(EAST), EAST);
		assertNotNull(step(TestGround.flat(5).breathing(EAST, START), EAST));
		assertNotNull(step(TestGround.flat(5).breathing(START), EAST));
	}

	@Test
	void goesOverAFloorThatBurnsButDownFromItOnlyWithHealthToSpare() {
		rock.set(START.down(1), TestGround.MAGMA).set(EAST.down(1), TestGround.MAGMA);
		assertEquals(List.of(EAST.up(1), EAST, EAST.down(1)), targets(rock));
		assertTrue(step(rock, EAST).walkTicks() > Moves.ticks(0), "they sneak there");
		assertEquals(List.of(EAST.up(1), EAST), targets(rock.withoutHealthToSpare()));
	}

	private static TestGround.Block floor(double top) {
		return floor(Cell.of("oak_slab", false, false, top));
	}

	private static TestGround.Block floor(Cell cell) {
		return new TestGround.Block(cell, TestGround.PLANKS.material());
	}

	private static Step step(TestGround ground, Pos to) {
		return new Digging(ground).step(START, to);
	}

	/** The places to the east that can be got to. */
	private static List<Pos> targets(TestGround ground) {
		return new Digging(ground).steps(START, false, side -> side.sameColumn(EAST)).stream().map(Step::to).toList();
	}

	/** Nobody can stand there whatever is dug around it. What goes away or nobody knows yet is no reason, nor is a floor to stand on. */
	@Test
	void whatMustStayInTheRoomAtATargetKeepsEveryRoadFromIt() {
		Pos target = new Pos(2, 1, 0);
		assertNull(KeptBlock.at(TestGround.rock(3, START), target), "stone");
		assertEquals(new KeptBlock(target, Obstacle.UNBREAKABLE), KeptBlock.at(TestGround.flat(3).set(target, TestGround.BEDROCK), target));
		assertEquals(new KeptBlock(target.up(1), Obstacle.NOT_NATURAL), KeptBlock.at(TestGround.flat(3).set(target.up(1), TestGround.PLANKS), target), "at the head");
		assertEquals(new KeptBlock(target, Obstacle.NOT_NATURAL),
			KeptBlock.at(TestGround.flat(3).set(target, TestGround.PLANKS).set(target.up(1), TestGround.BEDROCK), target), "the lowest");
		Pos inTheAir = target.up(5);
		assertEquals(new KeptBlock(inTheAir, Obstacle.NOT_NATURAL), KeptBlock.at(TestGround.flat(3).set(inTheAir, TestGround.PLANKS), inTheAir), "without a floor");
		assertNull(KeptBlock.at(TestGround.flat(3).set(target, TestGround.FARMLAND), target), "a partial floor");
		assertNull(KeptBlock.at(TestGround.flat(3).set(target, TestGround.LAVA), target), "lava");
		assertNull(KeptBlock.at(TestGround.flat(3).set(target, TestGround.TORCH), target), "a torch");
		assertNull(KeptBlock.at(TestGround.flat(3), new Pos(9, 1, 0)), "not loaded");
	}

	private static void assertStays(Obstacle why, TestGround ground, Pos to) {
		Digging digging = new Digging(ground);
		assertNull(digging.step(START, to));
		assertEquals(Set.of(why), digging.obstacles());
	}
}
