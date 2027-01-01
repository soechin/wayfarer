package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.BlockLines.Block;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.CarriedBlocks;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildReportTest {
	private static final String POS = "1.5,64,2.5";
	private static final String OUT = "to get out, open a fence gate or trapdoor of the building with switch_block, or take a block of it away with break_block; to"
		+ " get out of a pit, call make_path";
	private static final List<Need> DONE = enough(0);
	private static final List<Need> TOO_FEW = List.of(new Need("stone", 9, 2, 0), new Need("glass", 3, 0, 0), new Need("torch", 4, 4, 1));
	private static final List<Block> NOT_YET = List.of(block(1, null), block(2, null));
	private static final List<Block> HELPERS = List.of(new Block(new Pos(7, 64, 0), "dirt", null), new Block(new Pos(7, 65, 0), "dirt", null));

	@Test
	void aFinishedBuildingTakesOneLine() {
		assertEquals("OK built=286 pos=" + POS, new BuildReport(286, List.of(), DONE, List.of(), List.of()).told(null, POS, false).text());
		assertEquals("OK built=6 pos=" + POS + " closed_in=true hint=\"" + OUT + "\"", new BuildReport(6, List.of(), DONE, List.of(), List.of()).told(Stop.TIME_UP, POS, true).text());
	}

	@Test
	void whoeverIsClosedInIsToldTheWayOutAfterTheNextStep() {
		assertEquals("OK built=7 left=2 stopped=time_up pos=" + POS + " closed_in=true hint=\"call build again with the same arguments; " + OUT + "\"\nleft\n- stone n=2 at=1..2,64,0",
			new BuildReport(7, NOT_YET, enough(2), List.of(), List.of()).told(Stop.TIME_UP, POS, true).text());
	}

	/** What a building of 286 blocks takes when so many are left, and the player carries them. */
	private static List<Need> enough(int left) {
		return List.of(new Need("stone", 280, left, 9), new Need("glass", 6, 0, 0));
	}

	@Test
	void whatWasThereAlreadyIsTold() {
		assertEquals("OK built=0 already_there=286 pos=" + POS, new BuildReport(0, List.of(), DONE, List.of(), List.of()).told(null, POS, false).text());
	}

	@Test
	void whatIsLeftIsToldWithWhyTheCallEnded() {
		assertEquals("OK built=7 left=2 stopped=time_up pos=" + POS + " hint=\"call build again with the same arguments\"\nleft\n- stone n=2 at=1..2,64,0",
			new BuildReport(7, NOT_YET, enough(2), List.of(), List.of()).told(Stop.TIME_UP, POS, false).text());
		assertEquals("OK built=7 left=1 pos=" + POS + " hint=\"" + BuildRules.hint(BuildRules.taken("dirt"))
				+ "\"\nleft\n- stone at=1,64,0 why=\"dirt is there, and build does not dig that\"",
			new BuildReport(7, List.of(block(1, BuildRules.taken("dirt"))), enough(1), List.of(), List.of()).told(null, POS, false).text());
	}

	@Test
	void twoSlabsInOnePlaceAreCountedAsTwo() {
		Block slabs = new Block(new Pos(1, 64, 0), "oak_slab[type=double]", null);
		assertEquals("OK built=7 left=2 stopped=time_up pos=" + POS + " hint=\"call build again with the same arguments\"\nleft\n- oak_slab[type=double] at=1,64,0",
			new BuildReport(7, List.of(slabs), enough(2), List.of(), List.of()).told(Stop.TIME_UP, POS, false).text());
	}

	@Test
	void theNextStepIsThatOfTheFirstBlockWithAReason() {
		String usual = ErrorCode.NOT_BUILT.hint();
		assertNext(usual, Stop.STUCK, block(1, null));
		assertNext(usual, Stop.STUCK, block(1, null), block(2, "the server took it back"), block(3, BuildRules.falls("sand")));
		assertNext(BuildRules.hint(BuildRules.falls("sand")), null, block(1, null), block(2, BuildRules.falls("sand")), block(3, BuildRules.taken("dirt")));
		assertNext("get what is missing, then call build again with the same arguments", Stop.NO_BLOCKS, block(1, BuildRules.taken("dirt")));
		assertNext("call build again with the same arguments", Stop.TIME_UP, block(1, BuildRules.taken("dirt")));
		assertNext("decide first what to do about what has happened; to go on, call build again with the same arguments", Stop.EVENT, block(1, BuildRules.taken("dirt")));
	}

	@Test
	void whatWaitsForAnotherBlockIsNoReasonOfItsOwn() {
		assertNext(BuildRules.hint(BuildRules.falls("sand")), null, block(1, BuildRules.waits()), block(2, BuildRules.falls("sand")));
		assertNext(ErrorCode.NOT_BUILT.hint(), null, block(1, BuildRules.waits()));
		List<Block> left = List.of(block(1, null), block(2, BuildRules.waits()));
		String get = "get what is missing, then call build again with the same arguments";
		assertEquals("OK built=7 left=6 pos=" + POS + " hint=\"" + get + "\"\nleft\n- stone at=1,64,0\n- stone at=2,64,0 why=\"what it is to be placed against is still missing\""
			+ "\nmissing\n- stone n=2\n- torch n=3", new BuildReport(7, left, TOO_FEW, List.of(), List.of()).told(null, POS, false).text());
		assertEquals("ERR NOT_BUILT | no block was placed, and 6 are left: what it is to be placed against is still missing; you are at " + POS + " | hint=" + get,
			new BuildReport(0, left, TOO_FEW, List.of(), List.of()).told(null, POS, false).text());
	}

	private static void assertNext(String hint, Stop stop, Block... left) {
		String reply = new BuildReport(5, List.of(left), enough(left.length), List.of(), List.of()).told(stop, POS, false).text();
		assertTrue(reply.lines().findFirst().orElseThrow().endsWith(" hint=\"" + hint + "\""), reply);
	}

	@Test
	void whatIsMissingAndHelperBlocksAreTold() {
		assertEquals("OK built=7 left=6 stopped=no_blocks pos=" + POS + " hint=\"get what is missing, then call build again with the same"
			+ " arguments\"\nleft\n- stone n=2 at=1..2,64,0\nmissing\n- stone n=2\n- torch n=3\nhelper_blocks\n- dirt n=2"
			+ " at=7,64..65,0", new BuildReport(7, NOT_YET, TOO_FEW, HELPERS, List.of()).told(Stop.NO_BLOCKS, POS, false).text());
	}

	@Test
	void helperBlocksThatThereWasNoTimeForTakeAnotherCall() {
		String helpers = "\nhelper_blocks\n- dirt n=2 at=7,64..65,0";
		assertEquals("OK built=7 stopped=time_up pos=" + POS + " hint=\"call build again with the same arguments, which takes the helper blocks away\"" + helpers,
			new BuildReport(7, List.of(), DONE, HELPERS, List.of()).told(Stop.TIME_UP, POS, false).text());
		assertEquals("OK built=7 pos=" + POS + helpers, new BuildReport(7, List.of(), DONE, HELPERS, List.of()).told(null, POS, false).text(), "nobody gets at them");
	}

	@Test
	void whoeverIsStillUpThereWhenTheTimeIsUpIsToldHowToGoOnAndHowToComeDown() {
		String hint = "call build again with the same arguments; to come down before that, call tear_down with the helper_blocks of this reply as blocks";
		assertEquals("OK built=7 left=2 stopped=time_up pos=" + POS + " hint=\"" + hint + "\"\nleft\n- stone n=2 at=1..2,64,0\nhelper_blocks\n- dirt n=2 at=7,64..65,0",
			new BuildReport(7, NOT_YET, enough(2), HELPERS, List.of()).told(Stop.TIME_UP, POS, false).text());
		assertEquals("ERR NOT_BUILT | no block was placed, and 2 are left: " + Stop.TIME_UP.reason() + "; you are at " + POS
			+ "; helper_blocks that are still there: dirt n=2 at=7,64..65,0 | hint=" + hint,
			new BuildReport(0, NOT_YET, enough(2), HELPERS, List.of()).told(Stop.TIME_UP, POS, false).text());
	}

	@Test
	void doorsThatAreStillOpenAreNamed() {
		List<String> open = List.of("0,64,3", "5,64,3");
		assertEquals("OK built=286 pos=" + POS + " left_open=0,64,3;5,64,3", new BuildReport(286, List.of(), DONE, List.of(), open).told(null, POS, false).text());
		String told = "; doors left open: 0,64,3, 5,64,3";
		assertEquals("ERR NOT_BUILT | no block was placed, and 1 is left: none of them was reached; you are at " + POS + told + " | hint=" + ErrorCode.NOT_BUILT.hint(),
			new BuildReport(0, List.of(block(1, null)), enough(1), List.of(), open).told(null, POS, false).text());
		ToolResult paused = ToolResult.error(ErrorCode.PAUSED, "the user paused");
		assertEquals("ERR PAUSED | the user paused; so far built=7 left=2" + told + " | hint=" + ErrorCode.PAUSED.hint(),
			new BuildReport(7, NOT_YET, enough(2), List.of(), open).addTo(paused).text());
	}

	@Test
	void withoutBlocksItIsAnErrorWithWhatIsMissing() {
		assertEquals("ERR NOT_BUILT | no block was placed, and 6 are left: you carry none of the blocks that are still to be placed; missing: stone n=2, torch n=3; you are at "
				+ POS + " | hint=get what is missing, then call build again with the same arguments",
			new BuildReport(0, NOT_YET, TOO_FEW, List.of(), List.of()).told(Stop.NO_BLOCKS, POS, false).text());
	}

	@Test
	void withoutASingleBlockItIsAnErrorWithWhatKeptTheFirst() {
		List<Block> left = List.of(block(1, null), block(2, BuildRules.outOfReach(3, 0, 3, false)), block(3, BuildRules.taken("dirt")));
		assertEquals("ERR NOT_BUILT | no block was placed, and 3 are left: no open way leads to a place from which you see and reach it, also not on a pillar of 3 blocks;"
				+ " you are at " + POS + "; helper_blocks that are still there: dirt n=2 at=7,64..65,0"
				+ " | hint=call goto to a place beside it, or name stairs that lead up to it as well, then call build again with the same arguments",
			new BuildReport(0, left, enough(3), HELPERS, List.of()).told(Stop.TIME_UP, POS, false).text());
	}

	@Test
	void withoutAReasonOfItsOwnTheErrorSaysWhyTheCallEnded() {
		String hint = " | hint=" + ErrorCode.NOT_BUILT.hint();
		assertEquals("ERR NOT_BUILT | no block was placed, and 1 is left: one thing after another went wrong; you are at " + POS + hint,
			new BuildReport(0, List.of(block(1, null)), enough(1), List.of(), List.of()).told(Stop.STUCK, POS, false).text());
		assertEquals("ERR NOT_BUILT | no block was placed, and 1 is left: none of them was reached; you are at " + POS + hint,
			new BuildReport(0, List.of(block(1, null)), enough(1), List.of(), List.of()).told(null, POS, false).text());
	}

	@Test
	void anErrorTellsHowManyAreBuiltAndWhatIsStillThere() {
		ToolResult paused = ToolResult.error(ErrorCode.PAUSED, "the user paused");
		String hint = " | hint=" + ErrorCode.PAUSED.hint();
		assertEquals("ERR PAUSED | the user paused; so far built=7 left=2" + hint, new BuildReport(7, NOT_YET, enough(2), List.of(), List.of()).addTo(paused).text());
		assertEquals("ERR PAUSED | the user paused; so far built=7 left=2; helper_blocks that are still there: dirt n=2 at=7,64..65,0" + hint,
			new BuildReport(7, NOT_YET, enough(2), HELPERS, List.of()).addTo(paused).text());
	}

	@Test
	void countingTellsWhatIsNeededAndMissing() {
		Blueprint design = Blueprint.read("stone at=0..8,64,0 glass at=0..2,65,0 torch at=0..3,66,0").design();
		assertEquals("OK blocks=16 left=6\nneeded\n- stone n=9 left=2 carried=0\n- glass n=3 left=0 carried=0\n- torch n=4 left=4 carried=1\nmissing\n- stone n=2\n- torch n=3",
			BuildReport.counted(design, TOO_FEW, 0, false).text());
	}

	@Test
	void countingTellsWhoCanTakeEveryBlockThatNoneIsMissing() {
		Blueprint design = Blueprint.read("stone at=0..8,64,0").design();
		assertEquals("OK blocks=9 left=9\nneeded\n- stone n=9 left=9 carried=unlimited",
			BuildReport.counted(design, List.of(new Need("stone", 9, 9, CarriedBlocks.UNLIMITED)), 0, false).text());
	}

	@Test
	void countingWhatIsRememberedAlsoTellsTheDesign() {
		Blueprint design = Blueprint.read("stone at=0..8,64,0 open at=1,64,0").design();
		assertEquals("OK blocks=8\nneeded\n- stone n=8 left=0 carried=3\ndesign\n- stone at=0..8,64,0\n- open at=1,64,0",
			BuildReport.counted(design, List.of(new Need("stone", 8, 0, 3)), 0, true).text());
	}

	@Test
	void countingTellsHowManyPlacesAreNotLoaded() {
		Blueprint design = Blueprint.read("stone at=0..8,64,0").design();
		assertEquals("OK blocks=9 left=9 not_loaded=4\nneeded\n- stone n=9 left=9 carried=9", BuildReport.counted(design, List.of(new Need("stone", 9, 9, 9)), 4, false).text());
	}

	private static Block block(int x, String why) {
		return new Block(new Pos(x, 64, 0), "stone", why);
	}
}
