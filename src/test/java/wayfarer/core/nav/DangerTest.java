package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DangerTest {
	private static final Pos FEET = new Pos(0, 5, 0);
	/** On all four sides of the floor. */
	private static final List<Pos> GUARDS = FEET.down(1).beside();

	/** One block over a sea of lava. */
	private final TestGrid pillar = lava(new TestGrid(-3, 3), 3).set(0, 4, 0, Cell.SOLID);

	@Test
	void whatIsBelowTheGuardsIsNoDanger() {
		assertEquals(10, Danger.factor(pillar, FEET));
		assertEquals(1, Danger.factor(pillar, FEET, GUARDS));
	}

	@Test
	void aSideWithoutAGuardIsAsBadAsBefore() {
		for (Pos missing : GUARDS) {
			List<Pos> others = new ArrayList<>(GUARDS);
			others.remove(missing);
			assertEquals(10, Danger.factor(pillar, FEET, others), "without " + missing);
		}
	}

	@Test
	void guardsAreTooLowForWhatIsBesideTheBody() {
		for (int up = 0; up <= 1; up++) {
			assertEquals(10, Danger.factor(lava(new TestGrid(-3, 3), 3).set(0, 4, 0, Cell.SOLID).set(1, 5 + up, 1, Cell.HARMFUL), FEET, GUARDS), up + " above the feet");
		}
		assertEquals(1, Danger.factor(lava(new TestGrid(-3, 3), 3).set(0, 4, 0, Cell.SOLID).set(1, 7, 1, Cell.HARMFUL), FEET, GUARDS), "over the head");
	}

	@Test
	void guardsAreTooLowForWhatHurtsThatIsNoBlock() {
		assertEquals(10, Danger.factor(pillar.hurting(FEET.offset(1, 0, 0)), FEET, GUARDS));
	}

	@Test
	void lavaIsAsBadHoweverDeepItIs() {
		for (int y : List.of(4, 0, -5, -17)) assertEquals(10, beside(new TestGrid(-3, 3).set(0, y, 0, Cell.HARMFUL)), "at " + y);
	}

	@Test
	void aFireOnlyCountsLessForWhoPutsItOutWhenItIsInTheWay() {
		assertEquals(10, beside(floorBelow(1).set(0, 4, 0, Cell.FIRE)));
		for (int y : List.of(5, 4, 2)) assertEquals(2, beside(new TestGrid(-3, 3).set(0, y, 0, Cell.TO_PUT_OUT)), "at " + y);
		assertEquals(1, beside(floorBelow(1).set(0, 2, 0, Cell.TO_PUT_OUT)), "under the floor");
	}

	@Test
	void aFallCountsByWhatItCosts() {
		assertEquals(1, beside(floorBelow(3)));
		assertEquals(2, beside(floorBelow(4)));
		assertEquals(2, beside(floorBelow(22)), "leaves 1 health of 20");
		assertEquals(10, beside(floorBelow(23)));
		assertEquals(10, beside(new TestGrid(-3, 3)), "the void");
	}

	@Test
	void whoeverMayFlyIsHurtByNoFall() {
		assertEquals(1, beside(floorBelow(23).withoutFallDamage()));
		assertEquals(10, beside(new TestGrid(-3, 3).withoutFallDamage()), "but by the void");
	}

	@Test
	void waterEndsAFallWithoutHarm() {
		assertEquals(1, beside(new TestGrid(-3, 3).set(0, -30, 0, Cell.SOLID).set(0, -15, 0, Cell.WATER)));
	}

	@Test
	void whatIsNotToBeWalkedOnIsAFloorToFallOnto() {
		assertEquals(2, beside(new TestGrid(-3, 3).set(0, 0, 0, Cell.AVOID)));
	}

	/** Like a walk that ends on a narrow bridge. */
	@Test
	void whoeverStandsBesideADeepDropIsNotBesideHarm() {
		TestGrid post = new TestGrid(-3, 3).set(0, 4, 0, Cell.SOLID);
		assertEquals(10, Danger.factor(post, FEET), "to walk there");
		assertFalse(Danger.isBesideHarm(post, FEET));
	}

	@Test
	void harmIsWhatOneGetsIntoWithoutADeepFall() {
		TestGrid post = new TestGrid(-3, 3).set(0, 4, 0, Cell.SOLID);
		assertTrue(Danger.isBesideHarm(post.set(1, 1, 1, Cell.HARMFUL), FEET), "after 3 blocks");
		assertFalse(Danger.isBesideHarm(post.set(1, 2, 1, Cell.SOLID), FEET), "a floor above it");
		assertFalse(Danger.isBesideHarm(post.set(1, 2, 1, Cell.WATER), FEET), "water above it");
		assertFalse(Danger.isBesideHarm(new TestGrid(-3, 3).set(1, 0, 1, Cell.HARMFUL), FEET), "after 4 blocks");
	}

	@Test
	void whatHurtsAndIsNoBlockIsHarmToo() {
		for (Pos head : List.of(FEET, FEET.offset(1, 0, 0))) assertTrue(Danger.isBesideHarm(new TestGrid(-3, 3).hurting(head), FEET), head.toString());
	}

	@Test
	void dragonsBreathBesideTheWayIsAsBadAsLava() {
		TestGrid floor = TestGrid.flat(-3, 3, 4);
		assertEquals(1, Danger.factor(floor, FEET));
		assertFalse(Danger.isBesideHarm(floor, FEET));
		floor.breathing(FEET.offset(1, 0, 1));
		assertEquals(10, Danger.factor(floor, FEET));
		assertEquals(10, Danger.factor(floor, FEET, GUARDS), "guards are too low");
		assertTrue(Danger.isBesideHarm(floor, FEET));
		assertTrue(Danger.isBesideHarm(TestGrid.flat(-3, 3, 4).breathing(FEET), FEET), "where they are");
	}

	/** For feet at the height of 5, in a column with nothing else in it. */
	private static double beside(TestGrid grid) {
		return Danger.beside(grid, 0, 5, 0);
	}

	/** A floor so many blocks below those feet. */
	private static TestGrid floorBelow(int blocks) {
		return new TestGrid(-3, 3).set(0, 4 - blocks, 0, Cell.SOLID);
	}

	private static TestGrid lava(TestGrid grid, int y) {
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) grid.set(x, y, z, Cell.HARMFUL);
		}
		return grid;
	}

	@Test
	void whereASlipKillsIsDeadlyAndToldApartFromWhatHurts() {
		TestGrid cliff = new TestGrid(-3, 3).set(1, 0, 0, Cell.SOLID);
		assertTrue(Danger.isDeadly(cliff, new Pos(1, 1, 0)));
		assertEquals("right beside a drop that kills", Danger.deadly(cliff, new Pos(1, 1, 0)));
		TestGrid lava = TestGrid.flat(-3, 3, 0).set(0, 0, 0, Cell.HARMFUL);
		assertTrue(Danger.isDeadly(lava, new Pos(1, 1, 0)));
		assertEquals("right beside something that hurts, such as lava or fire", Danger.deadly(lava, new Pos(1, 1, 0)));
		assertFalse(Danger.isDeadly(TestGrid.flat(-3, 3, 0), new Pos(1, 1, 0)));
		assertFalse(Danger.isDeadly(TestGrid.flat(-3, 3, -5).set(1, 0, 0, Cell.SOLID), new Pos(1, 1, 0)), "a drop that only hurts");
	}
}
