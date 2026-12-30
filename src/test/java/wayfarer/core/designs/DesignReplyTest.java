package wayfarer.core.designs;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.Blueprint;
import wayfarer.core.building.BuildReport;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.Need;
import wayfarer.core.building.Stop;
import wayfarer.core.building.Unfinished;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesignReplyTest {
	private static final String AGAIN = "call build_design again with the same arguments";
	private static final String ONLY = "call build with only what you name as blocks, and after that " + AGAIN;
	private static final WantedBlock STONE = new WantedBlock("stone", Map.of());

	@Test
	void theLastLineSaysWhichPartItWas() {
		assertEquals("OK built=3 left=2\ndesign file=\"a/b.txt\" part=2 parts=3", reply(2).told(ToolResult.ok("OK built=3 left=2"), false).text());
	}

	@Test
	void aPartThatIsFinishedLeadsToTheNextOne() {
		assertEquals("OK built=3\ndesign file=\"a/b.txt\" part=2 parts=3 hint=\"this part is finished; for the next one, call build_design with part=3 and the same design, x, y and z\"",
			reply(2).told(ToolResult.ok("OK built=3"), true).text());
		assertEquals("OK built=3\ndesign file=\"a/b.txt\" part=3 parts=3", reply(3).told(ToolResult.ok("OK built=3"), true).text(), "there is none after the last one");
	}

	@Test
	void whenTheTimeIsUpItIsToBeCalledAgain() {
		String told = reply(1).told(report(null).told(Stop.TIME_UP, "0,64,0", false), false).text();
		assertTrue(told.contains(" stopped=time_up pos=0,64,0 hint=\"" + AGAIN + "\"\n"), told);
		BuildReport onlyHelpers = new BuildReport(3, List.of(), List.of(), List.of(new BlockLines.Block(new Pos(7, 64, 0), "dirt", null)), List.of());
		assertEquals("OK built=3 stopped=time_up pos=0,64,0 hint=\"" + AGAIN + ", which takes the helper blocks away\"\nhelper_blocks\n- dirt at=7,64,0\ndesign file=\"a/b.txt\" part=1 parts=3",
			reply(1).told(onlyHelpers.told(Stop.TIME_UP, "0,64,0", false), false).text());
	}

	@Test
	void whatIsInTheWayIsTakenAwayOrStays() {
		assertHint("take it away first, a single block with break_block, ground with level_ground, what somebody has built with tear_down; then " + AGAIN
			+ ", or leave it there and go on", BuildRules.taken("dirt"));
	}

	@Test
	void whatTheFileDoesNotNameGoesToBuild() {
		assertHint("name a block below it as well, then " + ONLY, BuildRules.falls("sand"));
	}

	@Test
	void noNextStepLeadsToBuildWithTheArgumentsOfTheOther() {
		List<WantedBlock> stones = List.of(STONE);
		for (String why : List.of(BuildRules.taken("dirt"), BuildRules.inTheWay("stone"), BuildRules.falls("sand"), BuildRules.outOfReach(0, 9, 0, false), BuildRules.outOfReach(3, 0, 9, false),
			BuildRules.onlyOtherwise(0, 9, 0), BuildRules.onlyOtherwise(3, 0, 9), BuildRules.behindDoor("1,2,3"), BuildRules.closes(), BuildRules.waits(), BuildRules.notHeld("torch"),
			BuildRules.notLikeThat(new WantedBlock("stone", Map.of("facing", "up")), stones), BuildRules.notLikeThat(new WantedBlock("stone", Map.of("candles", "3")), stones),
			BuildRules.wakes("carved_pumpkin"), BuildRules.gone("torch", true), BuildRules.gone("torch", false), BuildRules.touchesNothing(true), BuildRules.touchesNothing(false))) {
			for (BuildReport report : List.of(report(why), new BuildReport(0, report(why).left(), report(why).needs(), List.of(), List.of()))) {
				for (Stop stop : new Stop[] {null, Stop.TIME_UP, Stop.NO_BLOCKS, Stop.STUCK}) {
					String told = reply(1).told(report.told(stop, "0,64,0", false), false).text();
					assertFalse(told.contains("call build again"), told);
					assertTrue(told.contains(AGAIN), told);
				}
			}
		}
	}

	@Test
	void anErrorKeepsItsCode() {
		ToolResult told = reply(1).told(ToolResult.error(ErrorCode.NOT_BUILT, "no block was placed; then call build again"), false);
		assertEquals(ErrorCode.NOT_BUILT, told.code());
		assertEquals("no block was placed; then " + ONLY, told.reason());
		assertEquals("ERR NOT_BUILT | no block was placed; then " + ONLY + " | hint=" + AGAIN + "; when that fails too, place the next block with place_block", told.text());
	}

	@Test
	void whenAnotherBuildingIsRememberedTheStepsLeadToThisOne() {
		Unfinished here = unfinished("stone at=0,64,0");
		String why = here.notInsteadOf(unfinished("stone at=9,64,9"));
		assertTrue(reply(1).told(ToolResult.ok(why), false).text().contains("to remember this one instead, call build with only forget=true, and then " + AGAIN + "\n"), why);
	}

	@Test
	void whatIsWrongWithTheBlocksIsForTheUser() {
		assertEquals("ERR INVALID_ARGUMENT | part 2 in lines 4 to 9 of \"a/b.txt\": there is no block foo"
			+ " | hint=tell the user, who can change the file: write the id of the block, as inspect_area and get_status tell it",
			reply(2).told(BuildRules.unknown(List.of(new BuildRules.Asked("foo", false, false, null))), false).text());
		assertEquals("ERR INVALID_ARGUMENT | part 2 in lines 4 to 9 of \"a/b.txt\": stone has no x | hint=tell the user, who can change the file",
			reply(2).told(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "stone has no x"), false).text());
	}

	@Test
	void whatIsWrongInADesignOfItsOwnTheAiCorrects() {
		DesignReply own = new DesignReply("hut.txt", new DesignPart(1, 1, 2, null, ""), 1, true);
		assertEquals("ERR INVALID_ARGUMENT | part 1 in lines 1 to 2 of \"hut.txt\": there is no block foo"
			+ " | hint=call write_design with the corrected design and replace=true: write the id of the block, as inspect_area and get_status tell it",
			own.told(BuildRules.unknown(List.of(new BuildRules.Asked("foo", false, false, null))), false).text());
		assertEquals("ERR INVALID_ARGUMENT | part 1 in lines 1 to 2 of \"hut.txt\": stone has no x | hint=call write_design with the corrected design and replace=true",
			own.told(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "stone has no x"), false).text());
	}

	@Test
	void whenThePlaceIsTooFarAwayThePlayerComesCloser() {
		ToolResult far = ToolResult.error(ErrorCode.INVALID_ARGUMENT, "78,64,2 is 79" + PathFinder.TOO_FAR, "call goto to a place on the way there first, then call it again");
		assertEquals(far, reply(1).told(far, false));
	}

	@Test
	void aPlaceOutsideTheWorldIsAMatterOfTheNumbers() {
		String expected = "ERR INVALID_ARGUMENT | the design reaches outside the world | hint=give other x, y and z: they are where the point 0,0,0 of the file comes";
		assertEquals(expected, reply(1).told(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "the design reaches outside the world"), false).text());
		assertEquals(expected, reply(1).tooFar().text());
	}

	private static void assertHint(String expected, String why) {
		String told = reply(1).told(report(why).told(null, "0,64,0", false), false).text();
		assertTrue(told.contains(" hint=\"" + expected + "\"\n"), told);
	}

	private static DesignReply reply(int part) {
		return new DesignReply("a/b.txt", new DesignPart(part, 4, 9, null, ""), 3, false);
	}

	/** One of two blocks is there. */
	private static BuildReport report(String why) {
		return new BuildReport(1, List.of(new BlockLines.Block(new Pos(0, 64, 0), "stone", why)), List.of(new Need("stone", 2, 1, 0)), List.of(), List.of());
	}

	private static Unfinished unfinished(String blocks) {
		return new Unfinished("minecraft:overworld", Blueprint.read(blocks).design(), Map.of("stone", 1), Map.of());
	}
}
