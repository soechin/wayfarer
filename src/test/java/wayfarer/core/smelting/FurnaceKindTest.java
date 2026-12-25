package wayfarer.core.smelting;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static wayfarer.core.smelting.FurnaceKind.BLAST_FURNACE;
import static wayfarer.core.smelting.FurnaceKind.FURNACE;
import static wayfarer.core.smelting.FurnaceKind.SMOKER;

class FurnaceKindTest {
	@Test
	void aKindIsFoundByItsBlock() {
		assertEquals(FURNACE, FurnaceKind.of("furnace"));
		assertEquals(BLAST_FURNACE, FurnaceKind.of("blast_furnace"));
		assertEquals(SMOKER, FurnaceKind.of("smoker"));
		assertNull(FurnaceKind.of("campfire"));
		assertEquals("blast_furnace", BLAST_FURNACE.id());
	}

	@Test
	void anItemTakesTenSecondsInAFurnaceAndFiveInTheOthers() {
		assertEquals(200, FURNACE.itemTicks());
		assertEquals(100, BLAST_FURNACE.itemTicks());
		assertEquals(100, SMOKER.itemTicks());
	}

	@Test
	void whatAKindTakesIsNotRefused() {
		assertNull(SMOKER.refusal("beef", Set.of(FURNACE, SMOKER)));
	}

	@Test
	void whatOnlyAnotherKindTakesIsRefusedWithThatKind() {
		assertEquals("ERR NO_RECIPE | a blast_furnace does not smelt beef, but a furnace or a smoker does"
			+ " | hint=name the position of one that does, or place one with place_block", BLAST_FURNACE.refusal("beef", Set.of(SMOKER, FURNACE)).text());
		assertEquals("ERR NO_RECIPE | a smoker does not smelt oak_log, but a furnace does"
			+ " | hint=name the position of one that does, or place one with place_block", SMOKER.refusal("oak_log", Set.of(FURNACE)).text());
	}

	@Test
	void whatNoKindTakesIsRefusedAsWell() {
		assertEquals("ERR NO_RECIPE | a furnace does not smelt dirt | hint=name what goes in, such as raw_iron to get iron_ingot;"
			+ " to make something without a furnace, call craft", FURNACE.refusal("dirt", Set.of()).text());
	}
}
