package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwimTest {
	/** In a channel from west to east, one block wide. */
	private static final Pos HERE = new Pos(0, 0, 0);
	private static final Pos EAST = new Pos(1, 0, 0);
	private static final Pos WEST = new Pos(-1, 0, 0);
	private static final Pos NORTH_SHORE = new Pos(0, 1, -1);
	private static final Pos SOUTH_SHORE = new Pos(0, 1, 1);

	private final TestGrid channel = channel();

	@Test
	void swimsAlongTheSurfaceAndOntoTheShore() {
		assertMoves(Set.of(EAST, WEST, NORTH_SHORE, SOUTH_SHORE), HERE);
	}

	/** Derived: 0.098 and 0.175 blocks per tick. */
	@Test
	void toRiseTakesLessTimeThanToSwimToASide() {
		channel.set(0, 1, 0, Cell.WATER);
		assertEquals(1 / 0.175, ticks(HERE, HERE.up(1)), 1e-6);
		channel.set(0, 1, 0, Cell.OPEN);
		assertEquals(1 / 0.098, ticks(HERE, EAST), 1e-6);
	}

	@Test
	void underWaterItOnlyRises() {
		for (int x = -1; x <= 1; x++) channel.set(x, 1, 0, Cell.WATER);
		assertMoves(Set.of(HERE.up(1)), HERE);
	}

	@Test
	void theFootOfAWaterfallHasAWayToASide() {
		channel.set(0, 1, 0, Cell.WATER);
		assertMoves(Set.of(HERE.up(1), EAST, WEST), HERE);
	}

	@Test
	void aWaterfallHasAWayDown() {
		channel.set(0, 2, 0, Cell.WATER).set(0, 1, 0, Cell.WATERFALL).set(0, -1, 0, Cell.WATER);
		assertMoves(Set.of(HERE.up(1)), HERE.up(2), "from the stream that runs over the edge");
		assertMoves(Set.of(HERE.up(2), HERE), HERE.up(1), "into the lake");
		assertMoves(Set.of(HERE.up(1), EAST, WEST), HERE, "not down to the bottom of the lake");
	}

	/** Derived: 0.225 blocks per tick. */
	@Test
	void toDiveTakesLessTimeThanToRise() {
		channel.set(0, 1, 0, Cell.WATERFALL);
		assertEquals(1 / 0.225, ticks(HERE.up(1), HERE), 1e-6);
	}

	@Test
	void underACeilingThereIsNoWay() {
		channel.set(0, 1, 0, Cell.SOLID);
		assertMoves(Set.of(), HERE);
	}

	@Test
	void doesNotSwimUnderACeiling() {
		channel.set(1, 1, 0, Cell.SOLID);
		assertMoves(Set.of(WEST, NORTH_SHORE, SOUTH_SHORE), HERE);
	}

	@Test
	void aShoreHigherThanTheWaterIsAWall() {
		channel.set(0, 1, 1, Cell.SOLID).set(0, 1, -1, Cell.floor(0.5));
		assertMoves(Set.of(EAST, WEST), HERE);
	}

	@Test
	void aShoreCanBeLowerThanTheWater() {
		channel.set(0, 0, 1, Cell.floor(0.9375)).set(0, 0, -1, Cell.OPEN).set(0, -1, -1, Cell.SOLID);
		assertMoves(Set.of(EAST, WEST, new Pos(0, 0, 1), new Pos(0, 0, -1)), HERE);
	}

	@Test
	void theShoreNeedsRoomForTheBody() {
		channel.set(0, 2, 1, Cell.SOLID).set(0, 1, -1, Cell.HARMFUL);
		assertMoves(Set.of(EAST, WEST), HERE);
	}

	@Test
	void toGetOutItNeedsRoomAboveTheWater() {
		channel.set(0, 2, 0, Cell.SOLID);
		assertMoves(Set.of(EAST, WEST), HERE);
	}

	@Test
	void inAFloodedTunnelThePlayerWalksOutOnTheBottom() {
		channel.set(0, 0, 1, Cell.OPEN).set(0, -1, 1, Cell.SOLID).set(0, 2, 0, Cell.SOLID).set(0, 2, 1, Cell.SOLID).set(0, 1, -1, Cell.SOLID);
		assertMoves(Set.of(EAST, WEST), HERE);
		channel.set(0, -1, 0, Cell.SOLID);
		assertMoves(Set.of(EAST, WEST, new Pos(0, 0, 1)), HERE);
		channel.set(0, 1, 1, Cell.SOLID);
		assertMoves(Set.of(EAST, WEST), HERE);
	}

	@Test
	void aDoorwayIsNoShore() {
		channel.door(0, 1, 1, 1, 0);
		assertMoves(Set.of(EAST, WEST, NORTH_SHORE), HERE);
	}

	@Test
	void aLadderAboveTheWaterIsAWayOut() {
		channel.set(0, 1, 0, Cell.climbable(0, 1)).set(0, 0, 1, Cell.SOLID).set(0, 1, 1, Cell.SOLID).set(0, 2, 1, Cell.SOLID);
		assertMoves(Set.of(HERE.up(1), EAST, WEST, NORTH_SHORE), HERE);
		channel.set(0, 2, 0, Cell.SOLID);
		assertMoves(Set.of(EAST, WEST), HERE, "no room for the head there, nor to get to the shore");
	}

	@Test
	void vinesAboveTheWaterAreInNobodysWay() {
		channel.set(1, 1, 0, Cell.climbable(0, 0));
		assertMoves(Set.of(EAST, WEST, NORTH_SHORE, SOUTH_SHORE), HERE);
	}

	@Test
	void whoeverStandsAshoreDoesNotGoIntoTheWater() {
		assertTrue(Moves.from(channel, SOUTH_SHORE).stream().noneMatch(move -> channel.swims(move.to())));
	}

	private void assertMoves(Set<Pos> expected, Pos from) {
		assertMoves(expected, from, null);
	}

	private void assertMoves(Set<Pos> expected, Pos from, String when) {
		List<Moves.Move> moves = Swim.from(channel, from);
		assertEquals(expected, moves.stream().map(Moves.Move::to).collect(Collectors.toSet()), when);
		assertEquals(expected.size(), moves.size(), when);
	}

	private double ticks(Pos from, Pos to) {
		return Swim.from(channel, from).stream().filter(move -> move.to().equals(to)).findFirst().orElseThrow().ticks();
	}

	private static TestGrid channel() {
		TestGrid g = TestGrid.flat(-5, 5, 0);
		for (int x = -5; x <= 5; x++) g.set(x, 0, 0, Cell.WATER);
		return g;
	}
}
