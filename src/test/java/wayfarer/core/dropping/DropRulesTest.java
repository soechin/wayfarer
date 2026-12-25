package wayfarer.core.dropping;

import org.junit.jupiter.api.Test;
import wayfarer.core.dropping.DropRules.Choice;
import wayfarer.core.dropping.DropRules.Landing;
import wayfarer.core.dropping.DropRules.Way;
import wayfarer.core.items.Stack;
import wayfarer.core.items.Stack.Part;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DropRulesTest {
	@Test
	void withoutANumberAllOfItGoes() {
		assertEquals(List.of(new Part(0, 5), new Part(2, 64)), choose("dirt", null, stack("dirt", 5), stack("stone", 5), stack("dirt", 64)).parts());
	}

	@Test
	void smallStacksGoFirst() {
		assertEquals(List.of(new Part(1, 10), new Part(0, 20)), choose("dirt", 30, stack("dirt", 64), stack("dirt", 10)).parts());
	}

	@Test
	void theLastStackIsLeftAloneWhenTheOthersAreEnough() {
		assertEquals(List.of(new Part(1, 10)), choose("dirt", 10, stack("dirt", 64), stack("dirt", 10)).parts());
	}

	@Test
	void anEnchantedToolStaysAsLongAsPossible() {
		assertEquals(List.of(new Part(1, 1)), choose("bow", 1, new Stack("bow", 1, 1, 5), new Stack("bow", 1, 0, 300)).parts());
	}

	@Test
	void ofToolsTheMostWornOneGoesFirst() {
		assertEquals(List.of(new Part(1, 1)), choose("bow", 1, new Stack("bow", 1, 0, 300), new Stack("bow", 1, 0, 5)).parts());
	}

	@Test
	void ofEqualStacksTheFirstOneGoes() {
		assertEquals(List.of(new Part(0, 64)), choose("dirt", 64, stack("dirt", 64), stack("dirt", 64)).parts());
	}

	@Test
	void whatIsNotCarriedCannotBeDropped() {
		Choice choice = choose("dirt", null, stack("stone", 5));
		assertEquals("ERR NO_ITEM | you carry no dirt in the inventory | hint=call get_status to see what you carry", choice.answer().text());
		assertEquals(List.of(), choice.parts());
	}

	@Test
	void exactlyAsManyAsAreCarriedCanGo() {
		assertEquals(List.of(new Part(0, 5), new Part(1, 10)), choose("dirt", 15, stack("dirt", 5), stack("dirt", 10)).parts());
	}

	@Test
	void whenThereAreTooFewNoneGoes() {
		Choice choice = choose("dirt", 16, stack("dirt", 5), stack("dirt", 10));
		assertEquals("ERR NO_ITEM | you carry only 15 dirt | hint=leave out count to drop all of it", choice.answer().text());
		assertEquals(List.of(), choice.parts());
	}

	@Test
	void itIsThrownAsFarAwayAsPossible() {
		assertEquals(new Way(null, 1), DropRules.way(List.of(lands(3), lands(4), lands(2)), null));
	}

	@Test
	void itIsThrownAsCloseToTheTargetAsPossible() {
		assertEquals(new Way(null, 2), DropRules.way(List.of(lands(3), lands(4), lands(2)), "9,64,9"));
	}

	@Test
	void aWayOnWhichItComesBackIsNotTaken() {
		assertEquals(new Way(null, 0), DropRules.way(List.of(lands(3), comesBack("1,64,1", 4)), null));
	}

	@Test
	void whereItAlwaysComesBackNothingIsThrown() {
		Way way = DropRules.way(List.of(comesBack("0,64,0", 1), comesBack("1,64,1", 2)), null);
		assertEquals("ERR NOT_ALLOWED | there is too little room around you: it would land at 1,64,1, where you would pick it up again"
			+ " | hint=go to where there is more room, with goto or out of a hole with make_path, then call drop again", way.answer().text());
		assertEquals(-1, way.landing());
	}

	@Test
	void nothingIsThrownTowardATargetTooClose() {
		assertEquals("ERR NOT_ALLOWED | thrown toward 1,64,0, it would land at 1,64,1, where you would pick it up again"
			+ " | hint=leave out x, y and z, or name a place farther away", DropRules.way(List.of(comesBack("1,64,1", 1)), "1,64,0").answer().text());
	}

	private static Choice choose(String item, Integer count, Stack... carried) {
		return DropRules.choose(item, count, List.of(carried));
	}

	private static Stack stack(String id, int count) {
		return new Stack(id, count, 0, null);
	}

	private static Landing lands(double distance) {
		return new Landing("0,64,0", distance, false);
	}

	private static Landing comesBack(String pos, double distance) {
		return new Landing(pos, distance, true);
	}
}
