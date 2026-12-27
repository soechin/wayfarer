package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.Clicks.Eye;
import wayfarer.core.building.Clicks.Side;
import wayfarer.core.building.Clicks.Turn;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClicksTest {
	private static final double RANGE = 4.5;
	/** Of a player who stands on a floor of y 0 and sneaks. */
	private static final double EYES = 2.27;
	private static final Pos NEAR = new Pos(1, 1, 0);
	private static final Pos FAR = new Pos(3, 1, 0);

	private static Clicks onTheFloor(Pos... places) {
		return new Clicks(List.of(places), Set.of(), pos -> pos.y() == 0, _ -> null);
	}

	private static Eye eyeAt(int x, double y, int z) {
		return new Eye(x + 0.5, y, z + 0.5, 0);
	}

	@Test
	void theLowestComeFirstAndOfThoseTheFarthest() {
		Clicks clicks = new Clicks(List.of(NEAR.up(1), NEAR, FAR), Set.of(), pos -> pos.y() == 0 || pos.x() == 2, _ -> null);
		assertEquals(List.of(FAR, NEAR, NEAR.up(1)), clicks.from(eyeAt(-1, EYES, 0), RANGE));
	}

	@Test
	void whatIsOutOfReachIsNotAmongThem() {
		assertEquals(List.of(NEAR), onTheFloor(NEAR, new Pos(9, 1, 0)).from(eyeAt(0, EYES, 0), RANGE));
	}

	@Test
	void whatIsTooFarIsToldWithoutLookingAtIt() {
		assertFalse(Clicks.isTooFar(new Pos(4, 1, 0), 0.5, EYES, 0.5, 0, RANGE), "its near side is 3.5 away");
		assertTrue(Clicks.isTooFar(new Pos(5, 1, 0), 0.5, EYES, 0.5, 0, RANGE), "to the east");
		assertTrue(Clicks.isTooFar(new Pos(-5, 1, 0), 0.5, EYES, 0.5, 0, RANGE), "to the west");
		assertTrue(Clicks.isTooFar(new Pos(0, 1, 5), 0.5, EYES, 0.5, 0, RANGE), "to the south");
		assertTrue(Clicks.isTooFar(new Pos(0, 1, -5), 0.5, EYES, 0.5, 0, RANGE), "to the north");
		assertTrue(Clicks.isTooFar(new Pos(4, 1, 4), 0.5, EYES, 0.5, 0, RANGE), "across the corner");
		assertTrue(Clicks.isTooFar(new Pos(0, 9, 0), 0.5, EYES, 0.5, 2, RANGE), "above the highest place to stand");
		assertFalse(Clicks.isTooFar(new Pos(0, 9, 0), 0.5, EYES, 0.5, 3, RANGE), "from the top of three helper blocks");
		assertFalse(Clicks.isTooFar(new Pos(0, -3, 0), 0.5, EYES, 0.5, 3, RANGE), "from the floor, without them");
		assertTrue(Clicks.isTooFar(new Pos(0, -4, 0), 0.5, EYES, 0.5, 3, RANGE), "below the floor");
	}

	@Test
	void nothingIsInReachWhereNobodyCanStand() {
		Eye nowhere = eyeAt(0, Double.NaN, 0);
		assertEquals(List.of(), onTheFloor(NEAR).from(nowhere, RANGE));
		assertEquals(List.of(), onTheFloor(NEAR).sides(NEAR, nowhere, RANGE));
		assertEquals(0, onTheFloor(NEAR).count(nowhere, RANGE));
	}

	@Test
	void aSideThatFacesAwayCannotBeClicked() {
		Pos place = new Pos(1, 3, 0);
		Clicks onTop = new Clicks(List.of(place), Set.of(), pos -> pos.equals(place.down(1)), _ -> null);
		assertEquals(List.of(), onTop.from(eyeAt(0, EYES, 0), RANGE), "from below its top");
		assertEquals(List.of(), onTop.from(eyeAt(0, 3, 0), RANGE), "level with its top");
		assertEquals(List.of(place), onTop.from(eyeAt(0, 3.27, 0), RANGE), "from above it");
		for (Pos beside : place.beside()) {
			Clicks aside = new Clicks(List.of(place), Set.of(), pos -> pos.equals(beside), _ -> null);
			Pos behind = beside.offset(beside.x() - place.x(), 0, beside.z() - place.z());
			Pos before = place.offset(place.x() - beside.x(), 0, place.z() - beside.z());
			assertEquals(List.of(), aside.from(eyeAt(behind.x(), 3.27, behind.z()), RANGE), "from behind " + beside);
			assertEquals(List.of(place), aside.from(eyeAt(before.x(), 3.27, before.z()), RANGE), "from before " + beside);
		}
	}

	@Test
	void thePlaceOfThePlayerAndWhatIsBelowThemWaitUntilTheyAreGone() {
		Clicks clicks = onTheFloor(new Pos(0, 1, 0));
		assertEquals(List.of(), clicks.from(eyeAt(0, EYES, 0), RANGE));
		assertEquals(List.of(new Pos(0, 1, 0)), clicks.from(eyeAt(1, EYES, 0), RANGE));
		assertEquals(List.of(new Pos(0, 1, 0)), clicks.from(eyeAt(0, EYES, 1), RANGE));
		Pos overhead = new Pos(0, 3, 0);
		assertEquals(List.of(overhead), new Clicks(List.of(overhead), Set.of(), pos -> pos.equals(overhead.up(1)), _ -> null).from(eyeAt(0, EYES, 0), RANGE));
	}

	@Test
	void whoLeansOutOverAnEdgeGetsAtWhatIsBelowTheirFeet() {
		Pos beside = new Pos(1, 1, 0), feet = beside.up(1);
		Clicks clicks = new Clicks(List.of(beside, feet), Set.of(), pos -> pos.x() == 0, _ -> null);
		assertEquals(List.of(beside), clicks.from(new Eye(1.2, 2 + EYES, 0.5, 0, 2), RANGE), "from the block beside it, with the body over the edge");
		assertEquals(List.of(), clicks.from(new Eye(1.2, 2 + EYES, 0.5, 0), RANGE), "who stands there");
	}

	@Test
	void whatIsToBeDugNeedsNoSideToClickOn() {
		Pos flower = new Pos(1, 1, 0);
		Clicks clicks = new Clicks(List.of(flower), Set.of(flower), _ -> false, _ -> null);
		assertTrue(clicks.touches(flower));
		assertEquals(List.of(flower), clicks.from(eyeAt(0, EYES, 0), RANGE));
		assertEquals(List.of(), clicks.from(eyeAt(9, EYES, 0), RANGE), "out of reach");
	}

	@Test
	void aPlaceTouchesNothingUntilThereIsABlockBesideIt() {
		Clicks clicks = onTheFloor(NEAR, NEAR.up(1));
		assertTrue(clicks.touches(NEAR));
		assertFalse(clicks.touches(NEAR.up(1)));
	}

	@Test
	void theCountHasThoseThatFollowOthers() {
		assertEquals(2, onTheFloor(NEAR, NEAR.up(1)).count(eyeAt(0, 3.27, 0), RANGE), "one on top of the other");
		assertEquals(1, onTheFloor(NEAR, NEAR.up(1)).count(eyeAt(0, 1.5, 0), RANGE), "but not above the eyes");
		assertEquals(1, onTheFloor(NEAR, NEAR.up(2)).count(eyeAt(0, 4.27, 0), RANGE), "nor over a gap");
	}

	@Test
	void theCountIsNothingWhenThereIsNoneToBeginWith() {
		assertEquals(0, new Clicks(List.of(NEAR, NEAR.up(1)), Set.of(), _ -> false, _ -> null).count(eyeAt(0, EYES, 0), RANGE));
	}

	@Test
	void theCountLeavesOutThePlaceOfThePlayer() {
		Pos own = new Pos(0, 1, 0);
		assertEquals(1, new Clicks(List.of(own, NEAR), Set.of(), pos -> pos.equals(NEAR.down(1)), _ -> null).count(eyeAt(0, EYES, 0), RANGE));
	}

	/** One that a click turns: it comes to stand as it is to only from a side and a look of which that is said. */
	private static Turn turn(Predicate<Side> canCome, Comes comes) {
		return new Turn() {
			@Override
			public boolean canCome(Side side) {
				return canCome.test(side);
			}

			@Override
			public boolean comes(Side side, boolean upper, double x, double y, double z) {
				return comes.test(side, upper, Aim.of(x, y, z));
			}
		};
	}

	@FunctionalInterface
	private interface Comes {
		boolean test(Side side, boolean upper, Aim aim);
	}

	@Test
	void aBlockThatIsTurnedComesFromTheRightSideOnly() {
		Pos place = new Pos(0, 1, 0);
		Aim east = Aim.of(3, -1, 0);
		Clicks clicks = new Clicks(List.of(place), Set.of(), pos -> pos.y() == 0, _ -> turn(_ -> true, (_, _, aim) -> aim.part() == east.part()));
		assertEquals(List.of(place), clicks.from(eyeAt(-3, EYES, 0), RANGE), "who looks to the east");
		assertEquals(List.of(), clicks.from(eyeAt(3, EYES, 0), RANGE), "who looks to the west");
		assertEquals(List.of(new Side(place.down(1), new Pos(0, 1, 0))), clicks.sides(place, eyeAt(-3, EYES, 0), RANGE));
		assertEquals(List.of(), clicks.sides(place, eyeAt(3, EYES, 0), RANGE));
	}

	/** Turns the block as it is wanted for who looks along x more than along z. */
	private static Turn turnsAlong() {
		return new Turn() {
			@Override
			public boolean canCome(Side side) {
				return true;
			}

			@Override
			public boolean comes(Side side, boolean upper, double x, double y, double z) {
				return x > Math.abs(z);
			}
		};
	}

	@Test
	void whoStillHasToWalkThereCanStandALittleAside() {
		Pos place = new Pos(1, 1, 1);
		Side floor = new Side(place.down(1), new Pos(0, 1, 0));
		Turn along = turnsAlong();
		Eye across = eyeAt(0, EYES, 0), ahead = eyeAt(-1, EYES, 0);
		assertTrue(Clicks.isInReach(floor, new Eye(across.x() + 0.4, EYES, across.z(), 0), RANGE, along), "with a look at a corner of the side");
		assertFalse(Clicks.isInReach(floor, new Eye(across.x() + 0.4, EYES, across.z(), 0.2), RANGE, along), "a step to a side would turn it");
		assertTrue(Clicks.isInReach(floor, new Eye(ahead.x(), EYES, ahead.z(), 0.2), RANGE, along));
		assertTrue(Clicks.isInReach(floor, new Eye(across.x(), EYES, across.z(), 0.2), RANGE, null), "one that nothing turns");
		assertFalse(Clicks.isInReach(floor, eyeAt(9, EYES, 0), RANGE, null), "too far away");
	}

	@Test
	void eachHalfOfASideCanMatter() {
		Pos place = new Pos(0, 3, 0);
		Pos wall = place.offset(1, 0, 0);
		for (boolean half : new boolean[] {true, false}) {
			Clicks clicks = new Clicks(List.of(place), Set.of(), pos -> pos.equals(wall), _ -> turn(_ -> true, (_, upper, _) -> upper == half));
			assertEquals(List.of(place), clicks.from(eyeAt(-1, EYES, 0), RANGE), half ? "the upper one" : "the lower one");
		}
		Clicks none = new Clicks(List.of(place), Set.of(), pos -> pos.equals(wall), _ -> turn(_ -> true, (_, _, _) -> false));
		assertEquals(List.of(), none.from(eyeAt(-1, EYES, 0), RANGE));
	}

	@Test
	void whoStandsBesideThePlaceLooksPastTheMiddleOfASide() {
		Turn along = turnsAlong();
		Eye beside = new Eye(1.5, EYES, 0.9, 0, 2);
		assertTrue(Clicks.isInReach(new Side(new Pos(1, 0, 0), new Pos(0, 1, 0)), new Eye(1.3, EYES, 0.3, 0, 2), RANGE, along), "the top of the one below it");
		assertTrue(Clicks.isInReach(new Side(new Pos(1, 1, -1), new Pos(0, 0, 1)), new Eye(1.4, EYES, 0.2, 0, 2), RANGE, along), "a side of the one beside it");
		assertTrue(Clicks.isInReach(new Side(new Pos(1, 0, 1), new Pos(0, 1, 0)), new Eye(0.92, EYES, 0.5, 0, 2), RANGE, along), "the nearest corner, from over an edge");
		assertFalse(Clicks.isInReach(new Side(new Pos(1, 1, -1), new Pos(0, 0, 1)), beside, RANGE, along), "too far from it");
	}

	@Test
	void aSideOnWhichItCannotStandLikeThatIsNone() {
		Clicks clicks = new Clicks(List.of(NEAR, NEAR.up(1)), Set.of(), pos -> pos.y() == 0, _ -> turn(side -> side.way().y() == 0, (_, _, _) -> true));
		assertFalse(clicks.touches(NEAR), "the floor is all there is");
		assertEquals(0, clicks.count(eyeAt(0, 3.27, 0), RANGE), "and the other one is above it");
	}

	@Test
	void theOtherHalfComesToTheOneThatIsThere() {
		Pos place = new Pos(1, 1, 0);
		Clicks clicks = new Clicks(List.of(place), Set.of(), pos -> pos.equals(place), _ -> turn(side -> side.way().y() == 1, (_, _, _) -> true));
		assertEquals(List.of(new Side(place, new Pos(0, 1, 0))), clicks.sides(place, eyeAt(0, EYES, 0), RANGE));
		assertEquals(List.of(place), clicks.from(eyeAt(0, EYES, 0), RANGE));
	}

	@Test
	void whatIsToBeDugHasNoSides() {
		assertEquals(List.of(), new Clicks(List.of(NEAR), Set.of(NEAR), pos -> pos.y() == 0, _ -> null).sides(NEAR, eyeAt(0, EYES, 0), RANGE));
	}
}
