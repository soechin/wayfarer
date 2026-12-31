package wayfarer.core.penning;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;
import wayfarer.core.penning.Enclosure.Look;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pen is 5 blocks wide and 5 deep, south of the gate at 0,1,0. */
class EnclosureTest {
	private static final Pos GATE = new Pos(0, 1, 0);
	private static final Pos IN = new Pos(0, 1, 2);
	private static final Pos SOUTH = new Pos(0, 0, 1);
	private static final Map<Pos, Pos> GATES = Map.of(GATE, SOUTH);
	private static final Cell DIRT_PATH = Cell.of("dirt_path", false, false, 0.9375);
	private static final Cell CARPET = Cell.of("white_carpet", false, false, 0.0625);
	private static final double CHICKEN = 0.2;
	private static final double COW = 0.45;

	/** The fence around x from -wide to wide and z from 1 to deep. */
	private static TestGrid fenced(TestGrid grid, int wide, int deep) {
		for (int x = -wide - 1; x <= wide + 1; x++) grid.set(x, 1, 0, Cell.AVOID).set(x, 1, deep + 1, Cell.AVOID);
		for (int z = 1; z <= deep; z++) grid.set(-wide - 1, 1, z, Cell.AVOID).set(wide + 1, 1, z, Cell.AVOID);
		return grid;
	}

	private static TestGrid world() {
		return fenced(TestGrid.flat(-20, 20, 0), 2, 5);
	}

	private static Look look(Grid grid, Map<Pos, Pos> gates) {
		return Enclosure.around(grid, IN, gates::get);
	}

	private static Enclosure pen(int wide, int deep) {
		return look(fenced(TestGrid.flat(-20, 20, 0), wide, deep), GATES).pen();
	}

	private static String refused(Grid grid, Map<Pos, Pos> gates) {
		Look look = look(grid, gates);
		assertNull(look.pen());
		return look.none().text();
	}

	@Test
	void isWhatIsInsideOfTheFence() {
		Look look = look(world(), GATES);
		assertNull(look.none());
		assertEquals(25, look.pen().places().size());
		assertEquals(List.of(new Gate(GATE, SOUTH)), look.pen().gates());
	}

	@Test
	void aGapInTheFenceMakesItNoPen() {
		assertEquals("ERR NOT_ALLOWED | the fence around 0,1,2 is not closed, or it is larger than 1024 blocks: an animal gets from there to",
			refused(world().set(2, 1, 6, Cell.OPEN), GATES).replaceAll("(gets from there to) .*", "$1"));
	}

	@Test
	void alsoWhenThereIsAnotherFenceAroundAll() {
		TestGrid grid = fenced(TestGrid.flat(-20, 20, 0), 2, 5);
		for (int i = -8; i <= 8; i++) grid.set(i, 1, -8, Cell.AVOID).set(i, 1, 8, Cell.AVOID).set(-8, 1, i, Cell.AVOID).set(8, 1, i, Cell.AVOID);
		assertEquals(25, look(grid, GATES).pen().places().size());
		assertEquals("ERR NOT_ALLOWED | the fence around 0,1,2 is not closed, or it is larger than 1024 blocks: an animal gets from there to 0,1,-1 | hint=call "
			+ "inspect_area to find the gap, close it with place_block, such as with an oak_fence, then call it again", refused(grid.set(2, 1, 6, Cell.OPEN), GATES));
	}

	/** The player gets over the fence there. */
	@Test
	void aCarpetOnTheFenceIsNoGap() {
		TestGrid carpet = world().set(1, 2, 6, CARPET);
		assertEquals(25, look(carpet.notOntoFences(), GATES).pen().places().size());
		assertEquals(25, look(carpet.set(1, 0, 5, DIRT_PATH).notOntoFences(), GATES).pen().places().size(), "from a little lower");
	}

	@Test
	void aBlockRightBesideThatIsAStepOverTheFence() {
		TestGrid carpet = world().set(1, 2, 6, CARPET).set(1, 1, 5, Cell.SOLID);
		assertNull(look(carpet.notOntoFences(), GATES).pen());
	}

