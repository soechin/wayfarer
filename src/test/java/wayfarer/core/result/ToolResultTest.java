package wayfarer.core.result;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolResultTest {
	@Test
	void okCarriesTheTextAndNoCode() {
		ToolResult r = ToolResult.ok(Kv.of("OK").put("n", 1));
		assertTrue(r.ok());
		assertEquals("OK n=1", r.text());
		assertNull(r.code());
	}

	@Test
	void errorUsesTheCodesDefaultHint() {
		ToolResult r = ToolResult.error(ErrorCode.INTERNAL, "boom");
		assertFalse(r.ok());
		assertEquals(ErrorCode.INTERNAL, r.code());
		assertEquals("ERR INTERNAL | boom | hint=try another approach", r.text());
	}

	@Test
	void errorWithoutDefaultHintHasNoHint() {
		assertEquals("ERR INVALID_ARGUMENT | bad", ToolResult.error(ErrorCode.INVALID_ARGUMENT, "bad").text());
	}

	@Test
	void explicitHintReplacesTheDefaultAndBlankRemovesIt() {
		assertEquals("ERR TIMEOUT | slow | hint=wait", ToolResult.error(ErrorCode.TIMEOUT, "slow", "wait").text());
		assertEquals("ERR TIMEOUT | slow", ToolResult.error(ErrorCode.TIMEOUT, "slow", " ").text());
	}

	@Test
	void errorIsAlwaysOneLine() {
		assertEquals("ERR INTERNAL | none found | hint=look  again",
			ToolResult.error(ErrorCode.INTERNAL, " none\nfound ", "look\r\nagain").text());
	}

	@Test
	void anErrorKeepsItsReasonToBeSaidInOtherWords() {
		assertEquals("none found", ToolResult.error(ErrorCode.INTERNAL, " none\nfound ", "look again").reason());
		assertNull(ToolResult.ok("OK").reason());
	}

	@Test
	void errorNeedsAReason() {
		assertThrows(IllegalArgumentException.class, () -> ToolResult.error(ErrorCode.INTERNAL, null));
		assertThrows(IllegalArgumentException.class, () -> ToolResult.error(ErrorCode.INTERNAL, "  "));
	}
}
