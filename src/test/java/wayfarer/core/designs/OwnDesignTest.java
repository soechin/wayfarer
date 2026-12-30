package wayfarer.core.designs;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OwnDesignTest {
	private static final String HUT = "# A hut\n# build 1\nstone at=0..2,0,0..2\n# build 2\noak_door[facing=east] at=1,1,1";

	@Test
	void aNameHasSmallLettersDigitsAndTheEnding() {
		for (String name : List.of("a.txt", "small_house.txt", "2.txt", "a".repeat(32) + ".txt")) assertNull(OwnDesign.nameRefusal(name), name);
	}

	@Test
	void anyOtherNameIsRefused() {
		for (String name : List.of("house", "house.TXT", "House.txt", ".txt", "a".repeat(33) + ".txt", "small house.txt", "a.b.txt", "../house.txt", "school/gate.txt", "/etc/x.txt",
			"房子.txt", "house.txt\n", "house.txt.tmp")) {
			assertEquals("ERR INVALID_ARGUMENT | the name of a design that you write has 1 to 32 small letters from a to z, digits and _, and then .txt | hint=write one such as small_house.txt",
				OwnDesign.nameRefusal(name).text(), name);
		}
	}

	@Test
	void theReplySaysHowLargeItIs() throws Exception {
		String hint = " hint=\"to build it, call build_design with this design; its x, y and z are added to each position\"";
		assertEquals("OK design=\"hut.txt\" parts=2 blocks=10 at=0..2,0..2,0..2" + hint, OwnDesign.read("hut.txt", HUT).written(false).text());
		assertEquals("OK design=\"hut.txt\" parts=2 blocks=10 at=0..2,0..2,0..2 replaced=true" + hint, OwnDesign.read("hut.txt", HUT).written(true).text());
	}

	@Test
	void anotherOneWithThisNameStays() throws Exception {
		assertEquals("ERR INVALID_ARGUMENT | there is a saved design \"hut.txt\" already | hint=give another name; or, when that one is not needed any more, give"
			+ " replace=true to write this one in its place",
			OwnDesign.read("hut.txt", HUT).taken().text());
	}

	@Test
	void aDesignIsWrittenOrDeletedAndNotBoth() {
		assertNull(OwnDesign.arguments(true, false, false));
		assertNull(OwnDesign.arguments(true, true, false));
		assertNull(OwnDesign.arguments(false, false, true));
		String both = "ERR INVALID_ARGUMENT | remove=true deletes a design, and blocks and replace are for writing one"
			+ " | hint=call write_design with only design and remove=true to delete it, or leave remove out";
		assertEquals(both, OwnDesign.arguments(true, false, true).text());
		assertEquals(both, OwnDesign.arguments(false, true, true).text());
	}

	@Test
	void withoutBlocksNothingIsDeletedByMistake() {
		String missing = "ERR INVALID_ARGUMENT | missing blocks | hint=give the whole design as blocks, or remove=true to delete the saved design";
		assertEquals(missing, OwnDesign.arguments(false, false, false).text());
		assertEquals(missing, OwnDesign.arguments(false, true, false).text());
	}

	@Test
	void whatCannotBeReadAgainIsRefusedWithItsLine() {
		assertRefused("line 5: glass has no at= behind it | hint=write where it goes, such as glass at=10..18,64,-5", HUT.replace("oak_door[facing=east] at=1,1,1", "glass"));
		assertRefused("line 2: this is the heading of build 2, and build 1 comes next | hint=number the headings one after the other, beginning with # build 1", HUT.replace("build 1", "build 2"));
		assertRefused("part 1 in lines 1 to 1: no block is named | hint=write one line for each kind of block, such as cobblestone at=10..18,64..69,-5..3", "# A hut");
	}

	private static void assertRefused(String expected, String text) {
		assertEquals("ERR INVALID_ARGUMENT | " + expected, assertThrows(Unreadable.class, () -> OwnDesign.read("hut.txt", text)).refusal().text());
	}
}