	@Test
	void whatIsNotLoadedIsUnknown() {
		assertEquals("0,1,2 is not loaded yet, so its blocks are unknown", look(TestGrid.flat(-1, 1, 0), GATES).none().reason());
		assertEquals("a part of what is around 0,1,2 is not loaded yet, so its blocks are unknown", look(TestGrid.flat(-3, 3, 0), GATES).none().reason());
	}

	@Test
	void thePlaceHasToBeOneToStandAt() {
		assertEquals("ERR INVALID_ARGUMENT | no animal can stand at 0,1,2 | hint=name a block of air right above the ground inside of the fence",
			refused(world().set(0, 1, 2, Cell.AVOID), GATES));
	}

	@Test
	void needsAGateThatLeadsIntoIt() {
		String none = "ERR NOT_ALLOWED | the fence around 0,1,2 has no fence gate with a place to stand right in front of it and behind it | hint=break one block of the "
			+ "fence with break_block where the ground is level, place a fence gate there with place_block, such as oak_fence_gate, then call it again";
		assertEquals(none, refused(world(), Map.of()));
		assertEquals(none, refused(world(), Map.of(GATE, new Pos(1, 0, 0))), "one that faces along the fence");
		assertEquals(none, refused(world().set(0, 1, -1, Cell.AVOID), GATES), "with something in front of it");
	}

	@Test
	void aDirtPathCanLeadUpToTheGateAndBehindIt() {
		TestGrid outside = world().set(0, 0, -1, DIRT_PATH);
		assertEquals(List.of(new Gate(GATE, SOUTH)), look(outside, GATES).pen().gates());
		assertEquals(List.of(new Gate(GATE, SOUTH)), look(outside.set(0, 0, 1, DIRT_PATH), GATES).pen().gates());
		assertNull(look(world(), Map.of(GATE.up(1), SOUTH)).pen(), "a gate that is one block too high");
	}

	@Test
	void whoeverIsPastTheMiddleOfTheFenceIsIn() {
		Enclosure pen = pen(2, 5);
		assertTrue(pen.holds(new Footprint(0.5, 1, 2.5, COW)));
		assertFalse(pen.holds(new Footprint(0.5, 1, -0.5, COW)));
		assertTrue(pen.holds(new Footprint(-2.175, 1, 0.825, CHICKEN)), "at the fence on both sides of a corner, with the middle of the body in its block");
		assertTrue(pen.holds(new Footprint(3.175, 1, 5.5, CHICKEN)), "at one side");
		assertFalse(pen.holds(new Footprint(3.825, 1, 5.5, CHICKEN)), "there, but outside");
		assertFalse(pen.holds(new Footprint(0.5, 1, 0.9, COW)), "half in the gate");
		assertTrue(pen.holds(new Footprint(0.5, 1, 1.075, COW)), "right behind it");
	}

	@Test
	void whoeverHopsOrStandsOnASlabThereIsInAsWell() {
		Enclosure pen = pen(2, 5);
		assertTrue(pen.holds(new Footprint(0.5, 2.2, 2.5, COW)));
		assertTrue(pen.holds(new Footprint(0.5, 0.5, 2.5, COW)));
		assertFalse(pen.holds(new Footprint(0.5, 3, 2.5, COW)), "on something over it");
	}

	@Test
	void thePlayerWaitsWhereTheAnimalGetsClearOfTheGate() {
		Enclosure pen = pen(2, 5);
		Gate gate = pen.gates().getFirst();
		assertEquals(new Pos(-2, 1, 3), pen.waitingPlaces(gate).getFirst(), "off to the side, to see the gate past it");
		assertFalse(pen.waitingPlaces(gate).contains(new Pos(0, 1, 3)), "it would stop between the posts");
		assertTrue(pen.waitingPlaces(gate).contains(new Pos(0, 1, 4)));
	}

