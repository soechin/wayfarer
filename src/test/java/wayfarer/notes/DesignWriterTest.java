package wayfarer.notes;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesignWriterTest {
	private static final String STONE = "stone at=0,0,0";
	private static final String GLASS = "# A window\nglass at=0,0,0";
	@TempDir
	private Path game;
	private Path folder;
	private DesignWriter writer;

	@BeforeEach
	void setUp() {
		folder = game.resolve("wayfarer/saved_designs");
		writer = new DesignWriter(game);
	}

	@Test
	void theFileHasWhatTheAiHasWritten() throws Exception {
		assertTrue(writer.write("window.txt", GLASS, false).text().startsWith("OK design=\"window.txt\" parts=1 blocks=1 at=0,0,0 hint="));
		assertEquals(GLASS + "\n", Files.readString(folder.resolve("window.txt")));
		assertEquals(List.of("window.txt"), files(), "nothing else is left there");
		assertEquals("OK design=\"window.txt\" parts=1 blocks=1 at=0,0,0 about=\"A window\"\n- part n=1 blocks=1 at=0,0,0 kinds=glass:1", new DesignFolder(game).read("window.txt", null).text());
	}

	@Test
	void oneThatIsThereIsOnlyReplacedWhenTheAiSaysSo() throws Exception {
		writer.write("a.txt", STONE, false);
		assertTrue(writer.write("a.txt", GLASS, false).text().startsWith("ERR INVALID_ARGUMENT | there is a saved design \"a.txt\" already "));
		assertEquals(STONE + "\n", Files.readString(folder.resolve("a.txt")));
		assertTrue(writer.write("a.txt", GLASS, true).text().contains(" replaced=true "));
		assertEquals(GLASS + "\n", Files.readString(folder.resolve("a.txt")));
		assertFalse(writer.write("b.txt", GLASS, true).text().contains("replaced"), "there was none");
	}

	@Test
	void theDesignsOfTheUserStayAsTheyAre() throws Exception {
		Path users = Files.createDirectories(game.resolve("wayfarer/designs")).resolve("a.txt");
		Files.writeString(users, STONE);
		assertTrue(writer.write("a.txt", GLASS, true).ok());
		assertEquals(STONE, Files.readString(users));
	}

	@Test
	void theAiDeletesItsOwnDesignsAndNoOthers() throws Exception {
		Path users = Files.createDirectories(game.resolve("wayfarer/designs")).resolve("a.txt");
		Files.writeString(users, STONE);
		String none = "ERR INVALID_ARGUMENT | there is no saved design \"a.txt\" | hint=call read_design to see which there are: those with saved=true";
		assertEquals(none, writer.remove("a.txt").text(), "that of the user is none");
		writer.write("a.txt", GLASS, false);
		writer.write("b.txt", GLASS, false);
		assertEquals("OK design=\"a.txt\" removed=true", writer.remove("a.txt").text());
		assertEquals(none, writer.remove("a.txt").text(), "it is gone");
		assertEquals(List.of("b.txt"), files());
		assertEquals(STONE, Files.readString(users));
		assertTrue(writer.remove("../designs/a.txt").text().startsWith("ERR INVALID_ARGUMENT | the name of a design "));
		assertTrue(Files.exists(users));
	}

	@Test
	void aLinkIsReplacedAndNotFollowed() throws Exception {
		Path elsewhere = Files.writeString(game.resolve("elsewhere.txt"), STONE);
		Files.createDirectories(folder);
		Files.createSymbolicLink(folder.resolve("a.txt"), elsewhere);
		assertFalse(writer.write("a.txt", GLASS, false).ok());
		assertTrue(writer.write("a.txt", GLASS, true).ok());
		assertEquals(STONE, Files.readString(elsewhere));
		assertEquals(GLASS + "\n", Files.readString(folder.resolve("a.txt")));
	}

	@Test
	void whatIsRefusedWritesNothing() {
		assertTrue(writer.write("../a.txt", STONE, true).text().startsWith("ERR INVALID_ARGUMENT | the name of a design "));
		assertTrue(writer.write("a.txt", "stone", true).text().startsWith("ERR INVALID_ARGUMENT | line 1: stone has no at= "));
		assertFalse(Files.exists(game.resolve("wayfarer")));
	}

	@Test
	void whenTheFileCannotBeWrittenTheErrorSaysSo() throws Exception {
		Files.createDirectories(folder.getParent());
		Files.writeString(folder, "a file");
		assertEquals("ERR NOT_SAVED | the file with the design cannot be written (FileAlreadyExistsException)"
			+ " | hint=call write_design again; when that fails too, go on without saving it", writer.write("a.txt", STONE, false).text());
	}

	@Test
	void whenTheFileCannotBeDeletedTheErrorSaysSo() throws Exception {
		Files.createDirectories(folder.resolve("a.txt/inside"));
		assertEquals("ERR NOT_SAVED | the file with the design cannot be deleted (DirectoryNotEmptyException)"
			+ " | hint=call write_design again; when that fails too, go on and leave it there", writer.remove("a.txt").text());
	}

	private List<String> files() throws IOException {
		try (Stream<Path> files = Files.list(folder)) {
			return files.map(file -> file.getFileName().toString()).toList();
		}
	}
}
