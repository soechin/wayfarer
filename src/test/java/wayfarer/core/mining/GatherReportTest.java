package wayfarer.core.mining;

import org.junit.jupiter.api.Test;
import wayfarer.core.mining.MineReport.Scene;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GatherReportTest {
	private static final Scene SCENE = new Scene(new Pos(1, 2, 3), null, null, List.of("cobblestone n=9"), List.of());
	private static final String NONE = "ERR NOT_MINED | could not mine any stone: no place to dig it was found within 16 blocks, where what is beside water, lava or"
		+ " something that may be built has to stay";

	@Test
	void enoughNeedNoReason() {
		assertEquals("OK mined=stone n=9 pos=1,2,3\ngot\n- cobblestone n=9", new GatherReport("stone", 9, 9).told(null, SCENE, null).text());
		assertEquals("OK mined=stone n=9 pos=1,2,3\ngot\n- cobblestone n=9", new GatherReport("stone", 5, 9).told(Stop.TIME_UP, SCENE, null).text());
	}

	@Test
	void whatLiesThereIsListedAndSoIsThatNothingCameIn() {
		assertEquals("OK mined=stone n=9 stopped=time_up pos=1,2,3 torches=2 hint=\"call mine again with the same block\"\ngot none=true\ndrops\n- cobblestone pos=0,1,0",
			new GatherReport("stone", 20, 9).told(Stop.TIME_UP, new Scene(new Pos(1, 2, 3), 2, null, List.of(), List.of("cobblestone pos=0,1,0")), null).text());
	}

	@Test
	void whatTheMissingToolCostsIsTold() {
		Scene scene = new Scene(new Pos(1, 2, 3), 2, "without a wooden_shovel", List.of("dirt n=4"), List.of());
		assertEquals("OK mined=dirt n=4 pos=1,2,3 torches=2 slow=\"without a wooden_shovel\"\ngot\n- dirt n=4", new GatherReport("dirt", 4, 4).told(null, scene, null).text());
		assertEquals("OK mined=dirt n=4 stopped=time_up pos=1,2,3 torches=2 slow=\"without a wooden_shovel\" hint=\"call mine again with the same block\"\ngot\n- dirt n=4",
			new GatherReport("dirt", 9, 4).told(Stop.TIME_UP, scene, null).text());
	}

	@Test
	void whenThereAreTooFewItTellsWhereToGoForMore() {
		GatherReport few = new GatherReport("stone", 20, 9);
		assertEquals("OK mined=stone n=9 stopped=none_near pos=1,2,3 nearest=21,2,3 dist=20 hint=\"call goto to nearest=, then call mine again with the same block\"\ngot\n- cobblestone n=9",
			few.told(Stop.NONE_NEAR, SCENE, new Pos(21, 2, 3)).text());
		assertEquals("OK mined=stone n=9 stopped=none_near pos=1,2,3 hint=\"call find_blocks with blocks=stone to see where there is some, then goto to a place beside it,"
			+ " and make_path when goto finds no way; then call mine again\"\ngot\n- cobblestone n=9", few.told(Stop.NONE_NEAR, SCENE, null).text());
	}

	@Test
	void whenItHasEndedEarlyTheNextStepComesBeforeTheSameCall() {
		GatherReport few = new GatherReport("stone", 20, 9);
		assertHint("make room with drop or chest, then call mine again with the same block", few.told(Stop.INVENTORY_FULL, SCENE, null));
		assertHint("craft or choose another tool, then call mine again with the same block", few.told(Stop.NO_TOOL, SCENE, null));
		assertHint("repair it with anvil, or craft or choose another tool, then call mine again with the same block", few.told(Stop.TOOL_WEARS_OUT, SCENE, null));
		assertHint("go to another place with goto, then call mine again with the same block", few.told(Stop.STUCK, SCENE, null));
	}

	private static void assertHint(String expected, ToolResult reply) {
		String first = reply.text().lines().findFirst().orElseThrow();
		assertEquals(" hint=\"" + expected + "\"", first.substring(first.indexOf(" hint=")));
	}

	@Test
	void withoutASingleBlockItIsAnErrorWithTheNextStep() {
		GatherReport nothing = new GatherReport("stone", 20, 0);
		assertEquals(NONE + "; the nearest place to dig some is 21,2,3, 20 blocks away | hint=call goto with x=21 y=2 z=3, then call mine again",
			nothing.told(Stop.NONE_NEAR, SCENE, new Pos(21, 2, 3)).text());
		assertEquals(NONE + ", and none farther away | hint=call find_blocks with blocks=stone to see where there is some, then goto to a place beside it, and"
			+ " make_path when goto finds no way; then call mine again", nothing.told(Stop.NONE_NEAR, SCENE, null).text());
		assertEquals("ERR NOT_MINED | could not mine any stone: one thing after another went wrong | hint=go to another place with goto, then call mine again with the same block",
			nothing.told(Stop.STUCK, SCENE, null).text());
	}

	@Test
	void anErrorTellsHowManyAreMined() {
		assertEquals("the user paused you while mining stone; mined 9 stone so far",
			new GatherReport("stone", 20, 9).addTo(ToolResult.error(ErrorCode.PAUSED, "the user paused you while mining stone")).reason());
	}
}
