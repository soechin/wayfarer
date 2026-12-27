package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.ToIntBiFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StandChoiceTest {
	private static final Pos HERE = new Pos(0, 1, 0);
	private static final Pos NEAR = new Pos(1, 1, 0);
	private static final Pos FAR = new Pos(9, 1, 0);

	private static Map<Pos, Double> places(double near, double far) {
		Map<Pos, Double> places = new LinkedHashMap<>();
		places.put(HERE, 0.0);
		places.put(NEAR, near);
		places.put(FAR, far);
		return places;
	}

	private static StandChoice best(Map<Pos, Double> places, int highest, double each, ToIntBiFunction<Pos, Integer> count, BiPredicate<Pos, Integer> proves) {
		StandChoice.Search search = new StandChoice.Search(places, highest, each, count, proves);
		assertTrue(search.goOn(() -> true));
		return search.best();
	}

	private static StandChoice onTheGround(Map<Pos, Double> places, Map<Pos, Integer> blocks) {
		return best(places, 0, 0, (place, _) -> blocks.getOrDefault(place, 0), (_, _) -> true);
	}

	@Test
	void theLeastTimeForEachBlockDecides() {
		// 15 ticks for 1 block, or 50 for 6 and for 2.
		assertEquals(new StandChoice(FAR, 0), onTheGround(places(5, 40), Map.of(NEAR, 1, FAR, 6)));
		assertEquals(new StandChoice(NEAR, 0), onTheGround(places(5, 40), Map.of(NEAR, 1, FAR, 2)));
	}

	@Test
	void ofTwoThatAreEquallyGoodTheNearerOneIsTaken() {
		assertEquals(new StandChoice(NEAR, 0), onTheGround(places(20, 50), Map.of(NEAR, 2, FAR, 4)));
	}

	@Test
	void moreThanEnoughCountsNoMore() {
		assertEquals(new StandChoice(NEAR, 0), onTheGround(places(20, 30), Map.of(NEAR, StandChoice.ENOUGH, FAR, 10 * StandChoice.ENOUGH)));
	}

	@Test
	void helperBlocksTakeTheirTime() {
		// 5 ticks to walk and 10 to begin, and 30 for each helper block.
		Map<Pos, Double> places = places(5, 1_000);
		assertEquals(new StandChoice(NEAR, 2), best(places, 2, 30, (place, higher) -> place.equals(NEAR) ? 1 + 5 * higher : 0, (_, _) -> true));
		assertEquals(new StandChoice(NEAR, 0), best(places, 2, 30, (place, higher) -> place.equals(NEAR) ? 1 + higher : 0, (_, _) -> true));
	}

	@Test
	void aPlaceThatOnlySeemedGoodIsLeftOut() {
		assertEquals(new StandChoice(FAR, 0), best(places(5, 40), 0, 0, (_, _) -> 3, (place, _) -> place.equals(FAR)));
	}

	@Test
	void theSearchTellsHowGoodTheBestOneIs() {
		StandChoice.Search search = new StandChoice.Search(places(5, 40), 0, 0, (place, _) -> place.equals(FAR) ? 5 : 0, (_, _) -> true);
		assertEquals(Double.POSITIVE_INFINITY, search.least());
		assertTrue(search.goOn(() -> true));
		assertEquals((40.0 + StandChoice.BEGIN) / 5, search.least());
	}

	@Test
	void thereIsNoneWhereNothingCanBePlaced() {
		assertNull(onTheGround(places(5, 40), Map.of()));
	}

	@Test
	void theSearchEndsWhereNothingCanBeBetter() {
		Set<Pos> asked = new HashSet<>();
		StandChoice best = best(places(5, 10_000), 3, 10_000, (place, _) -> {
			asked.add(place);
			return place.equals(HERE) ? 0 : 1;
		}, (_, _) -> true);
		assertEquals(new StandChoice(NEAR, 0), best);
		assertEquals(Set.of(HERE, NEAR), asked);
	}

	@Test
	void withoutTimeItLooksAtOnePlaceEachTime() {
		StandChoice.Search search = new StandChoice.Search(places(5, 40), 0, 0, (place, _) -> place.equals(HERE) ? 0 : 6, (_, _) -> true);
		assertFalse(search.goOn(() -> false));
		assertNull(search.best());
		assertFalse(search.goOn(() -> false));
		assertEquals(new StandChoice(NEAR, 0), search.best());
		assertFalse(search.goOn(() -> false));
		assertTrue(search.goOn(() -> false));
		assertEquals(new StandChoice(NEAR, 0), search.best());
	}
}
