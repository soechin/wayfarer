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
		assertSame(REPLY, new Kept(null, null, null).addTo(REPLY));
		assertSame(PAUSED, new Kept(null, null, null).addTo(PAUSED));
	}

	@Test
	void whatIsNotRememberedIsToldWithTheReason() {
		assertEquals(REPLY.text() + "\nbuilding remembered=false why=\"another one is\"", new Kept("another one is", null, null).addTo(REPLY).text());
		assertEquals("ERR PAUSED | the user paused; the building is not remembered: another one is | hint=wait", new Kept("another one is", null, null).addTo(PAUSED).text());
	}

	@Test
	void whereADamagedFileIsKeptIsTold() {
		assertEquals(REPLY.text() + "\nbuilding damaged=building-damaged-1.json", new Kept(null, "building-damaged-1.json", null).addTo(REPLY).text());
		assertEquals("ERR PAUSED | the user paused; the damaged file with the one before is now building-damaged-1.json | hint=wait",
			new Kept(null, "building-damaged-1.json", null).addTo(PAUSED).text());
	}

	@Test
	void whatIsNoLongerRememberedIsTold() {
		String line = "forgotten_build at=1,2,3 dim=minecraft:overworld left=stone:3";
		assertEquals(REPLY.text() + "\n" + line, new Kept(null, null, line).addTo(REPLY).text());
		assertEquals("ERR PAUSED | the user paused; " + line + " | hint=wait", new Kept(null, null, line).addTo(PAUSED).text());
	}
}
