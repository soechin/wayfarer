package wayfarer.core.using;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UseRulesTest {
	@Test
	void whatThePlayerCarriesCanBeUsed() {
		assertNull(UseRules.refusal("water_bucket", List.of("dirt", "water_bucket"), null));
	}

	@Test
	void whatIsNotCarriedCannotBeUsed() {
		assertEquals("ERR NO_ITEM | you carry no water_bucket; you carry to use: bucket, lava_bucket | hint=use something you carry, or get it first",
			UseRules.refusal("water_bucket", List.of("bucket", "dirt", "lava_bucket", "lava_bucket"), null).text());
	}

	@Test
	void saysWhenThereIsNothingToUse() {
		assertEquals("ERR NO_ITEM | you carry no bucket, nor anything else to use | hint=use something you carry, or get it first",
			UseRules.refusal("bucket", List.of("dirt"), null).text());
	}

	@Test
	void anItemItDoesNotWorkWithIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | use does not work with stick; of what you carry it works with: bucket | hint=name another item",
			UseRules.refusal("stick", List.of("stick", "bucket"), null).text());
	}

	@Test
	void namesTheToolForSuchAnItem() {
		assertEquals("ERR INVALID_ARGUMENT | use does not work with dirt, nor with anything else you carry | hint=call place_block for it",
			UseRules.refusal("dirt", List.of("dirt"), "place_block").text());
	}
}
