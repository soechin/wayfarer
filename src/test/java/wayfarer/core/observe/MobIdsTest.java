package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.MobIds.Asked;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MobIdsTest {
	@Test
	void mobsAreFine() {
		assertNull(MobIds.refusal(List.of(new Asked("slime", true), new Asked("cow", true))));
	}

	@Test
	void noneIsRefused() {
		assertRefused("no mob is named | hint=give ids such as slime,enderman", List.of());
	}

	@Test
	void tooManyAreRefused() {
		assertRefused("these are 9 kinds of mobs | hint=name at most 8 in one call, and the others in the next", Collections.nCopies(KindIds.MAX + 1, new Asked("slime", true)));
	}

	@Test
	void whatIsNoMobIsNamed() {
		assertRefused("there is no mob slimes, player | hint=write the id of a mob, such as zombie or villager; for another player, call get_surroundings, which lists them under players",
			List.of(new Asked("slimes", false), new Asked("cow", true), new Asked("player", false)));
	}

	private static void assertRefused(String why, List<Asked> asked) {
		assertEquals("ERR INVALID_ARGUMENT | " + why, MobIds.refusal(asked).text());
	}
}
