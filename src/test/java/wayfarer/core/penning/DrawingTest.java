package wayfarer.core.penning;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.nav.TestGrid;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The gate is at 0,1,0, and the pen south of it. */
class DrawingTest {
	private static final Pos GATE = new Pos(0, 1, 0);
	/** Right in front of the gate. */
	private static final Pos BEFORE = new Pos(0, 1, -1);
	private static final double COW = 0.45;
	/** Vanilla: {@code Leashable.LEASH_ELASTIC_DIST}. */
	private static final double TAUT = 6;

	/** A pen that is 5 deep and goes so many blocks to the west and to the east of the gate. */
	private static TestGrid pen(int west, int east) {
		TestGrid grid = TestGrid.flat(-20, 20, 0);
		for (int x = -west - 1; x <= east + 1; x++) grid.set(x, 1, 0, Cell.AVOID).set(x, 1, 6, Cell.AVOID);
		for (int z = 1; z <= 5; z++) grid.set(-west - 1, 1, z, Cell.AVOID).set(east + 1, 1, z, Cell.AVOID);
		return grid;
	}

	private static Drawing drawing(TestGrid grid, Pos animal, double taut) {
		Enclosure pen = Enclosure.around(grid, new Pos(0, 1, 2), Map.of(GATE, new Pos(0, 0, 1))::get).pen();
		return new Drawing(pen, pen.gates().getFirst(), List.copyOf(Region.around(grid, animal, 256).ticks().keySet()), taut);
	}

	private static Footprint cow(Pos at) {
		return new Footprint(at.x() + 0.5, 1, at.z() + 0.5, COW);
	}

	private static Pos place(TestGrid grid, Pos animal, double taut) {
		return drawing(grid, animal, taut).place(cow(animal), _ -> true);
	}

	@Test
	void fromAPlaceOnTheMiddleLineTheAnimalComesRightUpToTheGate() {
		assertEquals(new Pos(0, 1, 5), place(pen(2, 2), BEFORE, TAUT), "as far from the gate as the lead is slack");
		assertEquals(new Pos(0, 1, 4), place(pen(2, 2), BEFORE, TAUT - 1));
	}

	@Test
	void thePlayerHasToSeeTheGateFromThere() {
		assertEquals(new Pos(1, 1, 2), drawing(pen(2, 2), BEFORE, TAUT).place(cow(BEFORE), p -> p.x() > 0), "farther away it would draw the animal past the gate");
		assertNull(drawing(pen(2, 2), BEFORE, TAUT).place(cow(BEFORE), _ -> false));
	}

	@Test
	void oneBesideTheGateIsDrawnFromTheOtherSide() {
		assertEquals(new Pos(-1, 1, 4), place(pen(2, 2), new Pos(2, 1, -1), TAUT));
	}

	@Test
	void besideAGateInTheCornerItWouldGoAroundThatInstead() {
		Pos east = new Pos(2, 1, -1);
		assertNull(place(pen(0, 4), east, TAUT), "the pen goes on to the side where it is, so that the player cannot stand on the other one");
		assertFalse(drawing(pen(0, 4), east, TAUT).works(cow(east)));
		assertTrue(drawing(pen(0, 4), BEFORE, TAUT).works(cow(BEFORE)), "from before the gate it comes");
	}

	@Test
	void thePlayerLeadsThatOneStraightAwayFromTheGateFirst() {
		Pos east = new Pos(2, 1, -1);
		assertEquals(new Pos(0, 1, -7), drawing(pen(0, 4), east, TAUT).leadingPlace(cow(east)), "as far as the lead is slack");
	}

	@Test
	void oneThatFindsNoWayToTheGateComesFromNowhere() {
		TestGrid grid = pen(2, 2);
		for (int x = -20; x <= 20; x++) grid.set(x, 1, -3, Cell.AVOID);
		Pos beyond = new Pos(0, 1, -4);
		assertFalse(drawing(grid, beyond, TAUT).works(cow(beyond)));
		assertNull(drawing(grid, beyond, TAUT).leadingPlace(cow(beyond)));
		Pos air = BEFORE.up(5);
		assertFalse(drawing(pen(2, 2), air, TAUT).works(cow(new Pos(3, 1, -1))), "it stands nowhere yet");
	}
}
