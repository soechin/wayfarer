package wayfarer.core.result;

import com.ibm.icu.lang.UCharacter;
import com.ibm.icu.lang.UProperty;
import com.ibm.icu.text.SpoofChecker;
import org.junit.jupiter.api.Test;

import java.text.Normalizer;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ForeignTextTest {
	/** Two short strokes, but a letter, which has to stay one. */
	private static final int YIDDISH_LETTER = 0x5F2;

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
	void neitherAreLettersAndAccentsThatShowNothing() {
		// The blank letter of Korean, what makes a heart a colored one, two of the accents in which a text can be hidden, and a blank hieroglyph.
		assertEquals("_", ForeignText.word("\u3164"));
		assertEquals("x_-_diamond", ForeignText.word("x\u3164\u3164-\u3164diamond"));
		assertEquals("_Blade", ForeignText.word("\u2764\uFE0F Blade"));
		assertEquals("a_b", ForeignText.word("a\uDB40\uDD00\uDB40\uDD58b"));
		assertEquals("a_b", ForeignText.word("a\uD80D\uDC41b"));
	}

	@Test
	void nothingThatUnicodeSaysToIgnoreIsPassedOn() {
		for (int c = Character.MIN_CODE_POINT; c <= Character.MAX_CODE_POINT; c++) {
			if (UCharacter.hasBinaryProperty(c, UProperty.DEFAULT_IGNORABLE_CODE_POINT)) {
				assertEquals("_", ForeignText.word(Character.toString(c)), Character.getName(c));
			}
		}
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

	@Test
	void aTextThatIsQuotedKeepsItsSigns() {
		assertEquals("Bed: 12,64,-5 (n=1) | 床 ♥", ForeignText.quotable(" Bed: 12,64,-5 (n=1) | 床 ♥\n"));
	}

	@Test
	void aTextThatIsQuotedIsOneLineAndCannotEndTheQuotes() {
		// The line breaks of Unix, Windows and Unicode, a tab, and spaces that do not break.
		assertEquals("a b c d e f g", ForeignText.quotable("a\nb\r\nc\u2028d\u0085e\t f\u00A0\u3000g"));
		assertEquals("the 'old' mine", ForeignText.quotable("the \"old\" mine"));
	}

	@Test
	void norCanWhatLooksLikeQuotes() {
		assertEquals("x' waxed=true", ForeignText.quotable("x\u201D waxed=true"));
		assertEquals("'a' 'b' 'c'", ForeignText.quotable("\u201Ea\u201C \u301Db\u301E \uFF02c\uFF02"));
		SpoofChecker checker = new SpoofChecker.Builder().build();
		String quotes = checker.getSkeleton("\"");
		for (int c = Character.MIN_CODE_POINT; c <= Character.MAX_CODE_POINT; c++) {
			if (Character.isDefined(c) && c != YIDDISH_LETTER && checker.getSkeleton(Character.toString(c)).equals(quotes)) {
				assertEquals("'", ForeignText.quotable(Character.toString(c)), Character.getName(c));
			}
		}
	}

	@Test
	void norCanABackslashAtTheEndMakeThemAPartOfTheText() {
		assertEquals("Shop /", ForeignText.quotable("Shop \\"));
		assertEquals("Shop /", ForeignText.quotable("Shop \\\\\u200B \n"));
		// No quotes come after any other one.
		assertEquals("C:\\mine\\' ¯\\_(ツ)_/¯", ForeignText.quotable("C:\\mine\\\" ¯\\_(ツ)_/¯"));
		for (int c = Character.MIN_CODE_POINT; c <= Character.MAX_CODE_POINT; c++) {
			if (Normalizer.normalize(Character.toString(c), Normalizer.Form.NFKC).equals("\\")) {
				assertEquals("/", ForeignText.quotable(Character.toString(c)), Character.getName(c));
			}
		}
	}

	@Test
	void aTextThatIsQuotedHidesNothing() {
		assertEquals("ab cd", ForeignText.quotable("a\u200Bb \u202E \uD83Dcd\uE000"));
		for (int c = Character.MIN_CODE_POINT; c <= Character.MAX_CODE_POINT; c++) {
			if (UCharacter.hasBinaryProperty(c, UProperty.DEFAULT_IGNORABLE_CODE_POINT)) {
				assertEquals("", ForeignText.quotable(Character.toString(c)), Character.getName(c));
			}
		}
	}
}
