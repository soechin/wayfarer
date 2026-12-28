package wayfarer.notes;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import wayfarer.core.building.Blueprint;
import wayfarer.core.building.Unfinished;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildingMemoryTest {
	private static final ToolResult REPLY = ToolResult.ok("OK built=7 left=2 pos=1,2,3");
	private static final String NOTHING = "ERR INVALID_ARGUMENT | no unfinished building is remembered in this world | hint=to begin one, call build with blocks";
	private static final String HOUSE = "stone at=0..8,64..70,0..8\nopen at=1..7,65..69,1..7";
	private static final String GOOD = "\"dimension\": \"minecraft:overworld\", \"blocks\": \"stone at=0..8,64,0\", \"left\": {\"stone\": 3}";
	@TempDir
	private Path world;
	private Path folder;
	private Path file;
	private BuildingMemory memory;

	@BeforeEach
	void setUp() {
		folder = world.resolve("wayfarer");
		file = folder.resolve("building.json");
		memory = ofSave();
	}

	@Test
	void withoutAFileNothingIsRememberedAndNothingIsWritten() throws Exception {
		assertEquals(NOTHING, memory.recall().refusal().text());
		assertEquals(NOTHING, memory.forget().text());
		assertSame(REPLY, memory.ended(finished(HOUSE), REPLY));
		assertEquals(List.of(), in(world));
	}

	@Test
	void whatIsUnfinishedIsThereAfterARestart() throws Exception {
		assertSame(REPLY, memory.ended(unfinished(HOUSE), REPLY));
		assertEquals(unfinished(HOUSE), ofSave().recall().building());
		assertEquals(List.of("wayfarer", "wayfarer/building.json"), in(world));
		assertEquals("""
			{
			  "dimension": "minecraft:overworld",
			  "blocks": "stone at=0..8,64..70,0..8\\nopen at=1..7,65..69,1..7",
			  "left": {
			    "stone": 3
			  }
			}""", Files.readString(file));
	}

	@Test
	void helperBlocksThatAreStillThereAreKeptWithIt() throws Exception {
		Unfinished building = new Unfinished("minecraft:overworld", Blueprint.read(HOUSE).design(), Map.of("stone", 3),
			Map.of(new Pos(9, 64, 0), "dirt", new Pos(-9, 65, 1), "cobblestone"));
		assertSame(REPLY, memory.ended(building, REPLY));
		assertEquals(building, ofSave().recall().building());
		assertTrue(Files.readString(file).contains("dirt at=9,64,0"));
		Unfinished onlyThese = new Unfinished("minecraft:overworld", building.design(), Map.of(), building.helpers());
		assertSame(REPLY, memory.ended(onlyThese, REPLY));
		assertEquals(onlyThese, ofSave().recall().building());
	}

	@Test
	void whatIsFinishedIsNoLongerRemembered() throws Exception {
		memory.ended(unfinished(HOUSE), REPLY);
		assertSame(REPLY, memory.ended(finished(HOUSE), REPLY));
		assertNull(memory.recall().building());
		assertEquals(List.of("wayfarer"), in(world));
	}

	@Test
	void soIsOneThatIsFoundFinished() {
		memory.ended(unfinished(HOUSE), REPLY);
		memory.recounted(null);
		memory.recounted(unfinished(HOUSE));
		assertEquals(unfinished(HOUSE), memory.recall().building());
		memory.recounted(finished(HOUSE));
		assertNull(memory.recall().building());
	}

	@Test
	void soIsOneWhoseDesignWasChangedBeforeItWasFinished() {
		memory.ended(unfinished(HOUSE), REPLY);
		assertSame(REPLY, memory.ended(finished(HOUSE + "\nglass at=0,66,4\nopen at=4,65..66,0"), REPLY));
		assertNull(memory.recall().building());
	}

	@Test
	void finishingSomethingElseLeavesItRemembered() {
		memory.ended(unfinished(HOUSE), REPLY);
		assertSame(REPLY, memory.ended(finished("glass at=2,64,0"), REPLY));
		assertEquals(unfinished(HOUSE), memory.recall().building());
	}

	@Test
	void aChangedDesignInTheSamePlaceReplacesIt() {
		memory.ended(unfinished(HOUSE), REPLY);
		String higher = "stone at=0..8,64..75,0..8";
		assertSame(REPLY, memory.ended(unfinished(higher), REPLY));
		assertEquals(unfinished(higher), memory.recall().building());
	}

	@Test
	void ofADesignThatLeavesSomeOfItOutTheReplySaysWhatIsForgotten() {
		memory.ended(unfinished(HOUSE), REPLY);
		Unfinished furniture = unfinished("chest at=2,65,2");
		assertEquals(REPLY.text() + "\nforgotten_build at=0..8,64..70,0..8 dim=minecraft:overworld left=stone:3", memory.ended(furniture, REPLY).text());
		assertEquals(furniture, memory.recall().building());
		assertSame(REPLY, memory.ended(furniture, REPLY), "it is the one that is remembered now");
	}

	@Test
	void oneInAnotherPlaceIsNotRememberedInstead() {
		memory.ended(unfinished(HOUSE), REPLY);
		assertEquals(REPLY.text() + "\nbuilding remembered=false why=\"another one is remembered: at=0..8,64..70,0..8 dim=minecraft:overworld; to remember this one"
			+ " instead, call build with only forget=true, and then with these blocks and only_count=true\"", memory.ended(unfinished("stone at=99,64,0"), REPLY).text());
		assertEquals(unfinished(HOUSE), memory.recall().building());
	}

	@Test
	void forgettingTellsWhatItWas() throws Exception {
		memory.ended(unfinished(HOUSE), REPLY);
		assertEquals("OK forgotten=true at=0..8,64..70,0..8 dim=minecraft:overworld\ndesign\n- stone at=0..8,64..70,0..8\n- open at=1..7,65..69,1..7", memory.forget().text());
		assertEquals(NOTHING, memory.forget().text());
		assertEquals(List.of("wayfarer"), in(world));
	}

	@Test
	void aDamagedFileIsToldAndLeftAlone() throws Exception {
		assertDamaged("it is not JSON", "{\"dimension\": \"minecr");
		assertDamaged("it has no names with texts", "");
		assertDamaged("it is too large", " ".repeat(2 << 20) + "{}");
		assertDamaged("it is without dimension, blocks or left", "{}");
		assertDamaged("it is without dimension, blocks or left", "{\"dimension\": \"minecraft:overworld\", \"blocks\": \"stone at=0..8,64,0\"}");
		assertDamaged("it is without dimension, blocks or left", "{\"dimension\": \"minecraft:overworld\", \"left\": {}}");
		assertDamaged("it is without dimension, blocks or left", "{\"blocks\": \"stone at=0..8,64,0\", \"left\": {}}");
		assertDamaged("it has something other than one building", "{" + GOOD + ", \"name\": \"house\"}");
		assertDamaged("it has something other than one building", "{" + GOOD + ", \"dimension\": \"minecraft:the_nether\"}");
		assertDamaged("it has something other than one building", "{" + GOOD + ", \"blocks\": \"stone at=0..8,64,0\"}");
		assertDamaged("it has something other than one building", "{" + GOOD + ", \"left\": {\"stone\": 3}}");
		assertDamaged("it has a value of another kind", "{\"dimension\": [\"minecraft:overworld\"]}");
		assertDamaged("it has a value of another kind", "{\"left\": 3}");
		assertDamaged("it has a value of another kind", "{\"left\": {\"stone\": \"many\"}}");
		assertDamaged("its dimension is not written like an id", "{" + GOOD.replace("overworld", "x missing=stone:9") + "}");
		assertDamaged("its blocks are not written as build takes blocks", "{" + GOOD.replace("0..8,64", "0..8") + "}");
		assertDamaged("its helpers are not written as build takes blocks", "{" + GOOD + ", \"helpers\": \"dirt\"}");
		assertDamaged("it has something other than one building", "{" + GOOD + ", \"helpers\": \"dirt at=1,65,0\", \"helpers\": \"dirt at=2,65,0\"}");
		assertDamaged("it has a wrong number of blocks in left", "{" + GOOD.replace("3", "0") + "}");
		assertDamaged("it has a wrong number of blocks in left", "{" + GOOD.replace("3", "3, \"stone\": 4") + "}");
		assertDamaged("it has a wrong number of blocks in left", "{" + GOOD.replace("\"stone\":", "\"x\\n- died\":") + "}");
	}

	@Test
	void theNextBuildingReplacesADamagedFileThatIsKept() throws Exception {
		Files.createDirectory(folder);
		Files.writeString(file, "first");
		assertSame(REPLY, memory.ended(finished(HOUSE), REPLY), "nothing to remember");
		assertEquals("first", Files.readString(file));
		assertEquals(REPLY.text() + "\nbuilding damaged=building-damaged-1.json", memory.ended(unfinished(HOUSE), REPLY).text());
		assertEquals(unfinished(HOUSE), memory.recall().building());
		assertEquals("first", Files.readString(folder.resolve("building-damaged-1.json")));
	}

	@Test
	void forgettingKeepsACopyOfADamagedFile() throws Exception {
		Files.createDirectory(folder);
		Files.writeString(file, "first");
		assertEquals("OK forgotten=true damaged=building-damaged-1.json", memory.forget().text());
		assertEquals(List.of("wayfarer", "wayfarer/building-damaged-1.json"), in(world));
	}

	@Test
	void whenItCannotBeWrittenTheReplySaysSo() throws Exception {
		memory.ended(unfinished(HOUSE), REPLY);
		// Where the new file is written before it takes the place of the old one.
		Files.createDirectory(folder.resolve("building.json.tmp"));
		String reply = memory.ended(unfinished("stone at=0..8,64,0"), REPLY).text();
		assertTrue(reply.startsWith(REPLY.text() + "\nbuilding remembered=false why=\"the file for it cannot be written ("), reply);
		assertEquals(unfinished(HOUSE), memory.recall().building());
	}

	@Test
	void whenItCannotBeReadTheAnswerSaysSo() throws Exception {
		Files.createDirectories(file);
		for (String reply : List.of(memory.recall().refusal().text(), memory.forget().text())) {
			assertTrue(reply.startsWith("ERR NOT_READ | the file with the unfinished building cannot be read or removed ("), reply);
			assertTrue(reply.endsWith(") | hint=call build with blocks, which say what goes where"), reply);
			assertFalse(reply.contains(world.toString()), reply);
		}
		assertSame(REPLY, memory.ended(finished(HOUSE), REPLY));
	}

	@Test
	void onAnUnknownServerNothingIsRemembered() {
		BuildingMemory unknown = new BuildingMemory(null);
		assertEquals(NOTHING, unknown.recall().refusal().text());
		assertEquals(NOTHING, unknown.forget().text());
		assertSame(REPLY, unknown.ended(finished(HOUSE), REPLY));
		assertEquals(REPLY.text() + "\nbuilding remembered=false why=\"the game does not say which server this is, so it could not be found again\"",
			unknown.ended(unfinished(HOUSE), REPLY).text());
	}

	@Test
	void whetherOneWillBeRememberedIsKnownBefore() {
		String here = "minecraft:overworld";
		Blueprint house = Blueprint.read(HOUSE).design(), elsewhere = Blueprint.read("stone at=99,64,0").design();
		assertTrue(memory.takes(here, house));
		memory.ended(unfinished(HOUSE), REPLY);
		assertTrue(memory.takes(here, house));
		assertFalse(memory.takes(here, elsewhere), "another one is remembered");
		assertFalse(new BuildingMemory(null).takes(here, house), "nobody knows which server this is");
	}

	@Test
	void eachWorldOnAServerHasABuildingOfItsOwn() throws Exception {
		BuildingMemory friend = new BuildingMemory(WorldFolder.ofServer(world, "lan-1"));
		friend.ended(unfinished(HOUSE), REPLY);
		assertNull(new BuildingMemory(WorldFolder.ofServer(world, "lan-2")).recall().building());
		assertNull(memory.recall().building());
		assertEquals(List.of("wayfarer", "wayfarer/notes", "wayfarer/notes/lan-1", "wayfarer/notes/lan-1/building.json"), in(world));
	}

	@Test
	void ofSeveralAtTheSameTimeOneIsRemembered() {
		List<CompletableFuture<String>> calls = new ArrayList<>();
		for (int i = 0; i < 20; i++) {
			Unfinished building = unfinished("stone at=" + 10 * i + ",64,0");
			calls.add(CompletableFuture.supplyAsync(() -> ofSave().ended(building, REPLY).text()));
		}
		assertEquals(1, calls.stream().map(CompletableFuture::join).filter(REPLY.text()::equals).count());
	}

	private BuildingMemory ofSave() {
		return new BuildingMemory(WorldFolder.ofSave(world));
	}

	private static Unfinished unfinished(String blocks) {
		return new Unfinished("minecraft:overworld", Blueprint.read(blocks).design(), Map.of("stone", 3), Map.of());
	}

	private static Unfinished finished(String blocks) {
		return new Unfinished("minecraft:overworld", Blueprint.read(blocks).design(), Map.of(), Map.of());
	}

	private void assertDamaged(String why, String content) throws IOException {
		Files.createDirectories(folder);
		Files.writeString(file, content);
		assertEquals("ERR NOT_READ | the file with the unfinished building is damaged: " + why + " | hint=tell the user, who can repair wayfarer/building.json in the"
			+ " save folder of this world; to go on without it, call build with only forget=true, which keeps a copy of it, and then with blocks", memory.recall().refusal().text());
		assertEquals(content, Files.readString(file));
	}

	private static List<String> in(Path folder) throws IOException {
		try (Stream<Path> paths = Files.walk(folder)) {
			return paths.filter(path -> !path.equals(folder)).map(path -> folder.relativize(path).toString()).sorted().toList();
		}
	}
}
