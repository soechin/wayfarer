package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpillTest {
	private static final Pos BLOCK = new Pos(0, 10, 0);

	/** Whether what drops there comes over a hopper, when the ground is at 0. The block below the one that goes is still there, as in a pillar. */
	private static boolean reaches(Pos hopper, Map<Pos, Double> filled) {
		Map<Pos, Double> there = new HashMap<>(filled);
		there.put(BLOCK.down(1), 1.0);
		return Spill.reaches(BLOCK, place -> place.y() == 0 ? 1 : there.getOrDefault(place, 0.0), hopper.up(1)::equals);
	}

	private static boolean reaches(Pos hopper) {
		return reaches(hopper, Map.of());
	}

	private static Map<Pos, Double> full(Stream<Pos> blocks) {
		return blocks.collect(Collectors.toMap(block -> block, _ -> 1.0));
	}

	@Test
	void itFallsIntoAHopperBesideTheBlockBelow() {
		for (Pos beside : BLOCK.down(1).beside()) assertTrue(reaches(beside));
		assertTrue(reaches(new Pos(1, 9, 1)), "around the corner");
		assertTrue(reaches(new Pos(1, 2, 0)), "far down");
	}

	@Test
	void whatIsUnderTheBlockTakesItAtOnce() {
		assertTrue(Spill.reaches(BLOCK, _ -> 1, BLOCK::equals));
	}

	@Test
	void theRimOfOneAsHighKeepsItOut() {
		assertFalse(reaches(new Pos(1, 10, 0)));
		assertFalse(reaches(new Pos(1, 11, 0)));
	}

	@Test
	void aFullBlockOverTheHopperKeepsItOut() {
		assertFalse(reaches(new Pos(1, 8, 0), Map.of(new Pos(1, 9, 0), 1.0)));
	}

	@Test
	void whatDoesNotFillThePlaceOverTheHopperKeepsItOutOnlyWhereItGetsNoFartherByThen() {
		assertTrue(reaches(new Pos(1, 9, 0), Map.of(new Pos(1, 10, 0), 0.875)), "mud beside the block");
		assertFalse(reaches(new Pos(2, 8, 0), Map.of(new Pos(2, 9, 0), 0.875)), "mud 2 blocks away");
		assertTrue(reaches(new Pos(2, 7, 0), Map.of(new Pos(2, 8, 0), 0.875)), "mud farther down");
	}

	@Test
	void whatLiesOnSomethingFallsNoFarther() {
		for (double height : List.of(1.0, 0.5)) {
			Map<Pos, Double> floor = IntStream.rangeClosed(-3, 3).boxed().flatMap(x -> IntStream.rangeClosed(-3, 3).mapToObj(z -> BLOCK.offset(x, -1, z)))
				.collect(Collectors.toMap(place -> place, _ -> height));
			assertFalse(reaches(new Pos(1, 3, 0), floor));
		}
	}

	@Test
	void aWallAllAroundKeepsItOut() {
		assertFalse(reaches(new Pos(1, 5, 0), full(BLOCK.beside().stream())));
	}

	@Test
	void itGetsUnderAWallThatHangsBesideIt() {
		Set<Pos> wall = Set.of(new Pos(1, 10, 0), new Pos(1, 9, 0), new Pos(1, 8, 0), new Pos(2, 9, 0));
		Pos over = new Pos(2, 5, 0);
		assertTrue(Spill.reaches(BLOCK, place -> wall.contains(place) ? 1 : 0, over::equals), "around it and below it");
		assertFalse(Spill.reaches(BLOCK, place -> wall.contains(place) || place.y() == 6 ? 1 : 0, over::equals), "onto a floor");
	}

	@Test
	void theDeeperItFallsTheFartherItGets() {
		assertFalse(reaches(new Pos(2, 9, 0)));
		assertTrue(reaches(new Pos(2, 8, 0)));
		assertEquals(List.of(1, 1, 1, 2, 2, 3), Stream.of(-0.875, 0.0, 0.125, 1.0, 7.0, 9.0).map(Spill::aside).toList());
	}
}
