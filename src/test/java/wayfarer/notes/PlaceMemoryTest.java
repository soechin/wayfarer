package wayfarer.notes;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.BlockPlace;
import wayfarer.core.observe.ItemList;
import wayfarer.core.places.Contents;
import wayfarer.core.places.Here;
import wayfarer.core.places.UsedPlace;
import wayfarer.core.places.UsedPlaces;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceMemoryTest {
	private static final String OVERWORLD = "minecraft:overworld";
	private static final UsedPlace CHEST = UsedPlace.chest("chest", new BlockPlace(OVERWORLD, 1, 64, -5), new Pos(2, 64, -5),
		Contents.of(50, List.of(new ItemList.Item("cobblestone", 80, null), new ItemList.Item("torch", 3, null))), 100);
	private static final UsedPlace ENDER_CHEST = UsedPlace.chest("ender_chest", new BlockPlace(OVERWORLD, 0, 0, 0), null, Contents.of(27, List.of()), 200);
	private static final UsedPlace BED = UsedPlace.bed("red_bed", new BlockPlace(OVERWORLD, 3, 64, 0), 300);
	private static final UsedPlace PORTAL = UsedPlace.portal("nether_portal", new BlockPlace(OVERWORLD, 9, 64, 0), new BlockPlace("minecraft:the_nether", 1, 70, 0), 400);
	@TempDir
	private Path world;
	private Path file;
	/** More than one, as in the game. */
	private final ExecutorService disk = Executors.newFixedThreadPool(4);
	private PlaceMemory memory;

	@BeforeEach
	void setUp() {
		file = world.resolve("wayfarer").resolve("places.json");
		memory = open();
	}

	@AfterEach
	void tearDown() {
		disk.shutdownNow();
	}

	@Test
	void withoutAFileThereAreNoPlacesAndNothingIsWritten() throws Exception {
		assertEquals("OK n=0", told());
		memory.change(places -> places.without(OVERWORLD, new Pos(1, 2, 3)));
		assertEquals("OK n=0", told());
		assertEquals(List.of(), in(world));
	}

	@Test
	void whatIsUsedIsThereAfterARestart() throws Exception {
		UsedPlaces all = new UsedPlaces(List.of(CHEST, ENDER_CHEST, BED, PORTAL));
		all.places().forEach(place -> memory.change(places -> places.with(place)));
		told();
		assertEquals(all, memory.known());
		PlaceMemory next = open();
		next.tell(places -> places.all(new Here(OVERWORLD, new Pos(0, 64, 0), 0)));
		assertEquals(all, next.known());
		assertEquals(List.of("wayfarer", "wayfarer/places.json"), in(world));
	}

	@Test
	void aPersonCanReadTheFile() throws Exception {
		memory.change(places -> places.with(CHEST).with(PORTAL));
		told();
		assertEquals("""
			{
			  "places": [
			    {
			      "block": "chest",
			      "dimension": "minecraft:overworld",
			      "pos": "1,64,-5",
			      "other_half": "2,64,-5",
			      "free": 50,
			      "items": {
			        "cobblestone": 80,
			        "torch": 3
			      },
			      "used": 100
			    },
			    {
			      "block": "nether_portal",
			      "dimension": "minecraft:overworld",
			      "pos": "9,64,0",
			      "leads_to": "minecraft:the_nether",
			      "came_out": "1,70,0",
			      "used": 400
			    }
			  ]
			}""", Files.readString(file));
	}

	@Test
	void whoeverOrdersAChangeDoesNotWaitForIt() throws Exception {
		told();
		CountDownLatch slow = new CountDownLatch(1);
		memory.change(places -> {
			try {
				slow.await();
			} catch (InterruptedException e) {
				throw new IllegalStateException(e);
			}
			return places.with(CHEST);
		});
		memory.change(places -> places.with(BED));
		assertEquals(UsedPlaces.NONE, memory.known());
		slow.countDown();
		told();
		assertEquals(new UsedPlaces(List.of(CHEST, BED)), memory.known());
	}

	@Test
	void manyChangesAreAllMadeOneAfterTheOther() throws Exception {
		for (int i = 0; i < 100; i++) {
			UsedPlace furnace = UsedPlace.station("furnace", new BlockPlace(OVERWORLD, i, 64, 0), i);
			memory.change(places -> places.with(furnace));
		}
		told();
		assertEquals(100, memory.known().places().size());
	}

	@Test
	void whatComesAfterAChangeThatFailsIsDoneAllTheSame() throws Exception {
		memory.change(_ -> {
			throw new IllegalStateException("for the test");
		});
		memory.change(places -> places.with(CHEST));
		told();
		assertEquals(new UsedPlaces(List.of(CHEST)), memory.known());
	}

	@Test
	void aDamagedFileIsToldAndLeftAlone() throws Exception {
		String place = "\"block\": \"chest\", \"dimension\": \"minecraft:overworld\"";
		assertDamaged("", "it has no names with texts");
		assertDamaged("{\"places\": [", "it is not JSON");
		assertDamaged("{}", "it has no places");
		assertDamaged("{\"chests\": []}", "it has no places");
		assertDamaged("{\"places\": [], \"more\": 1}", "it has something other than places");
		assertDamaged("{\"places\": {}}", "it has a value of another kind");
		assertDamaged(one("\"block\": \"chest\""), "it has a place without block or dimension");
		assertDamaged(one("\"dimension\": \"minecraft:overworld\""), "it has a place without block or dimension");
		assertDamaged(one("\"block\": 7"), "it has a value of another kind");
		assertDamaged(one("\"block\": \"a chest\\nevents\""), "it has an id that is not written like one");
		assertDamaged(one(place + ", \"color\": \"red\""), "it has a place with something that no place has");
		assertDamaged(one(place + ", \"pos\": \"1,2\""), "it has a position that is not written like one");
		assertDamaged(one(place + ", \"pos\": \"999999999,2,3\""), "it has a position that is not written like one");
		assertDamaged(one(place + ", \"spawn\": \"yes\""), "it has a value of another kind");
		assertDamaged(one(place + ", \"free\": \"many\""), "it has a value of another kind");
		assertDamaged(one(place + ", \"leads_to\": \"minecraft:the_nether\""), "it has a portal with only one of leads_to and came_out");
		assertDamaged(one(place + ", \"came_out\": \"1,2,3\""), "it has a portal with only one of leads_to and came_out");
		assertDamaged(one(place + ", \"items\": {\"dirt\": 0}"), "it has a wrong number of items");
		assertDamaged(one(place + ", \"items\": {\"some dirt\": 1}"), "it has a wrong number of items");
		assertDamaged(" ".repeat((4 << 20) + 1), "it is too large");
	}

	@Test
	void theNextPlaceReplacesADamagedFileThatIsKept() throws Exception {
		write("{");
		memory.change(places -> places.without(OVERWORLD, new Pos(1, 2, 3)));
		assertTrue(told().startsWith("ERR NOT_READ"));
		assertEquals(List.of("wayfarer", "wayfarer/places.json"), in(world));
		memory.change(places -> places.with(CHEST));
		assertTrue(told().startsWith("OK n=1\n- chest pos=1,64,-5 "));
		assertEquals(List.of("wayfarer", "wayfarer/places-damaged-1.json", "wayfarer/places.json"), in(world));
		assertEquals("{", Files.readString(file.resolveSibling("places-damaged-1.json")));
	}

	@Test
	void whenItCannotBeReadTheAnswerSaysSo() throws Exception {
		Files.createDirectories(file.resolve("something"));
		String reply = told();
		assertTrue(reply.startsWith("ERR NOT_READ | the file with the used places cannot be read ("), reply);
		assertFalse(reply.contains(world.toString()), reply);
	}

	@Test
	void whenTheWorldIsDeletedNothingIsWritten() throws Exception {
		told();
		Files.delete(world);
		memory.change(places -> places.with(CHEST));
		assertEquals("OK n=0", told());
		assertFalse(Files.exists(world));
		Files.createDirectory(world);
	}

	@Test
	void asManyPlacesAsAllowedCanBeReadAgain() throws Exception {
		List<ItemList.Item> slots = Stream.iterate(0, i -> i + 1).limit(54).map(i -> new ItemList.Item("i".repeat(78) + (10 + i), 64, null)).toList();
		memory.change(places -> {
			UsedPlaces full = places;
			for (int i = 0; i < UsedPlaces.MAX; i++) {
				full = full.with(UsedPlace.chest("waxed_oxidized_copper_chest", new BlockPlace(OVERWORLD, -20_000_000 + 2 * i, -64, -20_000_000),
					new Pos(-20_000_001 + 2 * i, -64, -20_000_000), Contents.of(0, slots), 1_000_000_000L + i));
			}
			return full;
		});
		assertTrue(told().startsWith("OK n=" + UsedPlaces.MAX + " left_out="));
	}

	private PlaceMemory open() {
		return new PlaceMemory(WorldFolder.ofSave(world), disk);
	}

	private String told() throws Exception {
		return memory.tell(places -> places.all(new Here(OVERWORLD, new Pos(0, 64, 0), 0))).text();
	}

	private static String one(String place) {
		return "{\"places\": [{" + place + "}]}";
	}

	private void write(String text) throws Exception {
		Files.createDirectories(file.getParent());
		Files.writeString(file, text);
	}

	private void assertDamaged(String text, String why) throws Exception {
		write(text);
		assertEquals("ERR NOT_READ | the file with the used places is damaged: " + why
			+ " | hint=go on without it: it begins anew with the next place that you use, and a copy of it is kept", told());
		assertEquals(text, Files.readString(file));
	}

	private static List<String> in(Path folder) throws Exception {
		try (Stream<Path> files = Files.walk(folder)) {
			return files.filter(path -> !path.equals(folder)).map(path -> folder.relativize(path).toString()).sorted().toList();
		}
	}
}
