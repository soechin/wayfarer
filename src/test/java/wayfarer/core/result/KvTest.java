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
	void valuesThatWouldBreakTheLineAreQuoted() {
		assertEquals("OK note=\"two words\" empty=\"\" bar=\"a|b\" eq=\"a=b\"",
			Kv.of("OK").put("note", "two words").put("empty", "").put("bar", "a|b").put("eq", "a=b").toString());
	}

	@Test
	void quotedValuesEscapeSpecialCharacters() {
		assertEquals("OK quote=\"a\\\"b\" backslash=\"a\\\\b\"", Kv.of("OK").put("quote", "a\"b").put("backslash", "a\\b").toString());
		assertEquals("OK q=\"a\\\"b\\\\c\\nd\\re\\tf\\u0001\"", Kv.of("OK").put("q", "a\"b\\c\nd\re\tf\u0001").toString());
	}

	@Test
	void nonAsciiTextIsKeptAsIs() {
		assertEquals("OK name=好餓", Kv.of("OK").put("name", "好餓").toString());
	}
}
