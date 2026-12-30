package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player starts in the middle of the block and keeps half its speed each tick, so it slides twice its speed. */
class MotionTest {
	private static final Pos BLOCK = new Pos(3, 1, -2);

	@Test
	void slidesOnUntilTheSpeedIsGone() {
		assertEquals(0.4, sliding(0.2, 0).coast(), 1e-9);
		assertEquals(1, sliding(0.3, -0.4).coast(), 1e-9, "a speed of 0.5");
	}

	@Test
	void comesToRestAsFarAsItSlides() {
		assertEquals(0, sliding(0.2, 0).restsFrom(3.9, -1.5), 1e-9);
		assertEquals(0.5, sliding(0.15, -0.2).restsFrom(3.5, -1.5), 1e-9);
	}

	@Test
	void restsInsideTheBlockUnlessItsBodySlidesOut() {
		assertTrue(sliding(0.09, -0.09).restsInside(BLOCK), "0.68 and 0.32 into it");
		assertFalse(sliding(0.11, 0).restsInside(BLOCK), "east");
		assertFalse(sliding(-0.11, 0).restsInside(BLOCK), "west");
		assertFalse(sliding(0, 0.11).restsInside(BLOCK), "south");
		assertFalse(sliding(0, -0.11).restsInside(BLOCK), "north");
	}

	/** What is lost of the slide is at most {@code Body.MIN_SPEED} times two. */
	@Test
	void doesNotCountOnTheLastBitOfTheSlide() {
		assertFalse(slidingIn(0.29, 0.007).restsInside(BLOCK), "0.304 into it, but maybe only 0.298");
		assertTrue(slidingIn(0.29, 0.009).restsInside(BLOCK), "0.308, and 0.302 at least");
		assertFalse(slidingIn(0.299, 0.002).restsInside(BLOCK), "too slow to move at all");
		assertTrue(slidingIn(0.301, 0.002).restsInside(BLOCK), "in it already");
		assertTrue(slidingIn(0.301, 0).restsInside(BLOCK), "standing in it");
	}

	@Test
	void theBodyIsInsideTheBlockFromHalfItsWidthOffEachSide() {
		assertTrue(standing(0.31, 0.69).isInside(BLOCK));
		assertFalse(standing(0.29, 0.5).isInside(BLOCK), "west");
		assertFalse(standing(0.71, 0.5).isInside(BLOCK), "east");
		assertFalse(standing(0.5, 0.29).isInside(BLOCK), "north");
		assertFalse(standing(0.5, 0.71).isInside(BLOCK), "south");
	}

	@Test
	void restDepthIsMeasuredFromTheSideItCameThrough() {
		Motion m = sliding(0.1, 0.05); // rests 0.7 and 0.6 into the block
		assertEquals(0.7, m.restDepth(BLOCK.offset(-1, 0, 0), BLOCK), 1e-9, "from the west");
		assertEquals(0.3, m.restDepth(BLOCK.offset(1, 0, 0), BLOCK), 1e-9, "from the east");
		assertEquals(0.6, m.restDepth(BLOCK.offset(0, 0, -1), BLOCK), 1e-9, "from the north");
		assertEquals(0.4, m.restDepth(BLOCK.offset(0, 0, 1), BLOCK), 1e-9, "from the south");
	}

	@Test
	void theBodyReachesOverASideWhenItIsCloserThanHalfItsWidth() {
		Pos east = BLOCK.offset(1, 0, 0);
		Pos south = BLOCK.offset(0, 0, 1);
		Motion m = standing(0.8, 0.6); // the body is 0.6 wide
		assertFalse(m.reachesOverSide(BLOCK, east, Gap.WHOLE), "going east, only north and south count");
		assertTrue(m.reachesOverSide(BLOCK, south, Gap.WHOLE), "going south, over the east side");
		assertTrue(standing(0.5, 0.2).reachesOverSide(BLOCK, east, Gap.WHOLE), "going east, over the north side");
	}

	@Test
	void theBodyTouchesABlockUpToHalfItsWidthBesideIt() {
		assertTrue(standing(1.2, -0.2).touches(BLOCK), "over a corner");
		assertFalse(standing(1.4, 0.5).touches(BLOCK), "east");
		assertFalse(standing(-0.4, 0.5).touches(BLOCK), "west");
		assertFalse(standing(0.5, 1.4).touches(BLOCK), "south");
		assertFalse(standing(0.5, -0.4).touches(BLOCK), "north");
	}

