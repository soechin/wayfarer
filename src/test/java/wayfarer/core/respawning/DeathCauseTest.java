package wayfarer.core.respawning;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DeathCauseTest {
	private static String of(String key) {
		return DeathCause.told(key, null).of();
	}

	@Test
	void theKeyOfTheMessageIsShortened() {
		assertEquals("lava", of("death.attack.lava"));
		assertEquals("mob", of("death.attack.mob"));
		assertEquals("player", of("death.attack.player"));
	}

	@Test
	void itIsWrittenLikeAnId() {
		assertEquals("out_of_world", of("death.attack.outOfWorld"));
		assertEquals("sonic_boom", of("death.attack.sonic_boom"));
	}

	@Test
	void itIsTheSameWhoeverWasInvolvedAndWithWhatever() {
		assertEquals("lava", of("death.attack.lava.player"));
		assertEquals("arrow", of("death.attack.arrow.item"));
		assertEquals("player", of("death.attack.player.item"));
		assertEquals("explosion", of("death.attack.explosion.player.item"));
		assertEquals("bad_respawn_point", of("death.attack.badRespawnPoint.message"));
	}

	@Test
	void everyFallIsAFall() {
		assertEquals("fall", of("death.attack.fall"));
		assertEquals("fall", of("death.fell.accident.ladder"));
		assertEquals("fall", of("death.fell.finish.item"));
	}

	@Test
	void anotherMessageDoesNotSayWhatItWas() {
		assertNull(of(null));
		assertNull(of("chat.type.text"));
		assertNull(of("death.attack.two words"));
	}

	@Test
	void whatThePlayerCarriedLiesWhereTheyDied() {
		String lies = "call get_status to see what you still have; the rest of what you carried lies at died_pos= in the dimension died_dim=, and disappears after 5 minutes,"
			+ " which pass only while a player is near: go there with goto, first through a portal with enter_portal when you are in another dimension";
		assertEquals(lies, new DeathCause("mob", "zombie").next("died_pos", "died_dim"));
		assertEquals(lies, new DeathCause(null, null).next("died_pos", "died_dim"), "when the server does not say what it was");
	}

	@Test
	void inLavaAndOutOfTheWorldItIsGone() {
		String gone = "call get_status to see what you still have; the rest of what you carried is gone";
		assertEquals(gone, new DeathCause("lava", null).next("died_pos", "died_dim"));
		assertEquals(gone, new DeathCause("out_of_world", null).next("died_pos", "died_dim"));
	}

	@Test
	void theKillerIsKept() {
		assertEquals(new DeathCause("mob", "zombie"), DeathCause.told("death.attack.mob", "zombie"));
	}
}
