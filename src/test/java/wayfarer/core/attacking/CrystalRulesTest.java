package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.BlockLines;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CrystalRulesTest {
	private static final String AGAIN = "call attack with entity=end_crystal again";
	private static final List<BlockLines.Block> LEFT = List.of(new BlockLines.Block(new Pos(4, 60, 3), "dirt", null), new BlockLines.Block(new Pos(4, 61, 3), "dirt", null));

	@Test
	void saysThatThereIsNone() {
		assertEquals("ERR CANNOT_REACH | there is no end_crystal around you | hint=they are on top of the obsidian pillars around the middle of the end; when you are there, "
			+ "all of them may be gone", CrystalRules.none().text());
	}

	@Test
	void whoeverIsAlmostDeadDoesNotTryIt() {
		assertNull(CrystalRules.weak(2.1));
		assertEquals("ERR NOT_ALLOWED | the explosion of an end_crystal costs you up to 2 health, and you have 2 | hint=eat, and when you have more than 2, " + AGAIN,
			CrystalRules.weak(1.5).text());
	}

	@Test
	void saysWhatIsMissingForTheWayUp() {
		assertEquals("ERR CANNOT_REACH | there is no room beside the end_crystal at 1,2,3 to hit it from behind a block | hint=go on with something else",
			CrystalRules.noRoom("1,2,3").text());
		assertEquals("ERR NO_ITEM | to get up to the end_crystal at 1,2,3 takes 20 blocks to stand on, and you carry 12 | hint=get 8 more, such as end_stone, dirt, netherrack "
			+ "or cobblestone, then " + AGAIN, CrystalRules.fewBlocks("1,2,3", 20, 12).text());
		assertEquals("ERR NO_ITEM | you have no block left to get up to the end_crystal | hint=get more, such as end_stone, dirt, netherrack or cobblestone, then " + AGAIN,
			CrystalRules.usedUp().text());
		assertEquals("ERR NOT_ALLOWED | to get up to the end_crystal at 1,2,3 and down again would take longer than the 140 seconds of a call with the tools and blocks that "
			+ "you carry | hint=get a pickaxe, which digs end_stone and cobblestone sooner, or dirt or netherrack to stand on, then " + AGAIN, CrystalRules.slow("1,2,3", 140).text());
	}

	@Test
	void aFallThatWouldKillThemIsNotRisked() {
		// 1.2 blocks up and then down again, of which 3 blocks do no harm.
		assertNull(CrystalRules.deep("1,2,3", 11, 10, 20), "what is left of 20 health is 1");
		assertEquals("ERR NOT_ALLOWED | the ender_dragon can throw you off the way up to the end_crystal at 1,2,3, and its blow and the fall of 12 blocks cost you 20 health together, "
			+ "and you have 20 and no water_bucket to break the fall | hint=get a water_bucket, which is then poured out by itself when you fall, and " + AGAIN + ". To climb up all the same, "
			+ "although it may kill you, call it with anyway=true", CrystalRules.deep("1,2,3", 12, 10, 20).text());
	}

	@Test
	void saysWhereTheWayUpBegins() {
		assertEquals("ERR NO_PATH | no walking route was found to 4,5,6, where the way up to the end_crystal at 1,2,3 begins | hint=go to that place with goto, then " + AGAIN, CrystalRules.noWay("1,2,3", "4,5,6").text());
		assertEquals("ERR CANNOT_REACH | the way up to the end_crystal at 1,2,3 begins at 4,5,6, too far away to get there, up and down again in one call | hint=go to that place "
			+ "with goto, then " + AGAIN, CrystalRules.far("1,2,3", "4,5,6").text());
	}

	@Test
	void whatWentWrongOnTheWayUpLeadsBackToAttack() {
		assertEquals("ERR NOT_KILLED | the server did not confirm placing dirt at 4,61,3 | hint=" + AGAIN,
			CrystalRules.trouble(ToolResult.error(ErrorCode.NOT_PLACED, "the server did not confirm placing dirt at 4,61,3")).text());
	}

	@Test
	void saysWhereDragonsBreathIsInTheWay() {
		assertEquals("ERR NO_PATH | dragon's breath is in the way up to the end_crystal at 1,2,3 | hint=dragon's breath is gone after a while: " + AGAIN
			+ ", or go on with something else", CrystalRules.breathing("1,2,3").text());
		assertEquals("ERR NO_PATH | dragon's breath is in the way down over the helper_blocks | hint=dragon's breath is gone after a while: to come down and take them away, "
			+ AGAIN, CrystalRules.breathingBelow().text());
	}

	@Test
	void saysWhyItDidNotExplode() {
		assertEquals("ERR NOT_KILLED | no block hid you from the explosion of the end_crystal at 1,2,3 | hint=" + AGAIN, CrystalRules.uncovered("1,2,3").text());
		assertEquals("ERR NOT_KILLED | the end_crystal at 1,2,3 did not explode; something may have been in front of it | hint=" + AGAIN, CrystalRules.missed("1,2,3").text());
		assertEquals("ERR NOT_KILLED | something else let the end_crystal at 1,2,3 explode | hint=for another one, " + AGAIN, CrystalRules.gone("1,2,3").text());
		assertEquals("ERR NOT_KILLED | something moved you off the way up to the end_crystal | hint=" + AGAIN, CrystalRules.movedOff().text());
	}

	@Test
	void anErrorSaysWhatIsStillThere() {
		assertEquals("", CrystalRules.soFar(null, List.of()));
		assertEquals("; the end_crystal at 1,2,3 has exploded; helper_blocks that are still there: dirt n=2 at=4,60..61,3", CrystalRules.soFar("1,2,3", LEFT));
	}

	@Test
	void tellsOfTheExplosion() {
		assertEquals("OK killed=end_crystal pos=1,2,3 left=7 health=19 you=4,60,3", CrystalRules.killed("1,2,3", 7, 18.6, "4,60,3", false, List.of()).text());
		assertEquals("OK killed=end_crystal pos=1,2,3 left=7 health=19 you=9,60,3\nhelper_blocks\n- dirt n=2 at=4,60..61,3",
			CrystalRules.killed("1,2,3", 7, 18.6, "9,60,3", false, LEFT).text(), "after they were pushed off");
		assertEquals("OK killed=end_crystal pos=1,2,3 left=7 health=19 you=4,62,3 hint=\"to come down from the helper_blocks, " + AGAIN + "\"\nhelper_blocks\n"
			+ "- dirt n=2 at=4,60..61,3", CrystalRules.killed("1,2,3", 7, 18.6, "4,62,3", true, LEFT).text());
	}
}
