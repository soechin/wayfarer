package wayfarer.core.using;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EyeRulesTest {
	@Test
	void anEyeMayBeThrownInTheOverworld() {
		assertNull(EyeRules.refusal("minecraft:overworld"));
	}

	@Test
	void aDimensionOfADataPackCanHaveStrongholds() {
		assertNull(EyeRules.refusal("example:deep"));
	}

	@Test
	void noEyeIsThrownInTheNetherOrTheEnd() {
		assertEquals("ERR NOT_ALLOWED | an ender_eye does not fly in the_nether, because strongholds are only in the overworld"
			+ " | hint=throw it in the overworld", EyeRules.refusal("minecraft:the_nether").text());
		assertEquals("ERR NOT_ALLOWED | an ender_eye does not fly in the_end, because strongholds are only in the overworld"
			+ " | hint=throw it in the overworld", EyeRules.refusal("minecraft:the_end").text());
	}

	@Test
	void saysThatNoneWasUsedUpWhenNoneFlew() {
		assertEquals("ERR NOT_USED | the ender_eye did not fly and was not used up: the server knows no stronghold here, or does not allow it"
			+ " | hint=tell the user, then go on with something else; a world made without structures has no strongholds", EyeRules.noneFlew().text());
	}

	@Test
	void saysWhenTheEyeWasNotInSightForLongEnough() {
		assertEquals("ERR NOT_USED | the ender_eye was thrown, but not in sight for long enough to tell the way"
			+ " | hint=go to another place with goto, then call use again", EyeRules.unclear().text());
	}
}
