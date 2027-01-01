package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.BlockLines.Block;
import wayfarer.core.building.TearReport.Scene;
import wayfarer.core.building.TearRules.Kind;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TearReportTest {
	private static final Scene SCENE = new Scene("1,64,2", List.of(), List.of());
	private static final List<Block> HELPERS = List.of(new Block(new Pos(7, 64, 0), "dirt", null));
	private static final String AGAIN = "call tear_down again with the same arguments";
	private static final String NATURAL = TearRules.stays(new Kind("dirt", null, true, false, null), null, null, false);
	private static final String CAN_HOLD = TearRules.stays(new Kind("chest", null, false, true, null), null, null, false);

	@Test
	void whenAllIsGoneItTakesOneLineAndWhatCameOfIt() {
		assertEquals("OK broke=120 pos=1,64,2\ngot\n- cobblestone n=118\ndrops\n- cobblestone at=1,60,0",
			new TearReport(120, List.of(), List.of()).told(Stop.TIME_UP, new Scene("1,64,2", List.of("cobblestone n=118"), List.of("cobblestone at=1,60,0"))).text());
	}

	@Test
	void whereNothingOfItStandsIsNoError() {
		assertEquals("OK broke=0 none_there=true pos=1,64,2", new TearReport(0, List.of(), List.of()).told(null, SCENE).text());
	}

	@Test
	void whatStaysOnPurposeIsToldAfterTheRest() {
		Block dirt = new Block(new Pos(0, 63, 0), "dirt", NATURAL);
		Block chest = new Block(new Pos(1, 64, 0), "chest", CAN_HOLD);
		String lines = "\n- chest at=1,64,0 why=\"" + CAN_HOLD + "\"\n- dirt at=0,63,0 why=\"" + NATURAL + "\"";
		assertEquals("OK broke=5 left=2 pos=1,64,2 hint=\"" + TearRules.hint(CAN_HOLD) + "\"\nleft" + lines,
			new TearReport(5, List.of(dirt, chest), List.of()).told(null, SCENE).text());
		assertEquals("OK broke=5 left=3 pos=1,64,2 hint=\"" + TearRules.hint(TearRules.lastWay()) + "\"\nleft\n- stone at=2,64,0 why=\"" + TearRules.lastWay() + "\"" + lines
			+ "\nhelper_blocks\n- dirt at=7,64,0", new TearReport(5, List.of(dirt, chest, stone(TearRules.lastWay())), HELPERS).told(null, SCENE).text());
	}

	@Test
	void aStopThatConcernsEverythingHasItsOwnNextStep() {
		assertNext("stopped=time_up", AGAIN, Stop.TIME_UP, TearRules.lastWay());
		assertNext("stopped=event", "decide first what to do about what has happened; to go on, " + AGAIN, Stop.EVENT, TearRules.lastWay());
		assertNext("stopped=inventory_full", "put things into a chest or drop some, then " + AGAIN, Stop.INVENTORY_FULL, TearRules.lastWay());
		assertNext("stopped=stuck", TearRules.hint(TearRules.lastWay()), Stop.STUCK, TearRules.lastWay());
		assertNext("stopped=stuck", ErrorCode.NOT_TORN_DOWN.hint(), Stop.STUCK, null);
	}

	private static void assertNext(String stopped, String hint, Stop stop, String why) {
		String reply = new TearReport(5, List.of(stone(why)), List.of()).told(stop, SCENE).text();
		assertTrue(reply.contains(" left=1 " + stopped + " pos="), reply);
		assertTrue(reply.lines().findFirst().orElseThrow().endsWith(" hint=\"" + hint + "\""), reply);
	}

	@Test
	void whenNothingWasBrokenItIsAnErrorWithWhatKeptTheFirst() {
		assertEquals("ERR NOT_TORN_DOWN | nothing was taken down, and 1 block is left: stone at=2,64,0 why=\"it can have something in it\"; you are at 1,64,2;"
			+ " helper_blocks that are still there: dirt at=7,64,0 | hint=take out what is in it, then break it with break_block; or leave it there", new TearReport(0, List.of(stone(CAN_HOLD)), HELPERS).told(null, SCENE).text());
		assertEquals("ERR NOT_TORN_DOWN | nothing was taken down, and 2 blocks are left: there is no room in the inventory for what is dug; you are at 1,64,2"
			+ " | hint=put things into a chest or drop some, then " + AGAIN, new TearReport(0, List.of(stone(null), stone(null)), List.of()).told(Stop.INVENTORY_FULL, SCENE).text());
	}

	@Test
	void anErrorTellsWhatWasDoneBeforeIt() {
		ToolResult paused = ToolResult.error(ErrorCode.PAUSED, "the player has paused you");
		assertEquals("the player has paused you; so far broke=5 left=1; helper_blocks that are still there: dirt at=7,64,0",
			new TearReport(5, List.of(stone(null)), HELPERS).addTo(paused).reason());
	}

	private static Block stone(String why) {
		return new Block(new Pos(2, 64, 0), "stone", why);
	}
}
