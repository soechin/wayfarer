package wayfarer.core.mining;

import org.junit.jupiter.api.Test;
import wayfarer.core.mining.MineReport.Left;
import wayfarer.core.mining.MineReport.Outlook;
import wayfarer.core.mining.MineReport.Scene;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MineReportTest {
	private static final Lode IRON = Lode.of("iron_ore");
	private static final String REST = "call mine again with the x, y and z of one of the blocks under left";
	private static final Scene SCENE = new Scene(new Pos(1, 2, 3), null, null, List.of("raw_iron n=4"), List.of());

	@Test
	void allOfItIsMined() {
		assertEquals("OK mined=iron_ore n=4 pos=1,2,3\ngot\n- raw_iron n=4", new MineReport(IRON, 4, List.of()).told(1, null, SCENE).text());
		assertEquals("OK mined=iron_ore n=4 pos=1,2,3\ngot\n- raw_iron n=4", new MineReport(IRON, 4, List.of()).told(1, Stop.TIME_UP, SCENE).text());
	}

	@Test
	void whatIsLeftIsListedByReason() {
		List<Left> left = List.of(new Left(new Pos(0, 9, 0), "there is lava in or beside it", Outlook.SAME), new Left(new Pos(0, 9, 5), null, Outlook.OPEN),
			new Left(new Pos(0, 10, 0), "there is lava in or beside it", Outlook.SAME));
		assertEquals("""
			OK mined=iron_ore n=4 left=3 pos=1,2,3
			got
			- raw_iron n=4
			left
			- iron_ore n=2 pos=0,9,0 others=0,10,0 why="there is lava in or beside it"
			- iron_ore pos=0,9,5""", new MineReport(IRON, 7, left).told(1, null, SCENE).text());
	}

	@Test
	void whenThereAreTooFewItSaysWhy() {
		assertEquals("OK mined=iron_ore n=4 stopped=no_more pos=1,2,3 hint=\"call mine for another vein or tree\"\ngot\n- raw_iron n=4", new MineReport(IRON, 4, List.of()).told(5, null, SCENE).text());
		assertEquals("OK mined=iron_ore n=4 stopped=no_more pos=1,2,3 hint=\"call mine for another vein or tree\"\ngot\n- raw_iron n=4", new MineReport(IRON, 4, List.of()).told(5, Stop.TIME_UP, SCENE).text());
		List<Left> left = List.of(new Left(new Pos(0, 9, 0), "there is lava in or beside it", Outlook.SAME));
		assertEquals("OK mined=iron_ore n=4 left=1 stopped=no_more pos=1,2,3 hint=\"call mine for another vein or tree\"", new MineReport(IRON, 5, left).told(5, null, SCENE).text().lines().findFirst().orElseThrow());
	}

	@Test
	void whenItHasEndedEarlyItSaysWhatToDoNext() {
		assertEquals("make room with drop or chest, then " + REST, next(Stop.INVENTORY_FULL, Outlook.OPEN));
		assertEquals("craft or choose another tool, then " + REST, next(Stop.NO_TOOL, Outlook.OPEN));
		assertEquals("repair it with anvil, or craft or choose another tool, then " + REST, next(Stop.TOOL_WEARS_OUT, Outlook.OPEN));
		assertEquals("go to another place with goto, then " + REST, next(Stop.STUCK, Outlook.OPEN));
		assertEquals(REST, next(Stop.TIME_UP, Outlook.HIGHER));
		assertEquals("decide first what to do about what has happened; to go on, " + REST, next(Stop.EVENT, Outlook.HIGHER));
		assertEquals("get 3 blocks such as dirt, then " + REST, next(null, Outlook.HIGHER));
	}

	/** The hint after one of two blocks is mined and the other one is left. */
	private static String next(Stop stop, Outlook outlook) {
		String text = new MineReport(IRON, 2, List.of(new Left(new Pos(0, 9, 0), "it is too high", outlook))).told(2, stop, SCENE).text();
		return text.substring(text.indexOf(" hint=\"") + 7, text.indexOf("\"\ngot"));
	}

	@Test
	void whenThereAreEnoughWhatIsLeftNeedsNoReason() {
		List<Left> left = List.of(new Left(new Pos(0, 9, 0), null, Outlook.OPEN));
		assertEquals("OK mined=iron_ore n=4 left=1 pos=1,2,3\ngot\n- raw_iron n=4\nleft\n- iron_ore pos=0,9,0", new MineReport(IRON, 5, left).told(4, null, SCENE).text());
	}

	@Test
	void theTorchesAreCounted() {
		assertEquals("OK mined=iron_ore n=4 pos=1,2,3 torches=2\ngot none=true",
			new MineReport(IRON, 4, List.of()).told(1, null, new Scene(new Pos(1, 2, 3), 2, null, List.of(), List.of())).text());
	}

	@Test
	void onlyTheFirstOfManyPlacesAreListed() {
		List<Left> left = IntStream.range(0, 9).mapToObj(y -> new Left(new Pos(0, y, 0), null, Outlook.OPEN)).toList();
		assertEquals("""
			OK mined=iron_ore n=1 left=9 stopped=time_up pos=1,2,3 hint="call mine again with the x, y and z of one of the blocks under left"
			got none=true
			left
			- iron_ore n=9 pos=0,0,0 others=0,1,0;0,2,0;0,3,0;0,4,0;0,5,0
			drops
			- raw_iron pos=0,1,0""", new MineReport(IRON, 10, left).told(1, Stop.TIME_UP, new Scene(new Pos(1, 2, 3), null, null, List.of(), List.of("raw_iron pos=0,1,0"))).text());
	}

	@Test
	void withoutASingleBlockItIsAnErrorWithWhatKeptIt() {
		List<Left> left = List.of(new Left(new Pos(0, 9, 5), null, Outlook.OPEN), new Left(new Pos(0, 9, 0), "something is in front of it", Outlook.UNSURE));
		assertEquals("ERR NOT_MINED | could not mine any iron_ore: something is in front of it; you are at 1,2,3 | hint=call mine again; when that fails too, pick"
			+ " another block", new MineReport(IRON, 2, left).told(1, null, SCENE).text());
		List<Left> untried = List.of(new Left(new Pos(0, 9, 5), null, Outlook.OPEN));
		assertEquals("ERR NOT_MINED | could not mine any iron_ore: there is no room in the inventory for what it drops; you are at 1,2,3 | hint=make room with drop or"
			+ " chest, then call mine again with the same x, y, z and count", new MineReport(IRON, 1, untried).told(1, Stop.INVENTORY_FULL, SCENE).text());
		assertEquals("could not mine any iron_ore: it was not reached; you are at 1,2,3", new MineReport(IRON, 1, untried).told(1, null, SCENE).reason());
	}

	@Test
	void whenOnlyTheTimeIsOverItTellsHowFarItIsAndToGoOn() {
		List<Left> left = List.of(new Left(new Pos(1, 5, 3), "there is lava in or beside it", Outlook.SAME), new Left(new Pos(5, 9, 7), null, Outlook.OPEN),
			new Left(new Pos(1, 6, 6), "it is out of sight", Outlook.OPEN));
		assertEquals("ERR NOT_MINED | could not mine any iron_ore: the time for one call is over; you are at 1,2,3, and the nearest iron_ore is 5 blocks away at 1,6,6"
			+ " | hint=call mine again with the same x, y, z and count; it goes on from where you are now", new MineReport(IRON, 3, left).told(1, Stop.TIME_UP, SCENE).text());
		List<Left> beside = List.of(new Left(new Pos(1, 1, 3), null, Outlook.OPEN));
		assertEquals("could not mine any iron_ore: the time for one call is over; you are at 1,2,3, and the nearest iron_ore is 1 block away at 1,1,3",
			new MineReport(IRON, 1, beside).told(1, Stop.TIME_UP, SCENE).reason());
		assertEquals("ERR NOT_MINED | could not mine any iron_ore: something has happened that you decide about first; you are at 1,2,3, and the nearest iron_ore is 1 block away at"
			+ " 1,1,3 | hint=decide first what to do about what has happened; to go on, call mine again with the same x, y, z and count; it goes on from where you are now",
			new MineReport(IRON, 1, beside).told(1, Stop.EVENT, SCENE).text());
	}

	@Test
	void whatWouldEndInTheSameWayAgainIsNotTriedAgain() {
		List<Left> left = List.of(new Left(new Pos(0, 9, 0), "there is lava in or beside it", Outlook.SAME));
		String expected = "ERR NOT_MINED | could not mine any iron_ore: there is lava in or beside it; you are at 1,2,3 | hint=pick another block; from here, another"
			+ " call for this one ends in the same way";
		assertEquals(expected, new MineReport(IRON, 1, left).told(1, null, SCENE).text());
		assertEquals(expected, new MineReport(IRON, 1, left).told(1, Stop.TIME_UP, SCENE).text());
	}

	@Test
	void withoutAWayTheNextStepIsAToolThatFindsMoreWays() {
		List<Left> left = List.of(new Left(new Pos(0, 9, 0), "no way was found", Outlook.NO_WAY));
		assertEquals("ERR NOT_MINED | could not mine any oak_log: no way was found; you are at 1,2,3 | hint=call goto to a place beside it, then call mine again with the same x, y, z"
			+ " and count; when that fails too, pick another block", new MineReport(Lode.of("oak_log"), 1, left).told(1, null, SCENE).text());
		assertEquals("ERR NOT_MINED | could not mine any iron_ore: no way was found; you are at 1,2,3 | hint=call goto to a place beside it, and make_path when goto finds no way, then"
			+ " call mine again with the same x, y, z and count; when that fails too, pick another block", new MineReport(IRON, 1, left).told(1, null, SCENE).text());
	}

	@Test
	void whenOnlyBlocksToStandOnAreMissingTheNextStepIsToGetThem() {
		List<Left> left = List.of(new Left(new Pos(0, 9, 0), "it is too high", Outlook.HIGHER));
		assertEquals("ERR NOT_MINED | could not mine any iron_ore: it is too high; you are at 1,2,3 | hint=get 3 blocks such as dirt, then call mine again with the"
			+ " same x, y, z and count", new MineReport(IRON, 1, left).told(1, null, SCENE).text());
	}

	@Test
	void anErrorTellsHowManyAreMined() {
		ToolResult paused = ToolResult.error(ErrorCode.PAUSED, "the user paused you while mining iron_ore at 0,9,0");
		assertEquals("the user paused you while mining iron_ore at 0,9,0; mined 1 of 2 iron_ore so far",
			new MineReport(IRON, 2, List.of(new Left(new Pos(0, 9, 0), null, Outlook.OPEN))).addTo(paused).reason());
	}
}
