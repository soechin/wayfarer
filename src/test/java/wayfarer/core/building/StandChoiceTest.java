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
	void theLastBlockNearbyIsNotLeftBehindForManyFarAway() {
		assertEquals(new StandChoice(NEAR, 0), onTheGround(places(5, 40), Map.of(NEAR, 1, FAR, 1_000)));
	}

	@Test
	void ofTwoPlacesSideBySideTheOneForMoreBlocksIsTaken() {
		// 5 ticks to walk and 10 to begin with 1 block, or 10 to walk and 10 to begin with 5 of them.
		assertEquals(new StandChoice(FAR, 0), onTheGround(places(5, 10), Map.of(NEAR, 1, FAR, 5)));
	}

	@Test
	void ofTwoThatAreEquallyGoodTheNearerOneIsTaken() {
		assertEquals(new StandChoice(NEAR, 0), onTheGround(places(20, 25), Map.of(NEAR, 1, FAR, 2)));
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
		assertEquals(40 + StandChoice.BEGIN / 5.0, search.least());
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

	private static StandChoice pillar(Map<Pos, Double> places, int highest, ToIntBiFunction<Pos, Integer> count, double sooner) {
		StandChoice.Search search = new StandChoice.Pillars(places, highest, 30, count, (_, _) -> true, sooner);
		assertTrue(search.goOn(() -> true));
		return search.best();
	}

	@Test
	void aPillarGoesWhereItGetsAtTheMostForItsTime() {
		// 5 ticks to walk, 10 to begin and 30 for the helper block, and 10 to walk for three times as many. Beside each other, the way hardly counts.
		assertEquals(new StandChoice(FAR, 1), pillar(places(5, 10), 1, (place, _) -> place.equals(FAR) ? 3 : place.equals(NEAR) ? 1 : 0, Double.POSITIVE_INFINITY));
		assertEquals(new StandChoice(NEAR, 1), pillar(places(5, 500), 1, (place, _) -> place.equals(FAR) ? 3 : place.equals(NEAR) ? 1 : 0, Double.POSITIVE_INFINITY));
	}

	@Test
	void aHigherOneHasToBeWorthIt() {
		// 45 ticks for 5 blocks, and 75 for 6 of them or 10.
		assertEquals(new StandChoice(NEAR, 1), pillar(places(5, 1_000), 2, (place, higher) -> place.equals(NEAR) ? 4 + higher : 0, Double.POSITIVE_INFINITY));
		assertEquals(new StandChoice(NEAR, 2), pillar(places(5, 1_000), 2, (place, higher) -> place.equals(NEAR) ? 5 * higher : 0, Double.POSITIVE_INFINITY));
	}

	@Test
	void whoIsAtWorkSoonerOnFootNeedsNone() {
		ToIntBiFunction<Pos, Integer> many = (place, _) -> place.equals(NEAR) ? 1_000 : 0;
		assertEquals(new StandChoice(NEAR, 1), pillar(places(5, 1_000), 2, many, 46));
		assertNull(pillar(places(5, 1_000), 2, many, 45));
		// Of two helper blocks there is one that takes no longer.
		assertEquals(new StandChoice(NEAR, 1), pillar(places(5, 1_000), 2, (place, higher) -> place.equals(NEAR) ? 1_000 * higher : 0, 75));
	}

	@Test
	void theSearchTellsHowSoonThePlayerIsAtWork() {
		StandChoice.Search search = new StandChoice.Search(places(5, 40), 2, 30, (place, higher) -> place.equals(FAR) && higher == 2 ? 7 : 0, (_, _) -> true);
		assertTrue(search.goOn(() -> true));
		assertEquals(40 + StandChoice.BEGIN + 2 * 30, search.ticks());
	}

	@Test
	void withoutTimeItLooksAtOnePlaceEachTime() {
		StandChoice.Search search = new StandChoice.Search(places(5, 40), 0, 0, (place, _) -> place.equals(HERE) ? 0 : 6, (_, _) -> true);
		assertFalse(search.goOn(() -> false));
		assertNull(search.best());
		assertFalse(search.goOn(() -> false));
		assertEquals(new StandChoice(NEAR, 0), search.best());
		assertTrue(search.goOn(() -> false));
		assertEquals(new StandChoice(NEAR, 0), search.best());
	}
}
