package wayfarer.notes;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesignFolderTest {
	private static final String STONE = "stone at=0,0,0";
	@TempDir
	private Path game;
	private Path folder;
	private DesignFolder designs;

	@BeforeEach
	void setUp() {
		folder = game.resolve("wayfarer/designs");
		designs = new DesignFolder(game);
	}

	@Test
	void theFolderIsMadeSoThatTheUserFindsIt() throws Exception {
		assertTrue(designs.read(null, null).text().startsWith("OK designs=0 "), "without it there are none");
		assertFalse(Files.exists(folder), "reading makes nothing");
		designs.make();
		assertTrue(Files.isDirectory(folder));
		put("house.txt", STONE);
		designs.make();
		assertEquals("OK designs=1\n- file design=\"house.txt\" parts=1 blocks=1 at=0,0,0", designs.read(null, null).text(), "what is there stays");
	}

	@Test
	void whenTheFolderCannotBeMadeTheGameGoesOn() throws Exception {
		Files.writeString(game.resolve("wayfarer"), "a file");
		designs.make();
		assertEquals("a file", Files.readString(game.resolve("wayfarer")));
	}

	@Test
	void filesAndFoldersAreListedInTheOrderOfTheirNames() throws Exception {
		put("b.txt", STONE);
		put("a.TXT", STONE);
		put("school/02-gym.txt", STONE);
		put("school/01-gate.txt", STONE);
		assertEquals(List.of("OK designs=3", "- folder design=\"school\" files=2", "- file design=\"a.TXT\" parts=1 blocks=1 at=0,0,0", "- file design=\"b.txt\" parts=1 blocks=1 at=0,0,0"),
			designs.read(null, null).text().lines().toList());
		assertEquals(List.of("- file design=\"school/01-gate.txt\" parts=1 blocks=1 at=0,0,0", "- file design=\"school/02-gym.txt\" parts=1 blocks=1 at=0,0,0"),
			designs.read("school", null).text().lines().skip(1).toList());
	}

	@Test
	void theDesignsOfTheAiAreListedWithThoseOfTheUser() throws Exception {
		put("b.txt", STONE);
		put("school/gate.txt", STONE);
		put("../saved_designs/a.txt", STONE);
		put("../saved_designs/c.txt", STONE);
		assertEquals(List.of("OK designs=4", "- folder design=\"school\" files=1", "- file design=\"a.txt\" saved=true parts=1 blocks=1 at=0,0,0", "- file design=\"b.txt\" parts=1 blocks=1 at=0,0,0",
			"- file design=\"c.txt\" saved=true parts=1 blocks=1 at=0,0,0"), designs.read(null, null).text().lines().toList());
		assertTrue(designs.find("a.txt", null).saved());
		assertFalse(designs.find("b.txt", null).saved());
	}

	@Test
	void ofTwoWithTheSameNameThatOfTheAiCounts() throws Exception {
		put("house.txt", STONE);
		put("hut.txt/gate.txt", STONE);
		put("../saved_designs/house.txt", "glass at=0,0,0");
		put("../saved_designs/hut.txt", "glass at=0,0,0");
		assertEquals("OK designs=2\n- file design=\"house.txt\" saved=true parts=1 blocks=1 at=0,0,0\n- file design=\"hut.txt\" saved=true parts=1 blocks=1 at=0,0,0",
			designs.read(null, null).text());
		for (String name : List.of("house.txt", "hut.txt")) {
			assertTrue(designs.read(name, 1).text().endsWith("\n- glass at=0,0,0"), name);
			assertEquals(List.of("glass at=0,0,0"), designs.find(name, null).part().design().lines(), name);
		}
		Files.delete(folder.resolve("../saved_designs/house.txt"));
		assertEquals(List.of(STONE), designs.find("house.txt", null).part().design().lines(), "that of the user is still there");
	}

	@Test
	void aDesignOfTheAiThatCannotBeReadIsNoMatterForTheUser() throws Exception {
		put("../saved_designs/hut.txt", "# build 2\n" + STONE);
		String expected = "ERR NOT_READ | the design \"hut.txt\" cannot be read: line 1: this is the heading of build 2, and build 1 comes next | hint=call write_design ";
		assertTrue(designs.read("hut.txt", null).text().startsWith(expected), designs.read("hut.txt", null).text());
		assertRefused(expected, "hut.txt", 1);
	}

	@Test
	void besideTheDesignsOfTheAiNothingElseIsRead() throws Exception {
		put("house.txt", STONE);
		put("../saved_designs/hut.txt.tmp", STONE);
		put("../saved_designs/old/hut.txt", STONE);
		Files.createSymbolicLink(folder.resolve("../saved_designs/link.txt"), folder.resolve("house.txt"));
		assertEquals("OK designs=1\n- file design=\"house.txt\" parts=1 blocks=1 at=0,0,0", designs.read(null, null).text());
	}

	@Test
	void whatIsNoDesignIsPassedOver() throws Exception {
		put("README.md", "read me");
		put(".hidden.txt", STONE);
		put("school/plan.svg", "<svg/>");
		put("school/old/gate.txt", STONE);
		Files.createDirectories(folder.resolve("folder.txt"));
		assertTrue(designs.read(null, null).text().startsWith("OK designs=0 "));
		for (String name : List.of("README.md", ".hidden.txt", "school", "school/plan.svg", "school/old/gate.txt", "folder.txt")) assertUnknown(name);
	}

	@Test
	void nothingOutsideOfTheFolderCanBeRead() throws Exception {
		Files.writeString(game.resolve("secret.txt"), STONE);
		put("house.txt", STONE);
		put("school/gate.txt", STONE);
		for (String name : List.of("../../secret.txt", "school/../../../secret.txt", game.resolve("secret.txt").toString(), "./house.txt", "school/../house.txt",
			folder.resolve("house.txt").toString(), "school//gate.txt")) {
			assertUnknown(name);
		}
	}

	@Test
	void linksAreNotFollowed() throws Exception {
		Path secret = Files.createDirectories(game.resolve("secret"));
		Files.writeString(secret.resolve("secret.txt"), STONE);
		put("house.txt", STONE);
		put("school/gate.txt", STONE);
		Files.createSymbolicLink(folder.resolve("link.txt"), secret.resolve("secret.txt"));
		Files.createSymbolicLink(folder.resolve("link"), secret);
		Files.createSymbolicLink(folder.resolve("school/link.txt"), secret.resolve("secret.txt"));
		assertTrue(designs.read(null, null).text().startsWith("OK designs=2\n"));
		for (String name : List.of("link.txt", "link", "link/secret.txt", "school/link.txt")) assertUnknown(name);
	}

	@Test
	void aNameCanBeWrittenInAnyLanguageAndWithSpaces() throws Exception {
		put("櫻花 學園/茶屋 \"1\".txt", STONE);
		assertEquals("OK designs=1\n- folder design=\"櫻花 學園\" files=1", designs.read(null, null).text());
		assertTrue(designs.read("櫻花 學園", null).text().endsWith("\n- file design=\"櫻花 學園/茶屋 '1'.txt\" parts=1 blocks=1 at=0,0,0"));
		assertNull(designs.find("櫻花 學園/茶屋 '1'.txt", null).refusal(), "as it was told");
	}

	@Test
	void aFileIsReadWithItsPartsOrOneOfThem() throws Exception {
		put("house.txt", "# build 1\nstone at=0,0,0\n# build 2\nglass at=0,1,0");
		assertEquals(3, designs.read("house.txt", null).text().lines().count());
		assertEquals("OK design=\"house.txt\" part=2 parts=2 blocks=1 at=0,1,0\nblocks\n- glass at=0,1,0", designs.read("house.txt", 2).text());
		assertTrue(designs.read("house.txt", 3).text().startsWith("ERR INVALID_ARGUMENT | \"house.txt\" has no part 3 "));
	}

	@Test
	void aChangedFileIsReadAnew() throws Exception {
		put("house.txt", STONE);
		assertTrue(designs.read("house.txt", 1).text().endsWith("- stone at=0,0,0"));
		put("house.txt", "glass at=0,0,0");
		assertTrue(designs.read("house.txt", 1).text().endsWith("- glass at=0,0,0"));
	}

	@Test
	void aPartIsFoundToBeBuilt() throws Exception {
		put("house.txt", "# build 1\nstone at=0,0,0\n# build 2\nglass at=0,1,0");
		put("wall.txt", STONE);
		DesignFolder.Found second = designs.find("house.txt", 2);
		assertNull(second.refusal());
		assertEquals(2, second.parts());
		assertEquals(List.of("glass at=0,1,0"), second.part().design().lines());
		assertEquals(List.of(STONE), designs.find("wall.txt", null).part().design().lines(), "the only one need not be named");
	}

	@Test
	void whatCannotBeBuiltIsNotFound() throws Exception {
		put("house.txt", "# build 1\nstone at=0,0,0\n# build 2\nglass at=0,1,0");
		put("wrong.txt", "# build 2\n" + STONE);
		assertRefused("ERR INVALID_ARGUMENT | \"house.txt\" has 2 parts, and part is missing", "house.txt", null);
		assertRefused("ERR INVALID_ARGUMENT | \"house.txt\" has no part 3 ", "house.txt", 3);
		assertRefused("ERR INVALID_ARGUMENT | there is no design \"x\" ", "x", 1);
		assertRefused("ERR NOT_READ | the design \"wrong.txt\" cannot be read: line 1: ", "wrong.txt", 1);
	}

	@Test
	void aMistakeInOnePartDoesNotKeepTheOthersFromBeingBuilt() throws Exception {
		put("house.txt", "# build 1\nstone at=0,0,0\n# build 2\nglass");
		assertEquals(List.of(STONE), designs.find("house.txt", 1).part().design().lines());
		assertTrue(designs.read("house.txt", null).text().startsWith("ERR NOT_READ | the design \"house.txt\" cannot be read: line 4: "));
	}

	@Test
	void aFileThatIsNoTextIsToldWithItsReason() throws Exception {
		put("a.txt", "x");
		Files.write(folder.resolve("a.txt"), "stone at=0,0,0 # é".getBytes(StandardCharsets.ISO_8859_1));
		put("b.txt", STONE);
		assertEquals("OK designs=2\n- file design=\"a.txt\" unreadable=\"it is not a text in UTF-8\"\n- file design=\"b.txt\" parts=1 blocks=1 at=0,0,0", designs.read(null, null).text());
		assertEquals("ERR NOT_READ | the design \"a.txt\" cannot be read: it is not a text in UTF-8 | hint=tell the user, who can change the file: save it as plain text in UTF-8",
			designs.read("a.txt", null).text());
	}

	@Test
	void aFileThatIsTooLargeIsNotRead() throws Exception {
		put("a.txt", STONE + " ".repeat(DesignFolder.MAX_BYTES - STONE.length()));
		assertNull(designs.find("a.txt", null).refusal());
		put("a.txt", STONE + " ".repeat(DesignFolder.MAX_BYTES - STONE.length() + 1));
		assertRefused("ERR NOT_READ | the design \"a.txt\" cannot be read: it is larger than 1048576 bytes | hint=tell the user, who can change the file: divide it into several files", "a.txt", null);
	}

	@Test
	void whenTheFolderCannotBeReadTheErrorSaysSo() throws Exception {
		Files.createDirectories(folder.getParent());
		Files.writeString(folder, "a file");
		String expected = "ERR NOT_READ | the folder with the designs cannot be read (NotDirectoryException)";
		assertTrue(designs.read(null, null).text().startsWith(expected), designs.read(null, null).text());
		assertRefused(expected, "house.txt", null);
	}

	private void put(String name, String text) throws IOException {
		Path file = folder.resolve(name).normalize();
		Files.createDirectories(file.getParent());
		Files.writeString(file, text);
	}

	private void assertUnknown(String name) {
		assertRefused("ERR INVALID_ARGUMENT | there is no design", name, null);
		assertTrue(designs.read(name, null).text().startsWith("ERR INVALID_ARGUMENT | there is no design"), name);
	}

	private void assertRefused(String expected, String name, Integer part) {
		DesignFolder.Found found = designs.find(name, part);
		assertNull(found.part(), name);
		assertTrue(found.refusal().text().startsWith(expected), found.refusal().text());
	}
}
