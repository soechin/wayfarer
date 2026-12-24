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
	void theKillerIsKept() {
		assertEquals(new DeathCause("mob", "zombie"), DeathCause.told("death.attack.mob", "zombie"));
	}
}