	@Test
	void excessIsTheSpeedThatTakesTheBodyOverTheSide() {
		assertEquals(0, sliding(0.05, 0).excessX(BLOCK, Gap.WHOLE), "the body stays in");
		assertEquals(0.2, sliding(0.2, 0).excessX(BLOCK, Gap.WHOLE), "east");
		assertEquals(-0.2, sliding(-0.2, 0).excessX(BLOCK, Gap.WHOLE), "west");
		assertEquals(0, sliding(0, 0.05).excessZ(BLOCK, Gap.WHOLE), "the body stays in");
		assertEquals(0.2, sliding(0, 0.2).excessZ(BLOCK, Gap.WHOLE), "south");
		assertEquals(-0.2, sliding(0, -0.2).excessZ(BLOCK, Gap.WHOLE), "north");
	}

	/** The leaf of a door is on the east side, so the body may be from 0.3 to 0.5125 into the block. */
	@Test
	void theLeafOfADoorTakesAPartOfTheBlock() {
		Gap east = Gap.of(Cell.doorway(1, 0));
		Pos south = BLOCK.offset(0, 0, 1);
		assertFalse(standing(0.51, 0.6).reachesOverSide(BLOCK, south, east));
		assertTrue(standing(0.52, 0.6).reachesOverSide(BLOCK, south, east), "it would run into the leaf");
		assertTrue(standing(0.29, 0.6).reachesOverSide(BLOCK, south, east), "over the other side");
		assertEquals(0, sliding(0.005, 0).excessX(BLOCK, east), "0.51 into it");
		assertEquals(0.01, sliding(0.01, 0).excessX(BLOCK, east), "0.52 into it");
		assertEquals(0, sliding(0, 0.05).excessZ(BLOCK, east), "along the leaf");
		assertEquals(0.40625 - 0.5, standing(0.5, 0.5).toMiddleX(BLOCK, east), 1e-9, "the middle of what is free");
		assertEquals(0, standing(0.5, 0.5).toMiddleZ(BLOCK, east), 1e-9);
	}

	@Test
	void theFeetAreInTheBlockThatTheMiddleOfTheBodyIsOver() {
		assertEquals(BLOCK, standing(0.99, 0.01).feet());
		assertEquals(BLOCK.offset(-1, 0, 1), standing(-0.01, 1.01).feet());
	}

	@Test
	void theDistanceToABlockIsMeasuredToItsMiddle() {
		assertEquals(5, standing(0.5, 0.5).distance(BLOCK.offset(3, 7, -4)), 1e-9, "whatever its height");
		assertEquals(-0.3, standing(0.8, 0.1).toMiddleX(BLOCK, Gap.WHOLE), 1e-9);
		assertEquals(0.4, standing(0.8, 0.1).toMiddleZ(BLOCK, Gap.WHOLE), 1e-9);
	}

	@Test
	void theSpeedAsideIsWhatDoesNotLeadToTheBlock() {
		Pos east = BLOCK.offset(4, 0, 0);
		assertAside(0, 0, sliding(0.2, 0), east);
		assertAside(0, 0.1, sliding(0.2, 0.1), east);
		assertAside(-0.2, 0.1, sliding(-0.2, 0.1), east);
		assertAside(0, 0, sliding(0.1, 0.1), BLOCK.offset(4, 0, 4));
		assertAside(0.1, -0.1, sliding(0.2, 0), BLOCK.offset(4, 0, 4));
		assertAside(0.2, 0.1, sliding(0.2, 0.1), BLOCK);
	}

	@Test
	void theSlideAsideIsTheOneOfThatSpeed() {
		assertEquals(0.2, sliding(0.3, -0.1).coastAside(BLOCK.offset(4, 0, 0)), 1e-9);
	}

	private static void assertAside(double x, double z, Motion m, Pos to) {
		assertEquals(x, m.asideX(to), 1e-9, "x");
		assertEquals(z, m.asideZ(to), 1e-9, "z");
	}

	/** @param x how far east of the block's west side, and z how far south of its north side */
	private static Motion standing(double x, double z) {
		return new Motion(BLOCK.x() + x, BLOCK.y(), BLOCK.z() + z, 0, 0, 0, true, false, 0.1, 0.5);
	}

	/** Going east. */
	private static Motion slidingIn(double x, double vx) {
		return new Motion(BLOCK.x() + x, BLOCK.y(), BLOCK.z() + 0.5, vx, 0, 0, true, false, 0.1, 0.5);
	}

	private static Motion sliding(double vx, double vz) {
		return new Motion(BLOCK.x() + 0.5, BLOCK.y(), BLOCK.z() + 0.5, vx, 0, vz, true, false, 0.1, 0.5);
	}
}
