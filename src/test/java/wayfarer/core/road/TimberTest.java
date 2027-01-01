package wayfarer.core.road;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimberTest {
	@Test
	void logsAreOfTreesWhenLeavesGrowOnThemAndNothingBuiltTouchesThem() {
		assertNull(new Timber(true, null).doubt("it"));
		assertEquals("no leaves grow on it, so it may be a part of a building", new Timber(false, null).doubt("it"));
		assertEquals("no leaves grow on it, so it may be a part of a building", new Timber(false, "glass at 1,2,3").doubt("it"));
		assertEquals("glass at 1,2,3 touches this oak_log or a log connected with it, so it may be a part of a building", new Timber(true, "glass at 1,2,3").doubt("this oak_log"));
	}

	@Test
	void whatTheWorldMakesAndWhatNobodyBumpsIntoIsNoSignOfABuilding() {
		for (String built : List.of("oak_planks", "stripped_oak_log", "cobblestone", "glass", "oak_door")) assertTrue(Timber.mayBeBuilt(built, true), built);
		for (String grown : List.of("dirt", "oak_leaves", "mangrove_roots", "shelf_mushroom", "bee_nest", "cocoa", "creaking_heart", "lily_pad")) assertFalse(Timber.mayBeBuilt(grown, true), grown);
		for (String thin : List.of("torch", "seagrass", "air")) assertFalse(Timber.mayBeBuilt(thin, false), thin);
	}
}