	@Test
	void aSmallPenHasNoSuchPlace() {
		Enclosure pen = pen(1, 3);
		assertEquals(List.of(), pen.waitingPlaces(pen.gates().getFirst()));
		assertNull(pen.waitingPlace(pen.gates().getFirst(), world()));
		Enclosure narrow = pen(0, 4);
		assertEquals(List.of(new Pos(0, 1, 4)), narrow.waitingPlaces(narrow.gates().getFirst()), "as deep as the hint says");
	}

	/** As with water, or a hopper: animals get into that and onto it. */
	@Test
	void thePlayerWaitsOnlyWhereTheyGetTo() {
		Enclosure pen = pen(2, 5);
		Gate gate = pen.gates().getFirst();
		assertEquals(new Pos(-2, 1, 3), pen.waitingPlace(gate, world()));
		TestGrid water = world().set(-2, 1, 3, Cell.WATER);
		assertEquals(new Pos(2, 1, 3), pen.waitingPlace(gate, water));
		TestGrid cutOff = world();
		for (int x = -2; x <= 2; x++) cutOff.set(x, 1, 2, Cell.AVOID);
		assertNull(pen.waitingPlace(gate, cutOff));
	}

	/** The best places are in a corner that is closed off, and where the player begins they may swim. */
	@Test
	void ofThoseThatTheyGetToThePlayerWaitsInTheBest() {
		Enclosure pen = pen(2, 5);
		Gate gate = pen.gates().getFirst();
		TestGrid corner = world().set(-2, 1, 2, Cell.AVOID).set(-1, 1, 3, Cell.AVOID).set(-2, 1, 4, Cell.AVOID);
		assertTrue(corner.standable(new Pos(-2, 1, 3)));
		assertEquals(new Pos(2, 1, 3), pen.waitingPlace(gate, corner));
		assertEquals(new Pos(2, 1, 3), pen.waitingPlace(gate, corner.set(0, 1, 1, Cell.WATER)));
		assertNull(pen.waitingPlace(gate, corner.set(2, 1, 2, Cell.AVOID).set(1, 1, 2, Cell.AVOID).set(0, 1, 2, Cell.AVOID).set(-1, 1, 2, Cell.AVOID)));
	}

	/** The gate is open, and the place behind it closed off, so they get out of the pen, but to no other of its 930 places. */
	@Test
	void oneSearchTellsOfAllPlaces() {
		TestGrid grid = fenced(TestGrid.flat(-20, 40, 0), 15, 30);
		Enclosure pen = look(grid, GATES).pen();
		grid.set(0, 1, 0, Cell.OPEN).set(-1, 1, 1, Cell.AVOID).set(1, 1, 1, Cell.AVOID).set(0, 1, 2, Cell.AVOID);
		int[] looks = new int[1];
		Grid counting = (x, y, z) -> {
			looks[0]++;
			return grid.cell(x, y, z);
		};
		assertNull(pen.waitingPlace(pen.gates().getFirst(), counting));
		assertTrue(looks[0] < 100 * 61 * 61, "it looked at " + looks[0] + " blocks, and 61 by 61 columns are loaded");
	}

	@Test
	void theLeadComesOffFarFromTheGate() {
		Enclosure large = pen(4, 12);
		assertEquals(new Pos(0, 1, 6), large.farPlaces(large.gates().getFirst()).getFirst());
		Enclosure small = pen(2, 5);
		assertEquals(new Pos(-2, 1, 5), small.farPlaces(small.gates().getFirst()).getFirst(), "as far as it goes");
	}

	@Test
	void aPenCanHaveMoreThanOneGate() {
		Pos east = new Pos(3, 1, 3);
		Enclosure pen = look(world(), Map.of(GATE, SOUTH, east, new Pos(1, 0, 0))).pen();
		assertEquals(Set.of(new Gate(GATE, SOUTH), new Gate(east, new Pos(-1, 0, 0))), Set.copyOf(pen.gates()));
	}
}
