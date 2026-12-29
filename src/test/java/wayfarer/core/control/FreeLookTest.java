package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FreeLookTest {
	private final FreeLook look = new FreeLook();

	@Test
	void withoutTheMouseTheCameraLooksWhereThePlayerDoes() {
		assertFalse(look.isFree());
		assertFalse(look.tick(true));
		assertFalse(look.isFree());
	}

	@Test
	void duringAnActionItStaysAWhileAfterTheMouseHasMoved() {
		look.turned(90, 10, true);
		assertTrue(look.isFree(), "at once");
		pass(FreeLook.STAYS - 1);
		assertTrue(look.isFree());
		assertEquals(90, look.yaw());
		assertEquals(10, look.pitch());
		assertFalse(look.tick(true), "the player goes on facing what the action needs");
		assertFalse(look.isFree());
	}

	@Test
	void everyMovementCountsFromItsOwnTick() {
		look.turned(90, 10, true);
		pass(FreeLook.STAYS - 1);
		look.turned(120, 0, true);
		pass(FreeLook.STAYS - 1);
		assertTrue(look.isFree());
		assertEquals(120, look.yaw());
	}

	@Test
	void whenTheActionEndsThePlayerTurnsToWhereTheCameraLooks() {
		look.turned(90, 10, true);
		pass(5);
		assertTrue(look.tick(false));
		assertFalse(look.isFree());
		assertFalse(look.tick(false), "only once: after that the mouse turns the player");
	}

	@Test
	void anActionThatBeginsMeanwhileDoesNotTakeTheCameraAway() {
		look.turned(90, 10, false);
		assertFalse(look.isFree(), "the player has turned with it");
		assertFalse(look.tick(false));
		assertFalse(look.isFree());
		assertFalse(look.tick(true));
		assertTrue(look.isFree());
	}

	@Test
	void oneThatBeginsLongAfterwardsDoes() {
		look.turned(90, 10, false);
		for (int i = 0; i < FreeLook.STAYS; i++) look.tick(false);
		look.tick(true);
		assertFalse(look.isFree());
	}

	private void pass(int ticks) {
		for (int i = 0; i < ticks; i++) assertFalse(look.tick(true));
	}
}
