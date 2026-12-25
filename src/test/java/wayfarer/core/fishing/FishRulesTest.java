package wayfarer.core.fishing;

import org.junit.jupiter.api.Test;
import wayfarer.core.items.Stack;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FishRulesTest {
	private static final Stack DIRT = new Stack("dirt", 64, 0, null);
	private static final String ELSEWHERE = " | hint=go to another place on the shore, with nothing between you and the water, and call fish again";

	@Test
	void aCountOfOneTo64IsFine() {
		assertNull(FishRules.count(null));
		assertNull(FishRules.count(1));
		assertNull(FishRules.count(64));
	}

	@Test
	void anyOtherCountIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | count must be from 1 to 64", FishRules.count(0).text());
		assertEquals("ERR INVALID_ARGUMENT | count must be from 1 to 64", FishRules.count(65).text());
	}

	@Test
	void withoutARodThereIsNoFishing() {
		assertRefused("ERR NO_ITEM | you carry no fishing_rod | hint=craft one from 3 stick and 2 string", DIRT);
	}

	@Test
	void theRodInHandIsTaken() {
		assertRod(2, 2, DIRT, rod(0, 64), rod(0, 6));
	}

	@Test
	void otherwiseTheFirstOne() {
		assertRod(1, 0, DIRT, rod(0, 6), rod(0, 64));
	}

	@Test
	void theOneWithTheMostEnchantmentsComesFirst() {
		assertRod(2, 0, rod(0, 64), rod(1, 64), rod(3, 30), rod(2, 64));
	}

	@Test
	void anEnchantedOneKeepsItsLastUses() {
		assertRod(1, 0, rod(2, 10), rod(0, 64));
		assertRod(0, 1, rod(2, 11), rod(0, 64));
	}

	@Test
	void noRodIsUsedUntilItBreaks() {
		assertRod(1, 0, rod(0, 5), rod(0, 6));
		assertRefused("ERR NO_ITEM | the fishing_rod you carry is about to break, and one with enchantments keeps its last 10 uses for a repair"
			+ " | hint=repair it with anvil, or craft one from 3 stick and 2 string", rod(0, 5), rod(1, 10));
	}

	@Test
	void oneThatDoesNotWearOutIsTaken() {
		assertRod(0, 0, new Stack("fishing_rod", 1, 0, null));
	}

	@Test
	void saysWhyNoCastIsPossible() {
		assertEquals("ERR CANNOT_REACH | you can only fish while you stand on something or ride, with your head above water"
			+ " | hint=go to the shore with goto, and call fish again", FishRules.noFooting().text());
		assertEquals("ERR CANNOT_REACH | there is no still water with air above it within 12 blocks of you, at most as high as your eyes"
			+ " | hint=call find_blocks with water, then go to its shore with goto", FishRules.noWater().text());
		assertEquals("ERR CANNOT_REACH | you cannot fish well from here: the bobber may miss the water, the nearest of which is at 1,2,3, or its bank may hold"
			+ " back what you catch | hint=go right to the edge of the water, where its bank is lowest and nothing is in between, and call fish again;"
			+ " when that fails too, go to wider water", FishRules.noWay("1,2,3").text());
	}

	@Test
	void saysWhereTheBobberIsInstead() {
		assertEquals("ERR NOT_CAUGHT | the bobber landed at 1,2,3 on stone and not in the water" + ELSEWHERE, FishRules.ashore("stone", "1,2,3").text());
		assertEquals("ERR NOT_CAUGHT | the bobber did not get into the water, but caught this at 1,2,3: cow"
			+ " | hint=go to another place on the shore, away from it, and call fish again", FishRules.hooked("cow", "1,2,3").text());
	}

	private static Stack rod(int enchantments, int uses) {
		return new Stack("fishing_rod", 1, enchantments, uses);
	}

	private static void assertRod(int expected, int inHand, Stack... carried) {
		FishRules.Choice choice = FishRules.rod(List.of(carried), inHand);
		assertEquals(expected, choice.stack());
		assertNull(choice.answer());
	}

	private static void assertRefused(String expected, Stack... carried) {
		assertEquals(expected, FishRules.rod(List.of(carried), 0).answer().text());
	}
}
