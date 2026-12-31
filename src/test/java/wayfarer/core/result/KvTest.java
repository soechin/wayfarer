package wayfarer.core.result;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KvTest {
	@Test
	void plainValuesAreWrittenAsIs() {
		assertEquals("OK item=oak_log pos=1,64,-2 n=3", Kv.of("OK").put("item", "oak_log").put("pos", "1,64,-2").put("n", 3).toString());
	}

	@Test
	void nullValuesAreSkipped() {
		assertEquals("OK", Kv.of("OK").put("missing", null).toString());
	}

	@Test
	void wholeNumbersDropTheFractionAndOthersKeepOneDigit() {
		assertEquals("OK hp=20 ratio=1.5 f=19.5", Kv.of("OK").put("hp", 20.0).put("ratio", 1.5).put("f", 19.5f).toString());
		assertEquals("OK hp=19.3", Kv.of("OK").put("hp", 19.34f).toString());
		assertEquals("OK x=3000000000.0", Kv.of("OK").put("x", 3e9).toString(), "too large to print as a whole number");
	}

	@Test
	void aShareIsWrittenLikeOtherNumbers() {
		assertEquals("12/40", Kv.share(12, 40));
		assertEquals("19.5/20", Kv.share(19.5, 20));
	}

	@Test
	void textWithSpacesStandsBetweenQuotes() {
		assertEquals("OK text=\"north of the river\" n=3", Kv.of("OK").quote("text", "north of the river").put("n", 3).toString());
		assertEquals("OK text=\"a' n=4 - x\"", Kv.of("OK").quote("text", "a\" n=4\n- x").toString());
		assertEquals("OK", Kv.of("OK").quote("missing", null).toString());
	}
}
