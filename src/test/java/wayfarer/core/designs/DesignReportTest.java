package wayfarer.core.designs;

import org.junit.jupiter.api.Test;
import wayfarer.core.designs.DesignReport.Listed;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesignReportTest {
	private static final String HOUSE = "# A hut with a \"door\".\n# build 1 the floor\nstone at=0..2,0,0..2\n# build 2\nglass at=0,1,0 oak_door[facing=east] at=1,1,1";

	@Test
	void allDesignsAreListedFoldersFirst() {
		Designs designs = new Designs(List.of("house.txt"), new TreeMap<>(Map.of("school", List.of("school/a.txt", "school/b.txt"))));
		assertEquals("""
			OK designs=2
			- folder design="school" files=2
			- file design="house.txt" parts=2 blocks=11 at=0..2,0..2,0..2 about="A hut with a 'door'.\"""", DesignReport.all(designs, List.of(Listed.of("house.txt", false, HOUSE))).text());
	}

	@Test
	void thoseThatTheAiHasSavedAreMarked() {
		Designs designs = new Designs(List.of("hut.txt", "wall.txt"), Collections.emptySortedMap());
		assertEquals("""
			OK designs=2
			- file design="hut.txt" saved=true parts=1 blocks=1 at=0,0,0
			- file design="wall.txt" saved=true unreadable="line 1: stone has no at= behind it\"""",
			DesignReport.all(designs, List.of(Listed.of("hut.txt", true, "stone at=0,0,0"), Listed.of("wall.txt", true, "stone"))).text());
	}

	@Test
	void withoutDesignsTheReplySaysWhereTheyGo() {
		assertEquals("OK designs=0 hint=\"ask the user to put files with designs into wayfarer/designs in the folder of the game; the name of each must end in .txt. write_design saves one of your own\"",
			DesignReport.all(new Designs(List.of(), Collections.emptySortedMap()), List.of()).text());
	}

	@Test
	void theFilesOfAFolderAreToldTogether() {
		assertEquals("""
			OK design="school" files=2 blocks=12 at=-7..2,0..9,0..2 hint="give build_design the same x, y and z for all of these files, so that they fit together"
			- file design="school/a.txt" parts=2 blocks=11 at=0..2,0..2,0..2 about="A hut with a 'door'."
			- file design="school/b.txt" parts=1 blocks=1 at=-7,9,0""", DesignReport.folder("school", List.of(Listed.of("school/a.txt", false, HOUSE), Listed.of("school/b.txt", false, "stone at=-7,9,0"))).text());
	}

	@Test
	void aFileThatCannotBeReadDoesNotHideTheOthers() {
		List<Listed> files = List.of(Listed.of("school/a.txt", false, "# build 2"), Listed.of("school/b.txt", false, "stone at=-7,9,0"), Listed.of("school/c.txt", false, "stone"),
			Listed.unreadable("school/d.txt", false, new Unreadable("it is too large", null)));
		assertEquals("""
			OK design="school" files=4 blocks=1 at=-7,9,0 hint="give build_design the same x, y and z for all of these files, so that they fit together"
			- file design="school/a.txt" unreadable="line 1: this is the heading of build 2, and build 1 comes next"
			- file design="school/b.txt" parts=1 blocks=1 at=-7,9,0
			- file design="school/c.txt" unreadable="line 1: stone has no at= behind it"
			- file design="school/d.txt" unreadable="it is too large\"""", DesignReport.folder("school", files).text());
	}

	@Test
	void ofAFolderWithNothingToReadThereIsNoSize() {
		assertTrue(DesignReport.folder("school", List.of(Listed.of("school/c.txt", false, "stone"))).text().startsWith("OK design=\"school\" files=1 hint="));
	}

	@Test
	void ofVeryManyFilesOnlyTheFirstOnesAreListed() {
		List<Listed> files = IntStream.rangeClosed(1, 151).mapToObj(i -> Listed.of(i + ".txt", false, "stone at=0,0,0")).toList();
		String all = DesignReport.all(new Designs(List.of(), Collections.emptySortedMap()), files).text();
		assertTrue(all.startsWith("OK designs=151 cut=true\n- file design=\"1.txt\""), all);
		assertEquals(151, all.lines().count());
		assertFalse(DesignReport.all(new Designs(List.of(), Collections.emptySortedMap()), files.subList(0, 150)).text().contains("cut"));
	}

	@Test
	void thePartsOfAFileAreListedWithWhatTheyAreMadeOf() throws Exception {
		assertEquals("""
			OK design="house.txt" parts=2 blocks=11 at=0..2,0..2,0..2 about="A hut with a 'door'."
			- part n=1 blocks=9 at=0..2,0,0..2 kinds=stone:9 about="the floor"
			- part n=2 blocks=2 at=0..1,1..2,0..1 kinds=glass:1,oak_door:1""", DesignReport.file("house.txt", false, DesignFile.read(HOUSE)).text());
	}

	@Test
	void ofManyKindsThoseWithTheMostBlocksAreNamed() throws Exception {
		String text = "a at=0,0,0 b at=0..2,1,0 c at=0,2,0 d[x=y] at=0,3,0 d[x=z] at=1,3,0 e at=0,4,0 f at=0,5,0";
		assertTrue(DesignReport.file("x.txt", false, DesignFile.read(text)).text().endsWith(" kinds=b:3,d:2,a:1,c:1,e:1 more_kinds=1"));
		assertTrue(DesignReport.file("x.txt", false, DesignFile.read(text.replace(" f at=0,5,0", ""))).text().endsWith(" kinds=b:3,d:2,a:1,c:1,e:1"));
	}

	@Test
	void aFileWithAPartThatCannotBeReadIsRefused() throws Exception {
		assertEquals("ERR NOT_READ | the design \"x.txt\" cannot be read: line 4: glass has no at= behind it"
			+ " | hint=tell the user, who can change the file: write where it goes, such as glass at=10..18,64,-5",
			DesignReport.file("x.txt", false, DesignFile.read("# build 1\nstone at=0,0,0\n# build 2\nglass")).text());
	}

	@Test
	void whatIsWrongInADesignOfItsOwnTheAiCorrects() throws Exception {
		String expected = "ERR NOT_READ | the design \"x.txt\" cannot be read: line 1: glass has no at= behind it"
			+ " | hint=call write_design with the corrected design and replace=true: write where it goes, such as glass at=10..18,64,-5";
		DesignFile file = DesignFile.read("glass");
		assertEquals(expected, DesignReport.file("x.txt", true, file).text());
		assertEquals(expected, DesignReport.part("x.txt", true, file, file.parts().getFirst()).text());
	}

	@Test
	void aPartIsToldBlockByBlock() throws Exception {
		DesignFile file = DesignFile.read(HOUSE);
		assertEquals("""
			OK design="house.txt" part=1 parts=2 blocks=9 at=0..2,0,0..2 about="the floor"
			blocks
			- stone at=0..2,0,0..2""", DesignReport.part("house.txt", false, file, file.parts().getFirst()).text());
		assertEquals("""
			OK design="house.txt" part=2 parts=2 blocks=2 at=0..1,1..2,0..1
			blocks
			- glass at=0,1,0
			- oak_door[facing=east] at=1,1,1""", DesignReport.part("house.txt", false, file, file.parts().getLast()).text());
	}

	@Test
	void aPartThatCannotBeReadIsRefused() throws Exception {
		DesignFile file = DesignFile.read("# build 1\nglass");
		assertTrue(DesignReport.part("x.txt", false, file, file.parts().getFirst()).text().startsWith("ERR NOT_READ | the design \"x.txt\" cannot be read: line 2: glass has no at="));
	}

	@Test
	void ofAVeryLongPartOnlyTheFirstLinesAreTold() throws Exception {
		// Each line has 2,000 positions of 6 characters.
		String line = " at=" + IntStream.range(0, 2_000).mapToObj(_ -> "1,2,3").collect(Collectors.joining(";"));
		DesignFile file = DesignFile.read("a" + line + "\nb" + line + "\nc" + line);
		String told = DesignReport.part("x.txt", false, file, file.parts().getFirst()).text();
		assertTrue(told.startsWith("OK design=\"x.txt\" part=1 parts=1 blocks=1 at=1,2,3 cut=true\nblocks\n- a at="), told.substring(0, 100));
		assertEquals(4, told.lines().count());
	}

	@Test
	void whatALongTextSaysOfADesignIsCut() throws Exception {
		String about = "\uD83C\uDFE0".repeat(2_001);
		DesignFile file = DesignFile.read("# " + about + "\nstone at=0,0,0");
		assertTrue(DesignReport.file("x.txt", false, file).text().lines().findFirst().orElseThrow().endsWith(" about=\"" + "\uD83C\uDFE0".repeat(2_000) + "...\""));
		String listed = DesignReport.folder("y", List.of(Listed.of("y/x.txt", false, "# " + about + "\nstone at=0,0,0"))).text();
		assertTrue(listed.endsWith(" about=\"" + "\uD83C\uDFE0".repeat(100) + "...\""), listed);
	}

	@Test
	void whatCannotBeSeenSaysNothing() throws Exception {
		assertFalse(DesignReport.file("x.txt", false, DesignFile.read("# \u200B\nstone at=0,0,0")).text().contains("about"));
	}
}
