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
	void aSuccessCanShowAPictureAndKeepsItWhenMoreIsSaid() {
		Picture picture = new Picture("image/jpeg", "AAAA");
		assertEquals(picture, ToolResult.ok("OK", picture).picture());
		assertEquals(ToolResult.ok("OK\n- more", picture), ToolResult.ok("OK", picture).followedBy("- more"));
		assertNull(ToolResult.ok("OK").picture());
	}

	@Test
	void errorUsesTheCodesDefaultHint() {
		ToolResult r = ToolResult.error(ErrorCode.INTERNAL, "boom");
		assertFalse(r.ok());
		assertEquals(ErrorCode.INTERNAL, r.code());
		assertEquals("ERR INTERNAL | boom | hint=get there in another way, such as with another tool", r.text());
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
	void anErrorCanTellMore() {
		assertEquals(ToolResult.error(ErrorCode.TIMEOUT, "slow; one is done", "wait"), ToolResult.error(ErrorCode.TIMEOUT, "slow", "wait").adding("; one is done"));
		assertEquals("ERR INVALID_ARGUMENT | bad; one is done", ToolResult.error(ErrorCode.INVALID_ARGUMENT, "bad").adding("; one is done").text());
		assertEquals("OK", ToolResult.ok("OK").adding("; one is done").text());
	}

	@Test
	void theNextStepOfAnErrorCanBeSaidInOtherWords() {
		assertEquals("wait", ToolResult.error(ErrorCode.TIMEOUT, "slow", "wait").hint());
		assertEquals(ErrorCode.TIMEOUT.hint(), ToolResult.error(ErrorCode.TIMEOUT, "slow").hint());
		assertNull(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "bad").hint());
		assertNull(ToolResult.ok("OK hint=wait").hint());
	}

	@Test
	void errorNeedsAReason() {
		assertThrows(IllegalArgumentException.class, () -> ToolResult.error(ErrorCode.INTERNAL, null));
		assertThrows(IllegalArgumentException.class, () -> ToolResult.error(ErrorCode.INTERNAL, "  "));
	}
}
