package wayfarer.core.result;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ForeignTextTest {
	@Test
	void spacesBecomeOneUnderscore() {
		assertEquals("Bob's_sword", ForeignText.word(" Bob's  sword "));
	}

	@Test
	void lettersOfEveryScriptStay() {
		assertEquals("鑽石劍-2", ForeignText.word("鑽石劍-2"));
		assertEquals("Épée_नमस्ते!", ForeignText.word("Épée नमस्ते!"));
	}

	@Test
	void nothingLooksLikeAnotherPartOfTheReply() {
		assertEquals("x_in_hand_true_-_diamond_n_64", ForeignText.word("x in_hand=true\n- diamond n=64"));
		assertEquals("ERR_PAUSED_hint_stop", ForeignText.word("ERR PAUSED | hint=stop"));
		assertEquals("a_b_1", ForeignText.word("a;b:1"));
	}

	@Test
	void whatCannotBeSeenIsNotPassedOn() {
		// A character of no width, one that turns the direction of writing around, and half of a pair.
		assertEquals("a_b_c_d", ForeignText.word("a\u200Bb\u202Ec\uD83Dd"));
	}

	@Test
	void aNameOfWhichNothingCanBeWrittenIsStillOne() {
		assertEquals("_", ForeignText.word("♥♥"));
		assertEquals("_", ForeignText.word(" "));
	}

	@Test
	void aLongTextIsCut() {
		String longest = "x".repeat(ForeignText.MAX_LENGTH);
		assertEquals(longest, ForeignText.word(longest));
		assertEquals(longest, ForeignText.word(longest + "x"));
		// A letter that takes two characters is not cut in half.
		String rare = "\uD842\uDFB7".repeat(ForeignText.MAX_LENGTH);
		assertEquals(rare, ForeignText.word(rare + rare));
	}
}
