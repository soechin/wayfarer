package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Place;
import wayfarer.core.nav.Pos;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PavingTest {
	private static final Pos START = new Pos(0, 1, 0);
	/** The neighbor to the east on the same height, and the block that would be its floor. */
	private static final Pos EAST = new Pos(1, 1, 0);
	private static final Pos FLOOR = EAST.down(1);
	private static final Set<Pos> ALL_AROUND = Set.of(FLOOR, new Pos(-1, 0, 0), new Pos(0, 0, 1), new Pos(0, 0, -1));

	/** Nothing but the block that the player stands on. */
	private final TestGround air = TestGround.air(5, START).carrying(100);
	private final Set<Obstacle> obstacles = EnumSet.noneOf(Obstacle.class);

	@Test
	void placesAFloorBesideTheOneThePlayerStandsOn() {
		assertEquals(List.of(FLOOR), floor(START, EAST));
	}

	@Test
	void onTheWayUpItFirstPlacesABlockToPlaceTheFloorAgainst() {
		assertEquals(List.of(FLOOR, FLOOR.up(1)), floor(START, EAST.up(1)));
		air.set(FLOOR, TestGround.STONE);
		assertEquals(List.of(FLOOR.up(1)), floor(START, EAST.up(1)), "there is one already");
	}

	@Test
	void placesNoFloorOnTheWayDown() {
		air.set(FLOOR.down(2), TestGround.STONE);
		assertEquals(List.of(), floor(START, EAST.down(1)));
	}

	@Test
	void fromAPartialBlockItPlacesAFloorOnlyOnTopOfAFullOne() {
		Pos onSoulSand = START.down(1);
		air.set(onSoulSand, TestGround.SOUL_SAND);
		assertEquals(List.of(), floor(onSoulSand, FLOOR));
		air.set(FLOOR.down(2), TestGround.STONE);
		assertEquals(List.of(FLOOR.down(1)), floor(onSoulSand, FLOOR));
	}

	@Test
	void placesAFloorIntoAStillFluidButNotIntoAFlowingOne() {
		air.set(FLOOR, TestGround.LAVA);
		assertEquals(List.of(FLOOR), floor(START, EAST));
		air.set(FLOOR, TestGround.FLOWING_LAVA);
		assertEquals(List.of(), floor(START, EAST));
		assertEquals(Set.of(Obstacle.FLUID), obstacles);
	}

	@Test
	void placesNoFloorWhereSomethingElseIs() {
		air.set(FLOOR, TestGround.TORCH);
		assertEquals(List.of(), floor(START, EAST));
		assertEquals(Set.of(), obstacles, "not called a fluid");
	}

	@Test
	void placesNothingBesideAFloorThatWouldFallThen() {
		air.set(START.down(1), TestGround.GRAVEL);
		assertEquals(List.of(), floor(START, EAST));
		assertEquals(Set.of(Obstacle.LOOSE), obstacles);
		assertEquals(Set.of(), sides());
	}

	@Test
	void eachSideWithADeepDropGetsABlock() {
		assertEquals(ALL_AROUND, sides());
		air.set(FLOOR.down(1), TestGround.STONE);
		assertFalse(sides().contains(FLOOR), "only one block down");
	}

	@Test
	void aSideWithSomethingThatHurtsGetsABlock() {
		TestGround flat = TestGround.flat(5).carrying(100).set(FLOOR, TestGround.LAVA);
		assertEquals(Set.of(FLOOR), sides(flat));
	}

	@Test
	void besideAWallItNeedsNone() {
		air.set(EAST, TestGround.STONE);
		assertFalse(sides().contains(FLOOR));
	}

	@Test
	void aBridgeOverStillWaterGetsSidesButABeachDoesNot() {
		TestGround lake = new TestGround(TestGround.AIR, 5).carrying(100).fill(new Pos(-5, -9, -5), new Pos(5, 0, 5), TestGround.WATER)
			.set(START.down(1), TestGround.STONE);
		assertEquals(ALL_AROUND, sides(lake));
		assertFalse(sides(lake.set(FLOOR, TestGround.STONE)).contains(FLOOR), "there is one already");
		assertEquals(Set.of(), sides(lake.set(START.down(2), TestGround.STONE)));
	}

	@Test
	void aBridgeHigherAboveTheWaterGetsSidesAsWell() {
		assertEquals(ALL_AROUND, sides(air.fill(new Pos(-5, -9, -5), new Pos(5, -2, 5), TestGround.WATER)));
	}

	@Test
	void aSideWhereNoBlockCanBePlacedGetsNone() {
		air.set(FLOOR, TestGround.FLOWING_LAVA);
		assertFalse(sides().contains(FLOOR));
	}

	@Test
	void onAPartialBlockItCannotPlaceTheSides() {
		TestGround soulSand = new TestGround(TestGround.AIR, 5).carrying(100).set(START, TestGround.SOUL_SAND);
		assertEquals(Set.of(), sides(soulSand));
	}

	@Test
	void withoutBlocksThereAreNoSides() {
		assertEquals(Set.of(), sides(air.carrying(0)));
	}

	private List<Pos> floor(Pos from, Pos to) {
		return new Paving(air, obstacles).floor(place(air, from), to);
	}

	private Set<Pos> sides() {
		return sides(air);
	}

	/** The blocks to place around a player at the start. */
	private Set<Pos> sides(TestGround ground) {
		return Set.copyOf(new Paving(ground, obstacles).sides(place(ground, START)));
	}

	private static Place place(TestGround ground, Pos pos) {
		return Place.of(pos, ground.cell(pos), ground.cell(pos.down(1)));
	}
}
