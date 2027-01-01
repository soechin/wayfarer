package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.BlockLines.Block;
import wayfarer.core.building.LevelReport.Scene;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LevelReportTest {
	private static final Scene SCENE = new Scene("1,64,2", 0, null, List.of(), List.of());
	private static final List<Block> HELPERS = List.of(new Block(new Pos(7, 64, 0), "dirt", null));
	private static final String AGAIN = "call level_ground again with the same arguments";

	@Test
	void aLevelAreaTakesOneLineAndWhatCameOfIt() {
		assertEquals("OK dug=120 placed=4 with=dirt,cobblestone above=9 torches=2 pos=1,64,2\ngot\n- dirt n=80\ndrops\n- cobblestone at=1,64,0",
			new LevelReport(120, 4, List.of("dirt", "cobblestone"), List.of(), List.of())
				.told(Stop.TIME_UP, new Scene("1,64,2", 9, 2, List.of("dirt n=80"), List.of("cobblestone at=1,64,0"))).text());
	}

	@Test
	void anAreaThatIsLevelAlreadyIsNoError() {
		assertEquals("OK dug=0 placed=0 already_level=true pos=1,64,2", new LevelReport(0, 0, List.of(), List.of(), List.of()).told(null, SCENE).text());
	}

	@Test
	void whatIsLeftIsToldWithTheReasonAndTheNextStep() {
		Block planks = new Block(new Pos(1, 64, 0), "oak_planks", "it is not natural, so somebody may have built it");
		assertEquals("OK dug=5 placed=0 left=2 pos=1,64,2 hint=\"when nobody needs it, take it away with break_block, then " + AGAIN + "; otherwise leave it there\""
				+ "\nleft\n- stone at=2,64,0\n- oak_planks at=1,64,0 why=\"it is not natural, so somebody may have built it\"\nhelper_blocks\n- dirt at=7,64,0",
			new LevelReport(5, 0, List.of(), List.of(stone(null), planks), HELPERS).told(null, SCENE).text());
	}

	@Test
	void aStopThatConcernsEverythingHasItsOwnNextStep() {
		assertNext("stopped=time_up", AGAIN, Stop.TIME_UP, LevelRules.lastWayOut());
		assertNext("stopped=event", "decide first what to do about what has happened; to go on, " + AGAIN, Stop.EVENT, LevelRules.lastWayOut());
		assertNext("stopped=inventory_full", "put things into a chest or drop some, then " + AGAIN, Stop.INVENTORY_FULL, LevelRules.lastWayOut());
		assertNext("stopped=no_blocks", "get one of these for each hole: cobblestone, cobbled_deepslate, andesite, diorite, granite, tuff, basalt, blackstone, end_stone,"
			+ " dirt, netherrack, then " + AGAIN, Stop.NO_BLOCKS, LevelRules.lastWayOut());
		assertNext("stopped=stuck", LevelRules.hint(LevelRules.lastWayOut()), Stop.STUCK, LevelRules.lastWayOut());
		assertNext("stopped=stuck", ErrorCode.NOT_LEVELED.hint(), Stop.STUCK, null);
		assertNext("left=1", ErrorCode.NOT_LEVELED.hint(), null, "the server put stone at 1,64,0 back");
	}

	private static void assertNext(String stopped, String hint, Stop stop, String why) {
		String reply = new LevelReport(5, 0, List.of(), List.of(stone(why)), List.of()).told(stop, SCENE).text();
		assertTrue(reply.contains(" " + stopped + " pos="), reply);
		assertTrue(reply.lines().findFirst().orElseThrow().endsWith(" hint=\"" + hint + "\""), reply);
	}

	@Test
	void whenNothingWasDoneItIsAnErrorWithWhatKeptTheFirst() {
		assertEquals("ERR NOT_LEVELED | nothing was dug or placed, and 1 block is left: water at=1,64,0 why=\"level_ground takes away no water\"; you are at 1,64,2;"
				+ " helper_blocks that are still there: dirt at=7,64,0 | hint=place a block such as dirt into that water or lava with place_block, then " + AGAIN + ", or leave it there",
			new LevelReport(0, 0, List.of(), List.of(new Block(new Pos(1, 64, 0), "water", "level_ground takes away no water")), HELPERS).told(null, SCENE).text());
		assertEquals("ERR NOT_LEVELED | nothing was dug or placed, and 2 blocks are left: there is no room in the inventory for what is dug; you are at 1,64,2"
				+ " | hint=put things into a chest or drop some, then " + AGAIN,
			new LevelReport(0, 0, List.of(), List.of(stone(null), stone(LevelRules.lastWayOut())), List.of()).told(Stop.INVENTORY_FULL, SCENE).text());
		assertEquals("ERR NOT_LEVELED | nothing was dug or placed, and 1 block is left: none of them was reached; you are at 1,64,2 | hint=" + ErrorCode.NOT_LEVELED.hint(),
			new LevelReport(0, 0, List.of(), List.of(stone(null)), List.of()).told(null, SCENE).text());
		assertEquals("ERR NOT_LEVELED | nothing was dug or placed, and 1 block is left: one thing after another went wrong; you are at 1,64,2 | hint="
			+ ErrorCode.NOT_LEVELED.hint(), new LevelReport(0, 0, List.of(), List.of(stone(null)), List.of()).told(Stop.STUCK, SCENE).text());
	}

	@Test
	void anErrorNamesAllThatStayForTheSameReason() {
		String why = "level_ground takes away no water";
		List<Block> left = List.of(stone(null), new Block(new Pos(1, 64, 0), "water", why), stone(LevelRules.lastWayOut()), new Block(new Pos(1, 65, 0), "water", why));
		String reply = new LevelReport(0, 0, List.of(), left, List.of()).told(null, SCENE).text();
		assertTrue(reply.startsWith("ERR NOT_LEVELED | nothing was dug or placed, and 4 blocks are left, such as water n=2 at=1,64..65,0 why=\"" + why + "\"; you are at"), reply);
	}

	@Test
	void anErrorTellsWhatWasDoneBeforeIt() {
		assertEquals("ERR PAUSED | the user paused; so far dug=5 placed=1 left=1; helper_blocks that are still there: dirt at=7,64,0 | hint=" + ErrorCode.PAUSED.hint(),
			new LevelReport(5, 1, List.of("dirt"), List.of(stone(null)), HELPERS).addTo(ToolResult.error(ErrorCode.PAUSED, "the user paused")).text());
	}

	private static Block stone(String why) {
		return new Block(new Pos(2, 64, 0), "stone", why);
	}
}
