package wayfarer.core.repairing;

import org.junit.jupiter.api.Test;
import wayfarer.core.repairing.Mending.Worn;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MendingTest {
	private final Mending<String> mending = new Mending<>();

	@Test
	void nothingComesWithoutExperience() {
		assertFalse(mending.comes(List.of(), false));
	}

	@Test
	void itWaitsAMomentForMore() {
		assertTrue(mending.comes(List.of("orb"), false));
		for (int tick = 1; tick < Mending.LINGERS; tick++) assertTrue(mending.comes(List.of(), false), "after " + tick + " ticks");
		assertFalse(mending.comes(List.of(), false));
		assertFalse(mending.comes(List.of(), false));
	}

	@Test
	void whatThePlayerDoesCanBringItUnseen() {
		for (int tick = 0; tick < 2 * Mending.PATIENCE; tick++) assertTrue(mending.comes(List.of(), true));
		assertTrue(mending.comes(List.of(), false));
	}

	@Test
	void whatDoesNotGetToThePlayerCountsNoMore() {
		for (int tick = 0; tick < Mending.PATIENCE + Mending.LINGERS - 1; tick++) assertTrue(mending.comes(List.of("behind a wall"), false), "after " + tick + " ticks");
		assertFalse(mending.comes(List.of("behind a wall"), false));
		assertTrue(mending.comes(List.of("behind a wall", "another one"), false));
	}

	@Test
	void whatComesBackCountsAgain() {
		for (int tick = 0; tick < Mending.PATIENCE + Mending.LINGERS; tick++) mending.comes(List.of("orb"), false);
		assertFalse(mending.comes(List.of(), false));
		assertTrue(mending.comes(List.of("orb"), false));
	}

	@Test
	void theOneThatHasLostTheLargestPartComesFirst() {
		Worn pickaxe = new Worn(3, 300, 1561);
		Worn sword = new Worn(7, 200, 250);
		assertEquals(Optional.of(sword), Mending.mostWorn(List.of(pickaxe, sword, new Worn(9, 200, 250))));
		assertEquals(Optional.empty(), Mending.mostWorn(List.of()));
	}

	@Test
	void anotherSlotHasToBeFreeForTheWayBack() {
		assertFalse(Mending.hasWayBack(1));
		assertTrue(Mending.hasWayBack(2));
	}
}
