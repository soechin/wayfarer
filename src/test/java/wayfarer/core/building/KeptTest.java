package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class KeptTest {
	private static final ToolResult REPLY = ToolResult.ok("OK built=7 left=2 pos=1,2,3");
	private static final ToolResult PAUSED = ToolResult.error(ErrorCode.PAUSED, "the user paused", "wait");

	@Test
	void whatIsRememberedNeedsNoWord() {
		assertSame(REPLY, new Kept(null, null).addTo(REPLY));
		assertSame(PAUSED, new Kept(null, null).addTo(PAUSED));
	}

	@Test
	void whatIsNotRememberedIsToldWithTheReason() {
		assertEquals(REPLY.text() + "\nbuilding remembered=false why=\"another one is\"", new Kept("another one is", null).addTo(REPLY).text());
		assertEquals("ERR PAUSED | the user paused; the building is not remembered: another one is | hint=wait", new Kept("another one is", null).addTo(PAUSED).text());
	}

	@Test
	void whereADamagedFileIsKeptIsTold() {
		assertEquals(REPLY.text() + "\nbuilding damaged=building-damaged-1.json", new Kept(null, "building-damaged-1.json").addTo(REPLY).text());
		assertEquals("ERR PAUSED | the user paused; the damaged file with the one before is now building-damaged-1.json | hint=wait",
			new Kept(null, "building-damaged-1.json").addTo(PAUSED).text());
	}
}
