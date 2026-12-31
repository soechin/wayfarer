package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UseRulesTest {
	@Test
	void whatThePlayerCarriesCanBeUsed() {
		assertNull(UseRules.refusal("water_bucket", List.of("dirt", "water_bucket"), List.of(), null));
	}

	@Test
	void whatAnimalsTakeCanBeUsed() {
		assertNull(UseRules.refusal("wheat", List.of("wheat"), List.of("wheat"), null));
	}

	@Test
	void listsWhatAnimalsTakeToo() {
		assertEquals("ERR NO_ITEM | you carry no bucket; you carry to use: wheat | hint=use one of those, or get it first",
			UseRules.refusal("bucket", List.of("dirt", "wheat"), List.of("wheat", "bucket"), null).text());
	}

	@Test
	void knowsWhatIsForPlaces() {
		assertTrue(UseRules.isOnPlaces("bone_meal"));
		assertTrue(UseRules.isOnPlaces("shears"));
		assertFalse(UseRules.isOnPlaces("wheat"));
	}

	@Test
	void knowsWhatIsThrown() {
		assertTrue(UseRules.isThrown("ender_eye"));
		assertFalse(UseRules.isThrown("bone_meal"));
	}

	@Test
	void usesAnItemOnAPlaceSeveralTimes() {
		assertNull(UseRules.count(1, true));
		assertNull(UseRules.count(UseRules.MAX_COUNT, true));
	}

	@Test
	void needNotBeToldHowOften() {
		assertNull(UseRules.count(null, false));
	}

	@Test
	void refusesToUseItNeverOrTooOften() {
		assertEquals("ERR INVALID_ARGUMENT | count must be from 1 to 64", UseRules.count(0, true).text());
		assertEquals("ERR INVALID_ARGUMENT | count must be from 1 to 64", UseRules.count(UseRules.MAX_COUNT + 1, true).text());
	}

	@Test
	void usesItOnlyOnceOnAnAnimal() {
		assertEquals("ERR INVALID_ARGUMENT | count is only for a position | hint=leave count out; to feed two animals, call use twice",
			UseRules.count(2, false).text());
	}

	@Test
	void tellsHowOftenItWasUsedBeforeItEndedEarly() {
		assertEquals("using it", UseRules.soFar("using it", 0, false));
		assertEquals("using it, after 1 use", UseRules.soFar("using it", 1, false));
		assertEquals("using it, after 2 uses", UseRules.soFar("using it", 2, false));
	}

	@Test
	void tellsOfAUseThatTheServerMayStillCarryOut() {
		assertEquals("using it, after one use that the server had not confirmed yet", UseRules.soFar("using it", 0, true));
		assertEquals("using it, after 1 use and one more that the server had not confirmed yet", UseRules.soFar("using it", 1, true));
		assertEquals("using it, after 2 uses and one more that the server had not confirmed yet", UseRules.soFar("using it", 2, true));
	}

	@Test
	void anErrorThatComesAfterSomeUsesSaysSo() {
		assertNull(UseRules.confirmed(0));
		assertEquals("the server had confirmed 1 use", UseRules.confirmed(1));
		ToolResult error = ToolResult.error(ErrorCode.NOT_USED, "it is gone", "look for it");
		assertEquals("ERR NOT_USED | it is gone | hint=look for it", UseRules.after(error, 0).text());
		assertEquals("ERR NOT_USED | it is gone; before that, the server had confirmed 1 use | hint=look for it", UseRules.after(error, 1).text());
		assertEquals("ERR NOT_USED | it is gone; before that, the server had confirmed 2 uses | hint=look for it", UseRules.after(error, 2).text());
	}

	@Test
	void whatIsNotCarriedCannotBeUsed() {
		assertEquals("ERR NO_ITEM | you carry no water_bucket; you carry to use: bucket, lava_bucket | hint=use one of those, or get it first",
			UseRules.refusal("water_bucket", List.of("bucket", "dirt", "lava_bucket", "lava_bucket"), List.of(), null).text());
	}

	@Test
	void saysWhenThereIsNothingToUse() {
		assertEquals("ERR NO_ITEM | you carry no bucket, nor anything else to use | hint=get it first",
			UseRules.refusal("bucket", List.of("dirt"), List.of(), null).text());
		assertEquals("ERR INVALID_ARGUMENT | use does not work with stick, nor with anything else you carry | hint=get an item that use works with first",
			UseRules.refusal("stick", List.of("stick"), List.of(), null).text());
	}

	@Test
	void anItemItDoesNotWorkWithIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | use does not work with stick; of what you carry it works with: bucket | hint=name one of those",
			UseRules.refusal("stick", List.of("stick", "bucket"), List.of(), null).text());
	}

	@Test
	void namesTheToolForSuchAnItem() {
		assertEquals("ERR INVALID_ARGUMENT | use does not work with dirt, nor with anything else you carry | hint=call place_block for it",
			UseRules.refusal("dirt", List.of("dirt"), List.of(), "place_block").text());
	}

	@Test
	void whenTheBlockStaysAsItWasTheNextStepDependsOnTheBlock() {
		assertEquals("by chance it did not get any fuller: use another plant on it", UseRules.unchanged("composter"));
		assertEquals("that is always so with a grass_block: look for what has grown around it", UseRules.unchanged("grass_block"));
		assertNull(UseRules.unchanged("oak_sapling"));
	}
}
