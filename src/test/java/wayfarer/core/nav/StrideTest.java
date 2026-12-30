package wayfarer.core.nav;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Stride.At;
import wayfarer.core.nav.Stride.Leg;
import wayfarer.core.nav.Stride.Result;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player stands in the middle of the block at 0 0 and looks south, on a floor at height 0, unless it says otherwise. */
class StrideTest {
	private static final Pos FEET = new Pos(0, 1, 0);
	private static final double PUSH = Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION);
	private static final double KEEP = Body.keep(true, Body.FRICTION);
	private static final int TICKS = 12;

	/** The game says 4.32 and 5.61 blocks a second at full speed; from a stand it is a little less. */
	@Test
	void walksAndSprintsAsFastAsVanilla() {
		assertEquals(0.5 + 12 * 0.216 - 0.26, end(flat(), Keys.FORWARD, false).z(), 0.01);
		assertEquals(0.5 + 12 * 0.2806 - 0.34, end(flat(), Keys.FORWARD, true).z(), 0.01);
	}

	/** They sprint for 4 ticks and then walk back. */
	@Test
	void goesOnWithOtherKeys() {
		Result way = Stride.of(new Ground(flat()), FEET, standing(), 0, List.of(new Leg(Keys.FORWARD, true, 4), new Leg(Keys.BACK, false, TICKS)));
		Result ahead = Stride.of(new Ground(flat()), FEET, standing(), Keys.FORWARD, 0, true, TICKS);
		assertEquals(TICKS, way.path().size());
		assertEquals(ahead.path().subList(0, 4), way.path().subList(0, 4));
		assertTrue(way.goes());
		double back = way.path().getLast().z() - way.path().get(TICKS - 2).z();
		assertEquals(-0.216, back, 0.01, "they walk and do not sprint any more");
	}

	@Test
	void slidesOnWithoutKeys() {
		Result way = of(flat(), moving(0.1, 0), Keys.NONE);
		assertEquals(0.5 + 0.1 / (1 - KEEP), way.path().getLast().x(), 0.001);
		assertFalse(way.goes());
	}

	@Test
	void isStoppedByAWallButSlidesAlongIt() {
		TestGrid wall = flat();
		for (int z = -8; z <= 8; z++) wall.column(1, 1, z, 2);
		assertEquals(0.5, end(wall, Keys.LEFT, false).x(), 0.21);
		At along = end(wall, Keys.FORWARD_LEFT, false);
		assertTrue(along.x() <= 0.7 && along.z() > 1.8, "at " + along);
		TestGrid ahead = flat();
		for (int x = -8; x <= 8; x++) ahead.column(x, 1, 1, 2);
		assertTrue(end(ahead, Keys.FORWARD, false).z() <= 0.7);
	}

	/** In a doorway to the south, with its leaf on the east side. */
	@Test
	void getsOutOfADoorwayButNotThroughItsLeaf() {
		TestGrid doorway = flat().door(0, 1, 0, 1, 0).column(1, 1, 0, 3).column(-1, 1, 0, 3);
		assertTrue(of(doorway, standing(), Keys.FORWARD).goes());
		assertEquals(end(flat(), Keys.FORWARD, false), end(doorway, Keys.FORWARD, false));
		assertEquals(end(flat(), Keys.BACK, false), end(doorway, Keys.BACK, false));
		assertEquals(0.5, end(doorway, Keys.LEFT, false).x(), 0.0125 + 1e-6, "the leaf");
		assertEquals(0.3, end(doorway, Keys.RIGHT, false).x(), 0.21, "the frame");
		TestGrid shut = flat().door(0, 1, 0, 0, 1);
		assertEquals(0.5, end(shut, Keys.FORWARD, false).z(), 0.0125 + 1e-6, "closed");
	}

	/** As after a push into the corner of a block; vanilla lets them out. */
	@Test
	void getsOutOfAWall() {
		Motion inside = new Motion(0.8, 1, 0.5, 0, 0, 0, true, false, PUSH, KEEP);
		assertTrue(of(flat().column(1, 1, 0, 2), inside, Keys.RIGHT).path().getLast().x() < 0);
	}

	@Test
	void jumpsBeforeAStep() {
		TestGrid step = flat();
		for (int x = -8; x <= 8; x++) {
			for (int z = 1; z <= 8; z++) step.set(x, 1, z, Cell.SOLID);
		}
		assertTrue(of(step, standing(), Keys.FORWARD).climbs());
		assertFalse(of(step, standing(), Keys.BACK).climbs());
		assertFalse(of(step, standing(), Keys.NONE).climbs());
		assertTrue(end(step, Keys.FORWARD, false).z() > 1, "it is no wall");
	}

	/** Vanilla: the step holds the player up until they are high enough, after which they have no hold to get fast in the air. */
	@Test
	void aJumpOntoAStepTakesTime() {
		TestGrid step = flat();
		for (int x = -8; x <= 8; x++) {
			for (int z = 1; z <= 8; z++) step.set(x, 1, z, Cell.SOLID);
		}
		Result way = of(step, standing(), Keys.FORWARD);
		assertEquals(0.7, way.path().get(3).z(), 0.2);
		assertTrue(way.path().getLast().z() < end(flat(), Keys.FORWARD, false).z() - 0.5, "at " + way.path().getLast());
	}

	@Test
	void walksUpALowStepWithoutAJump() {
		TestGrid slabs = flat();
		for (int x = -8; x <= 8; x++) {
			for (int z = 1; z <= 8; z++) slabs.set(x, 1, z, Cell.floor(0.5));
		}
		assertFalse(of(slabs, standing(), Keys.FORWARD).climbs());
		assertEquals(end(flat(), Keys.FORWARD, false).z(), end(slabs, Keys.FORWARD, false).z(), 1e-9);
	}

	@Test
	void isSlowInTheAirUntilItLands() {
		Motion thrown = new Motion(0.5, 1, 0.5, 0, 0.4, 0, false, false, 0.0196, 0.91);
		Result way = of(flat(), thrown, Keys.FORWARD);
		assertEquals(0.5 + 0.0196, way.path().getFirst().z(), 1e-6);
		assertFalse(of(flat().set(0, 1, 1, Cell.SOLID), thrown, Keys.FORWARD).climbs(), "they cannot jump there");
		Motion landing = new Motion(0.5, 1.1, 0.5, 0, -0.2, 0, false, false, 0.0196, 0.91);
		assertTrue(of(flat(), landing, Keys.FORWARD).path().getLast().z() > way.path().getLast().z() + 0.5);
	}

	@Test
	void fallsOffAStep() {
		TestGrid high = flat();
		for (int z = -2; z <= 0; z++) high.set(0, 1, z, Cell.SOLID);
		Result way = Stride.of(new Ground(high), FEET.up(1), new Motion(0.5, 2, 0.5, 0, 0, 0, true, false, PUSH, KEEP), Keys.FORWARD, 0, false, TICKS);
		assertTrue(way.path().getLast().z() > 2, "at " + way.path().getLast());
		assertEquals(0, way.higher().getFirst());
		assertEquals(-1, way.higher().getLast(), 1e-9);
	}

	@Test
	void letsGoOfTheKeysBeforeADrop() {
		TestGrid edge = new TestGrid(-8, 8);
		for (int z = -2; z <= 1; z++) edge.set(0, 0, z, Cell.SOLID);
		Result way = of(edge, standing(), Keys.FORWARD);
		assertTrue(way.goes());
		assertEquals(0, way.danger());
		assertTrue(way.path().getLast().z() <= 1.7 + 0.01, "at " + way.path().getLast());
		assertFalse(of(edge, standing(), Keys.LEFT).path().getLast().x() > 0.7 + 0.01, "over the side");
	}

	@Test
	void tellsOfTheDangerItCannotAvoid() {
		TestGrid lava = flat();
		for (int x = 1; x <= 8; x++) lava.set(x, 0, 0, Cell.HARMFUL);
		Motion pushed = moving(0.3, 0);
		assertEquals(1, of(lava, pushed, Keys.NONE).danger(), 0.3);
		assertFalse(of(lava, pushed, Keys.LEFT).goes(), "it would only get worse");
		assertTrue(of(lava, pushed, Keys.RIGHT).danger() < of(lava, pushed, Keys.NONE).danger());
	}

	/** At the edge of a block, where a part of the body is over danger already. */
	@Test
	void doesNotMindDangerThatIsThereAlready() {
		TestGrid lava = flat().set(1, 0, 0, Cell.HARMFUL).set(1, 0, 1, Cell.HARMFUL).set(1, 0, 2, Cell.HARMFUL).set(1, 0, 3, Cell.HARMFUL);
		Motion leaning = new Motion(0.9, 1, 0.5, 0, 0, 0, true, false, PUSH, KEEP);
		assertTrue(of(lava, leaning, Keys.FORWARD).goes());
		assertEquals(0, of(lava, leaning, Keys.FORWARD).danger());
	}

	@Test
	void staysOverADeepDrop() {
		Result way = Stride.of(new Ground(flat()), FEET.up(5), moving(0.1, 0), Keys.FORWARD, 0, false, TICKS);
		assertEquals(new Result(Collections.nCopies(TICKS, new At(0.5, 0.5)), Collections.nCopies(TICKS, 0.0), 0, false, false), way);
	}

	@Test
	void tellsHowFarAwaySomethingIs() {
		assertEquals(5, new At(1, 2).distance(4, 6));
	}

	private static TestGrid flat() {
		return TestGrid.flat(-8, 8, 0);
	}

	private static Motion standing() {
		return moving(0, 0);
	}

	private static Motion moving(double vx, double vz) {
		return new Motion(0.5, 1, 0.5, vx, 0, vz, true, false, PUSH, KEEP);
	}

	private static Result of(Grid grid, Motion m, Keys keys) {
		return Stride.of(new Ground(grid), FEET, m, keys, 0, false, TICKS);
	}

	private static At end(Grid grid, Keys keys, boolean sprints) {
		return Stride.of(new Ground(grid), FEET, standing(), keys, 0, sprints, TICKS).path().getLast();
	}
}
