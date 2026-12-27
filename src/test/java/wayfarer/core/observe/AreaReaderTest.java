package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.AreaReader.Entry;
import wayfarer.core.placing.WantedBlock;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AreaReaderTest {
	private static final String POSITIONS = "write x,y,z without spaces, each a whole number or a range from..to, and ; between positions, such as at=10..18,64,-5;12,70,0";
	private static final String BLOCKS = "write its id in small letters, such as cobblestone at=10..18,64..69,-5..3, and how it stands in brackets, such as"
		+ " oak_stairs[facing=east]";

	@Test
	void anEntryIsABlockAndItsPlaces() {
		assertEquals(List.of(new Entry(new WantedBlock("cobblestone", Map.of()), List.of(new Box(10, 64, -5, 18, 69, 3), new Box(12, 70, 0, 12, 70, 0)))),
			entries("cobblestone at=10..18,64..69,-5..3;12,70,0"));
	}

	@Test
	void whatInspectAreaAnswersCanBeReadAsItIs() {
		String told = AreaList.describe(new Box(-1, 64, -3, 1, 65, 0), (x, y, _) -> y == 65 ? "oak_stairs[facing=east,half=top]" : x == 0 ? "dirt" : "stone");
		assertRead("""
			stone at=-1,64,-3..0;1,64,-3..0
			dirt at=0,64,-3..0
			oak_stairs[facing=east,half=top] at=-1..1,65,-3..0""", told.substring(told.indexOf('\n') + 1));
	}

	@Test
	void anyWhiteSpaceIsBetweenTheWords() {
		String two = "stone at=1,2,3\ndirt at=4,5,6";
		assertRead(two, "stone at=1,2,3 dirt at=4,5,6");
		assertRead(two, "\n\t- stone\r\n\tat=1,2,3 - dirt   at=4,5,6 \n-");
	}

	@Test
	void whatDoesNoHarmIsPassedOver() {
		assertRead("stone at=1,2,3;4,5,6", "-minecraft:stone n=2 at=1,2,3;;4,5,6;");
		assertRead("stone at=1,2,3\ndirt at=4,5,6", "stone at=1,2,3 ;\ndirt at=4,5,6;\n;;");
		assertRead("other:stone at=1,2,3", "other:stone at=1,2,3");
	}

	@Test
	void bracketsHoldHowABlockStands() {
		assertRead("oak_stairs[facing=east,half=top] at=1,2,3", "minecraft:oak_stairs[facing=east,\n half = TOP] at=1,2,3");
	}

	@Test
	void aRangeGoesInEitherDirection() {
		assertRead("stone at=-5..3,64,2..9", "stone at=3..-5,64..64,9..2");
	}

	@Test
	void openIsNoBlock() {
		List<Entry> entries = entries("stone at=1,2,3 open at=1,2,3");
		assertFalse(entries.getFirst().isOpen());
		assertTrue(entries.getLast().isOpen());
		assertEquals("open at=1,2,3", entries.getLast().text());
	}

	@Test
	void thePlacesOfAnEntryComeOneByOne() {
		assertEquals(List.of(new Pos(1, 64, 3), new Pos(2, 64, 3), new Pos(1, 65, 3), new Pos(2, 65, 3), new Pos(9, 60, 9)),
			entries("stone at=1..2,64..65,3;9,60,9").getFirst().places().toList());
	}

	@Test
	void aTextWithoutABlockIsRefused() {
		for (String text : List.of("", " \n", "- n=5", ";", ";; ;")) {
			assertRefused("no block is named", "write one line for each kind of block, such as cobblestone at=10..18,64..69,-5..3", text);
		}
	}

	@Test
	void placesWithoutABlockAreRefused() {
		String hint = "write the block and then all of its places in one word, such as cobblestone at=10..18,64..69,-5..3";
		assertRefused("at=1,2,3 has no block in front of it", hint, "at=1,2,3;4,5,6");
		assertRefused("at=4,5,6 has no block in front of it", hint, "stone at=1,2,3 at=4,5,6");
	}

	@Test
	void aBlockWithoutPlacesIsRefused() {
		for (String text : List.of("stone", "stone dirt at=1,2,3", "stone n=3 pos=1,2,3", "stone at 1,2,3")) {
			assertRefused("stone has no at= behind it", "write where it goes, such as stone at=10..18,64,-5", text);
		}
	}

	@Test
	void positionsWithSpacesInBetweenAreRefused() {
		String hint = "write all positions of a block behind its at= without spaces, such as at=10..18,64,-5;12,70,0";
		for (String between : List.of("; ", " ;", " ; ")) assertRefused("4,5,6 stands alone", hint, "stone at=1,2,3" + between + "4,5,6;7,8,9");
		assertRefused("-4 stands alone", hint, "stone at=1,2,3 -4");
	}

	@Test
	void whatIsNoPositionIsRefused() {
		for (String position : List.of("1,2", "1,2,3,4", "1,,3", "1,2,", "1.5,2,3", "1...5,2,3", "1..,2,3", "1-5,2,3", "~,~,~", "+1,2,3", "100000000,2,3", "x")) {
			assertRefused(position + " is no position", POSITIONS, "stone at=7,8,9;" + position);
		}
		assertRefused("an at= has no position", POSITIONS, "stone at=");
		assertRefused("an at= has no position", POSITIONS, "stone at=;");
	}

	@Test
	void whatIsNotWrittenLikeABlockIsRefused() {
		for (String word : List.of("Stone", "oak_stairs[facing", "oak_stairs[facing]", "oak_stairs[facing=east]x", "from=1,2,3", "stone,dirt", "\"stone\"", "石頭")) {
			assertRefused(word + " is not written like a block", BLOCKS, word + " at=1,2,3");
		}
	}

	@Test
	void anIdHasNothingThatALineIsMadeOf() {
		for (String id : List.of("stone", "minecraft:the_nether", "other-mod:walls/stone.2")) assertTrue(AreaReader.isId(id), id);
		for (String none : List.of("", "Stone", "x n=9", "x\n- died", "x[y]", "\"x\"", "x;y")) assertFalse(AreaReader.isId(none), none);
	}

	@Test
	void airIsRefusedAndTheHintNamesOpen() {
		for (String air : List.of("air", "minecraft:air")) {
			assertRefused("air is no block", "leave it out; for places where the lines before it are to change nothing, write open instead of air, such as open"
				+ " at=11..17,65..68,-4..2; to take away what is there, call break_block for a single block, level_ground for ground, tear_down for what somebody has built",
				"stone at=1,2,3 " + air + " at=1,2,3");
		}
	}

	@Test
	void asManyPlacesAsAllowedCanBeRead() {
		assertNull(AreaReader.read("stone at=0..31,0..31,0..15 open at=0..31,0..31,16..31").refusal());
	}

	@Test
	void moreAreRefusedBeforeTheyAreLookedAt() {
		String hint = "make a part of it with each call, such as one storey";
		assertRefused("there are 32769 places in all lines together, and at most 32768 are allowed", hint, "stone at=0..31,0..31,0..15 open at=0..31,0..31,16..31;0,0,0");
		String all = "-99999999..99999999";
		assertTrue(AreaReader.read("stone at=" + all + "," + all + "," + all).refusal().text().endsWith("and at most 32768 are allowed | hint=" + hint));
	}

	@Test
	void aLongTextIsReadInOneGo() {
		String positions = "1,2,3;".repeat(20_000);
		assertEquals(20_000, entries("stone at=" + positions).getFirst().boxes().size());
		assertRefused("x".repeat(500_000) + "] is not written like a block", BLOCKS, "x".repeat(500_000) + "] at=1,2,3");
	}

	@Test
	void aRefusalSaysWhichLineItIsAbout() {
		assertEquals(3, AreaReader.read("stone at=1,2,3\n\ndirt at=x\nglass at=4,5,6").line());
		assertEquals(2, AreaReader.read("stone at=1,2,3\nStone at=1,2,3").line());
		assertEquals(2, AreaReader.read("stone at=1,2,3\nglass\n\ndirt at=4,5,6").line(), "where the block is that has no places");
		assertEquals(2, AreaReader.read("stone at=1,2,3\nglass\n\n").line(), "the same at the end");
		assertEquals(0, AreaReader.read("\n\n").line(), "nothing is named");
		assertEquals(0, AreaReader.read("stone at=0..99,0..99,0..99\nstone at=1,2,3").line(), "it is about all lines together");
		assertEquals(0, AreaReader.read("stone at=1,2,3").line(), "nothing is wrong");
	}

	private static List<Entry> entries(String text) {
		AreaReader.Reading reading = AreaReader.read(text);
		assertNull(reading.refusal());
		return reading.entries();
	}

	/** Checks what was read by how it would be written again. */
	private static void assertRead(String expected, String text) {
		assertEquals(expected, entries(text).stream().map(Entry::text).collect(Collectors.joining("\n")));
	}

	private static void assertRefused(String reason, String hint, String text) {
		assertEquals("ERR INVALID_ARGUMENT | " + reason + " | hint=" + hint, AreaReader.read(text).refusal().text());
	}
}
