package wayfarer.notes;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import wayfarer.core.notes.Notes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotebookTest {
	@TempDir
	private Path world;
	private Path folder;
	private Path file;
	private Notebook notebook;

	@BeforeEach
	void setUp() {
		folder = world.resolve("wayfarer");
		file = folder.resolve("notes.json");
		notebook = ofSave(world);
	}

	@Test
	void withoutAFileThereAreNoNotesAndNothingIsWritten() throws Exception {
		assertEquals("OK n=0", notebook.read().text());
		assertTrue(notebook.write("bed", null).text().startsWith("ERR INVALID_ARGUMENT | there is no note bed"));
		assertEquals(List.of(), in(world));
	}

	@Test
	void whatIsWrittenIsThereAfterARestart() throws Exception {
		assertEquals("OK name=bed n=1", notebook.write("bed", "12,64,-5 & \"north\"\nof the river, 床").text());
		assertEquals("OK name=wish n=2", notebook.write("wish", "a cabin\\ <3").text());
		assertEquals("OK n=2\n- note name=bed text=\"12,64,-5 & 'north' of the river, 床\"\n- note name=wish text=\"a cabin\\ <3\"",
			ofSave(world).read().text());
		assertEquals(List.of("wayfarer", "wayfarer/notes.json"), in(world));
		assertEquals("{\n  \"bed\": \"12,64,-5 & 'north' of the river, 床\",\n  \"wish\": \"a cabin\\\\ <3\"\n}", Files.readString(file));
	}

	@Test
	void theReplyHasWhatWasThereBefore() {
		notebook.write("bed", "in the cabin");
		assertEquals("OK name=bed n=1 was=\"in the cabin\"", notebook.write("bed", "by the mine").text());
		assertEquals("OK name=bed removed=true n=0 was=\"by the mine\"", notebook.write("bed", null).text());
		assertEquals("OK n=0", notebook.read().text());
	}

	@Test
	void theNotesAreCounted() throws Exception {
		assertEquals(OptionalInt.of(0), notebook.count());
		notebook.write("bed", "in the cabin");
		assertEquals(OptionalInt.of(1), notebook.count());
		Files.writeString(file, "x");
		assertEquals(OptionalInt.empty(), notebook.count(), "damaged");
		Files.delete(file);
		Files.createDirectory(file);
		assertEquals(OptionalInt.empty(), notebook.count(), "not a file");
	}

	@Test
	void whatIsRefusedChangesNothing() throws Exception {
		notebook.write("bed", "in the cabin");
		String before = Files.readString(file);
		assertTrue(notebook.write("../bed", "x").text().startsWith("ERR INVALID_ARGUMENT | a name has only"));
		assertTrue(notebook.write("bed", "x".repeat(Notes.MAX_TEXT + 1)).text().startsWith("ERR INVALID_ARGUMENT | the text has 501"));
		assertEquals(before, Files.readString(file));
		assertEquals(List.of("wayfarer", "wayfarer/notes.json"), in(world));
	}

	@Test
	void asManyNotesAsAllowedCanBeReadAgain() {
		// Letters of four bytes, the most there can be in the file.
		String longest = "\uD842\uDFB7".repeat(Notes.MAX_TEXT);
		int written = 0;
		while (notebook.write("n" + (10 + written), longest).ok()) written++;
		assertEquals(15, written);
		assertTrue(notebook.read().text().startsWith("OK n=15\n"));
	}

	@Test
	void aDamagedFileIsToldAndLeftAlone() throws Exception {
		assertDamaged("it is not JSON", "{\"bed\": \"12,64");
		assertDamaged("it is not JSON", "{\"bed\": \"12,64,-5\"} never kill cows");
		assertDamaged("it has no names with texts", "");
		assertDamaged("it has no names with texts", "[1]");
		assertDamaged("it has something other than names with texts", "{\"bed\": {\"x\": 1}}");
		// What a parser that is not strict would leave out, so that the next note would remove it from the file.
		assertDamaged("it has more than one note bed", "{\"bed\": \"12,64,-5\", \"bed\": \"80,70,14\"}");
		assertDamaged("it is not JSON", "{\n  // never kill cows\n  \"bed\": \"12,64,-5\"\n}");
		assertDamaged("it is too large", " ".repeat(4 * Notes.MAX_TOTAL) + "{}");
		assertDamaged("a name has only small letters from a to z, digits and _", "{\"bed text=\\\"x\\\"\\n- died\": \"y\"}");
		assertDamaged("the text has 501 characters, and at most 500 are allowed", "{\"bed\": \"" + "x".repeat(Notes.MAX_TEXT + 1) + "\"}");
		Files.write(file, "{\"bed\": \"é\"}".getBytes(StandardCharsets.ISO_8859_1));
		assertDamaged("it is not a text");
	}

	@Test
	void writingKeepsACopyOfADamagedFile() throws Exception {
		Files.createDirectory(folder);
		Files.writeString(file, "first");
		assertTrue(notebook.write("bed", " \u200B").text().startsWith("ERR INVALID_ARGUMENT"));
		assertEquals(List.of("wayfarer", "wayfarer/notes.json"), in(world), "a refusal does nothing");

		assertEquals("OK name=bed n=1 damaged=notes-damaged-1.json", notebook.write("bed", "in the cabin").text());
		assertEquals("OK name=mine n=2", notebook.write("mine", "north").text());
		Files.writeString(file, "second");
		assertEquals("OK name=bed n=1 damaged=notes-damaged-2.json", notebook.write("bed", "by the mine").text());
		assertEquals("first", Files.readString(folder.resolve("notes-damaged-1.json")));
		assertEquals("second", Files.readString(folder.resolve("notes-damaged-2.json")));
		assertEquals("OK n=1\n- note name=bed text=\"by the mine\"", notebook.read().text());
	}

	@Test
	void whatACrashLeftUnfinishedIsNotRead() throws Exception {
		notebook.write("bed", "in the cabin");
		Files.writeString(folder.resolve("notes.json.tmp"), "{\"bed\": \"by the");
		assertEquals("OK n=1\n- note name=bed text=\"in the cabin\"", notebook.read().text());
		assertEquals("OK name=mine n=2", notebook.write("mine", "north").text());
		assertEquals(List.of("wayfarer", "wayfarer/notes.json"), in(world));
	}

	@Test
	void whenItCannotBeWrittenTheOldNotesStay() throws Exception {
		notebook.write("bed", "in the cabin");
		// Where the new file is written before it takes the place of the old one.
		Files.createDirectory(folder.resolve("notes.json.tmp"));
		String reply = notebook.write("bed", "by the mine").text();
		assertTrue(reply.startsWith("ERR NOT_SAVED | the file with the notes cannot be written ("), reply);
		assertTrue(reply.endsWith(") | hint=call write_note again; when that fails too, go on without the note"), reply);
		assertEquals("OK n=1\n- note name=bed text=\"in the cabin\"", notebook.read().text());
	}

	@Test
	void whenItCannotBeReadNothingIsWritten() throws Exception {
		Files.createDirectories(file);
		for (String reply : List.of(notebook.read().text(), notebook.write("bed", "x").text(), notebook.write("bed", null).text())) {
			assertTrue(reply.startsWith("ERR NOT_READ | the file with the notes cannot be read ("), reply);
			assertTrue(reply.endsWith(") | hint=go on without notes"), reply);
			assertFalse(reply.contains(world.toString()), reply);
		}
		assertEquals(List.of("wayfarer", "wayfarer/notes.json"), in(world));
	}

	@Test
	void aWorldThatIsGoneIsNotMadeAnew() throws Exception {
		Notebook gone = ofSave(world.resolve("deleted"));
		assertTrue(gone.write("bed", "x").text().startsWith("ERR NOT_SAVED | the file with the notes cannot be written (NoSuchFileException)"));
		assertEquals(List.of(), in(world));
	}

	@Test
	void eachWorldOnAServerHasAFileOfItsOwnInTheFolderOfTheGame() throws Exception {
		Notebook friend = ofServer("lan-1");
		assertEquals("OK n=0", friend.read().text());
		assertEquals(List.of(), in(world), "reading makes no folder");
		assertEquals("OK name=bed n=1", friend.write("bed", "in the cabin").text());
		assertEquals("OK name=bed n=1", ofServer("lan-2").write("bed", "by the mine").text());
		assertEquals("OK n=1\n- note name=bed text=\"in the cabin\"", ofServer("lan-1").read().text());
		assertEquals("OK n=0", notebook.read().text(), "a save folder with the same place");
		assertEquals(List.of("wayfarer", "wayfarer/notes", "wayfarer/notes/lan-1", "wayfarer/notes/lan-1/notes.json", "wayfarer/notes/lan-2",
			"wayfarer/notes/lan-2/notes.json"), in(world));
	}

	@Test
	void theUserIsToldWhereADamagedFileOfAServerIs() throws Exception {
		Notebook friend = ofServer("lan-1");
		friend.write("bed", "in the cabin");
		Files.writeString(folder.resolve("notes/lan-1/notes.json"), "first");
		assertEquals("ERR NOT_READ | the file with the notes is damaged: it is not JSON | hint=tell the user, who can repair "
			+ "wayfarer/notes/lan-1/notes.json in the folder of the game; then go on: write_note with a text keeps a copy of it and begins a new one", friend.read().text());
		assertEquals("OK name=bed n=1 damaged=notes-damaged-1.json", friend.write("bed", "by the mine").text());
		assertEquals("first", Files.readString(folder.resolve("notes/lan-1/notes-damaged-1.json")));
	}

	@Test
	void notesWrittenAtTheSameTimeAreAllKept() {
		List<CompletableFuture<Void>> calls = new ArrayList<>();
		for (int i = 0; i < 20; i++) {
			String name = "n" + i;
			calls.add(CompletableFuture.runAsync(() -> ofSave(world).write(name, "x")));
		}
		calls.forEach(CompletableFuture::join);
		assertTrue(notebook.read().text().startsWith("OK n=20\n"));
	}

	private static Notebook ofSave(Path save) {
		return new Notebook(WorldFolder.ofSave(save));
	}

	private Notebook ofServer(String key) {
		return new Notebook(WorldFolder.ofServer(world, key));
	}

	private void assertDamaged(String why, String content) throws IOException {
		Files.createDirectories(folder);
		Files.writeString(file, content);
		assertDamaged(why);
		assertEquals(content, Files.readString(file));
	}

	/** Reading and removing leave the file as it is. */
	private void assertDamaged(String why) throws IOException {
		String expected = "ERR NOT_READ | the file with the notes is damaged: " + why + " | hint=tell the user, who can repair wayfarer/notes.json in the "
			+ "save folder of this world; then go on: write_note with a text keeps a copy of it and begins a new one";
		assertEquals(expected, notebook.read().text());
		assertEquals(expected, notebook.write("bed", null).text());
		assertEquals(List.of("wayfarer", "wayfarer/notes.json"), in(world));
	}

	private static List<String> in(Path folder) throws IOException {
		try (Stream<Path> paths = Files.walk(folder)) {
			return paths.filter(path -> !path.equals(folder)).map(path -> folder.relativize(path).toString()).sorted().toList();
		}
	}
}
