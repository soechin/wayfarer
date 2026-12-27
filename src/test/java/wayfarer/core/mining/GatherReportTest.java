package wayfarer.core.mining;

import org.junit.jupiter.api.Test;
import wayfarer.core.mining.MineReport.Scene;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GatherReportTest {
	private static final Scene SCENE = new Scene(new Pos(1, 2, 3), null, List.of("cobblestone n=9"), List.of());
	private static final String NONE = "ERR NOT_MINED | could not mine any stone: none within 16 blocks is as high as your feet or higher, and free of water, lava and what may"
		+ " be built beside it";

	@Test
	void aWholeStackNeedsNoReason() {
		assertEquals("OK mined=stone n=64 pos=1,2,3\ngot\n- cobblestone n=9", new GatherReport("stone", 64).told(null, SCENE, null).text());
	}

	@Test
	void whatLiesThereIsListedAndSoIsThatNothingCameIn() {
		assertEquals("OK mined=stone n=9 stopped=time_up pos=1,2,3\ngot none=true\ndrops\n- cobblestone pos=0,1,0",
			new GatherReport("stone", 9).told(Stop.TIME_UP, new Scene(new Pos(1, 2, 3), null, List.of(), List.of("cobblestone pos=0,1,0")), null).text());
	}

	@Test
	void whenThereAreTooFewItTellsWhereToGoForMore() {
		assertEquals("OK mined=stone n=9 stopped=none_near pos=1,2,3 nearest=21,2,3 dist=20\ngot\n- cobblestone n=9",
			new GatherReport("stone", 9).told(Stop.NONE_NEAR, SCENE, new Pos(21, 2, 3)).text());
		assertEquals("OK mined=stone n=9 stopped=none_near pos=1,2,3\ngot\n- cobblestone n=9", new GatherReport("stone", 9).told(Stop.NONE_NEAR, SCENE, null).text());
	}

	@Test
	void withoutASingleBlockItIsAnErrorWithTheNextStep() {
		GatherReport nothing = new GatherReport("stone", 0);
		assertEquals(NONE + "; the nearest place beside some is 21,2,3, 20 blocks away | hint=call goto with x=21 y=2 z=3, then call mine again",
			nothing.told(Stop.NONE_NEAR, SCENE, new Pos(21, 2, 3)).text());
		assertEquals(NONE + ", and no way leads to any farther away | hint=call find_blocks to see where there is some; what lies lower than your feet takes"
			+ " break_block, or level_ground for an area", nothing.told(Stop.NONE_NEAR, SCENE, null).text());
		assertEquals("could not mine any stone: one thing after another went wrong", nothing.told(Stop.STUCK, SCENE, null).reason());
	}

	@Test
	void anErrorTellsHowManyAreMined() {
		assertEquals("the user paused you while mining stone; mined 9 stone so far",
			new GatherReport("stone", 9).addTo(ToolResult.error(ErrorCode.PAUSED, "the user paused you while mining stone")).reason());
	}
}
