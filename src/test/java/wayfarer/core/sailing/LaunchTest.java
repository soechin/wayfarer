package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LaunchTest {
	/** The water is at height 0. */
	private static final Sea SEA = Sea.open(9, 9);

	private static Set<Pos> corners(Pos place) {
		return Launch.from(Map.of(place, 7.0), SEA).stream().map(Voyage.Start::corner).collect(Collectors.toSet());
	}

	@Test
	void putsItOntoTheWaterBesideAPlaceOnEachSide() {
		assertEquals(Set.of(new Pos(4, 0, 2), new Pos(5, 0, 2)), corners(new Pos(4, 1, 0)), "to the south");
		assertEquals(Set.of(new Pos(4, 0, 7), new Pos(5, 0, 7)), corners(new Pos(4, 1, 8)), "to the north");
		assertEquals(Set.of(new Pos(2, 0, 4), new Pos(2, 0, 5)), corners(new Pos(0, 1, 4)), "to the east");
		assertEquals(Set.of(new Pos(7, 0, 4), new Pos(7, 0, 5)), corners(new Pos(8, 1, 4)), "to the west");
	}

	@Test
	void saysFromWhereAndHowLongItTakesToGetThere() {
		Pos place = new Pos(4, 1, 0);
		for (Voyage.Start start : Launch.from(Map.of(place, 7.0), SEA)) {
			assertEquals(place, start.from());
			assertEquals(7, start.ticks());
		}
	}

	/** Derived: 128 blocks at 4.63 ticks for each take 593. */
	@Test
	void walksOnlySoFar() {
		Pos place = new Pos(4, 1, 0);
		assertEquals(2, Launch.from(Map.of(place, 592.0), SEA).size());
		assertTrue(Launch.from(Map.of(place, 594.0), SEA).isEmpty());
	}

	@Test
	void reachesDownFromUpToTwoBlocksAboveTheWater() {
		assertEquals(2, corners(new Pos(4, 0, 0)).size(), "as high as the water, as for a swimmer");
		assertEquals(2, corners(new Pos(4, 2, 0)).size(), "2 blocks above it");
		assertTrue(corners(new Pos(4, 3, 0)).isEmpty(), "3 blocks above it");
	}

	@Test
	void whoIsUnderWaterComesUpFirst() {
		assertEquals(new Pos(4, 0, 4), Launch.surface(SEA.land(), new Pos(4, -9, 4)));
		assertEquals(new Pos(4, 0, 4), Launch.surface(SEA.land(), new Pos(4, 0, 4)), "at the surface");
	}

	@Test
	void thereIsNoneInland() {
		assertTrue(corners(new Pos(-3, 1, 0)).isEmpty());
	}

	/** Derived: 2.5 ticks for a block. */
	@Test
	void oneThatFloatsBeginsAtTheCornersAroundIt() {
		List<Voyage.Start> starts = Launch.afloat(new Boat(4.25, 5, 0, 0, 0, 0), 0);
		assertEquals(Set.of(new Pos(4, 0, 5), new Pos(5, 0, 5), new Pos(4, 0, 6), new Pos(5, 0, 6)), starts.stream().map(Voyage.Start::corner).collect(Collectors.toSet()));
		assertEquals(0.625, starts.stream().filter(start -> start.corner().equals(new Pos(4, 0, 5))).findFirst().orElseThrow().ticks(), 1e-9);
		assertTrue(starts.stream().allMatch(start -> start.from() == null));
	}
}
