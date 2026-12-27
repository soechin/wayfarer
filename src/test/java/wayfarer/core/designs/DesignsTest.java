package wayfarer.core.designs;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.ToolResult;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesignsTest {
	private static final Designs DESIGNS = new Designs(List.of("house.txt"),
		new TreeMap<>(Map.of("school", List.of("school/gate.txt", "school/library.txt"), "hut", List.of("hut/hut.txt"))));

	@Test
	void aFileCanBeBuiltWhereverItIs() {
		for (String name : List.of("house.txt", "school/gate.txt", "school/library.txt", "hut/hut.txt")) assertNull(DESIGNS.refusal(name), name);
	}

	@Test
	void anUnknownNameIsAnsweredWithThoseThatThereAre() {
		String hint = "give one of these names: \"hut/hut.txt\", \"school/gate.txt\", \"school/library.txt\", \"house.txt\"";
		for (String name : List.of("house", "library.txt", "school/gate", "../house.txt", "school/../house.txt", "/etc/passwd", "School/gate.txt", "school/")) {
			assertRefused("there is no design \"" + name + "\"", hint, DESIGNS.refusal(name));
		}
	}

	@Test
	void ofVeryManyNamesOnlyTheFirstOnesAreTold() {
		List<String> names = IntStream.rangeClosed(1, 152).mapToObj(i -> i + ".txt").toList();
		String text = new Designs(names, Collections.emptySortedMap()).refusal("x").text();
		assertTrue(text.endsWith("\"150.txt\", or one of 2 more"), text);
		assertTrue(new Designs(names.subList(0, 150), Collections.emptySortedMap()).refusal("x").text().endsWith("\"150.txt\""));
	}

	@Test
	void withoutAnyDesignTheUserIsToPutOneThere() {
		assertRefused("there is no design in wayfarer/designs in the folder of the game",
			"ask the user to put the file with the design there, whose name must end in .txt", new Designs(List.of(), Collections.emptySortedMap()).refusal("house.txt"));
	}

	@Test
	void aFolderIsNotBuiltAtOnce() {
		String hint = "call read_design with it to see them, then call build_design with one of them";
		assertRefused("\"school\" is a folder with 2 files, and a call builds a part of one file", hint, DESIGNS.refusal("school"));
		assertRefused("\"hut\" is a folder with 1 file, and a call builds a part of one file", hint, DESIGNS.refusal("hut"));
	}

	@Test
	void allFoldersAndFilesCanBeLookedAt() {
		assertNull(DESIGNS.refusal(null, null));
		assertNull(DESIGNS.refusal("school", null));
		assertNull(DESIGNS.refusal("house.txt", null));
		assertNull(DESIGNS.refusal("house.txt", 1));
		assertTrue(DESIGNS.refusal("x", null).text().startsWith("ERR INVALID_ARGUMENT | there is no design \"x\""));
	}

	@Test
	void onlyAFileHasParts() {
		assertRefused("part is a part of one design, and design is missing", "give design as well, or leave part out to see all designs", DESIGNS.refusal(null, 1));
		assertRefused("part is a part of one file, and \"school\" is a folder", "leave part out to see its files", DESIGNS.refusal("school", 1));
	}

	@Test
	void ofSeveralPartsOneMustBeNamed() {
		assertRefused("\"house.txt\" has 4 parts, and part is missing", "begin with part=1, and when it is finished, go on with the next one", Designs.partRefusal("house.txt", null, 4));
		assertNull(Designs.partRefusal("house.txt", null, 1));
	}

	@Test
	void aPartThatThereIsNotIsRefused() {
		assertNull(Designs.partRefusal("house.txt", 1, 4));
		assertNull(Designs.partRefusal("house.txt", 4, 4));
		for (int part : new int[] {-1, 0, 5}) assertRefused("\"house.txt\" has no part " + part, "give a number from 1 to 4", Designs.partRefusal("house.txt", part, 4));
		assertRefused("\"house.txt\" has no part 2", "leave part out: the file has only one", Designs.partRefusal("house.txt", 2, 1));
	}

	private static void assertRefused(String reason, String hint, ToolResult refusal) {
		assertEquals("ERR INVALID_ARGUMENT | " + reason + " | hint=" + hint, refusal.text());
	}
}
