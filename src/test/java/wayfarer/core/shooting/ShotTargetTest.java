package wayfarer.core.shooting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShotTargetTest {
	private static final String GIVE = " | hint=give entity=end_crystal, or x, y and z of a block";

	@Test
	void takesACrystalOrABlock() {
		assertNull(new ShotTarget("end_crystal", null, null, null).refusal());
		assertNull(new ShotTarget("minecraft:end_crystal", null, null, null).refusal());
		assertTrue(new ShotTarget("end_crystal", null, null, null).isCrystal());
		assertNull(new ShotTarget(null, 1, 2, 3).refusal());
		assertFalse(new ShotTarget(null, 1, 2, 3).isCrystal());
	}

	@Test
	void sendsTheAiToAttackForAMob() {
		assertEquals("ERR INVALID_ARGUMENT | shoot is for end_crystal and for blocks, and not for ghast | hint=call attack with entity=ghast: it goes to the mob, and "
			+ "shoots with your bow when there is no way to it", text(new ShotTarget("ghast", null, null, null)));
	}

	@Test
	void saysWhatIsMissingOrTooMuch() {
		assertEquals("ERR INVALID_ARGUMENT | nothing is named to shoot at" + GIVE, text(new ShotTarget(null, null, null, null)));
		for (ShotTarget part : new ShotTarget[] {new ShotTarget(null, 1, null, null), new ShotTarget(null, 1, 2, null), new ShotTarget(null, null, 2, 3)}) {
			assertEquals("ERR INVALID_ARGUMENT | the position is incomplete" + GIVE, text(part));
		}
		for (ShotTarget both : new ShotTarget[] {new ShotTarget("end_crystal", 1, 2, 3), new ShotTarget("end_crystal", null, 2, null),
			new ShotTarget("end_crystal", null, null, 3)}) {
			assertEquals("ERR INVALID_ARGUMENT | both an entity and a position are named" + GIVE, text(both));
		}
	}

	private static String text(ShotTarget target) {
		return target.refusal().text();
	}
}
