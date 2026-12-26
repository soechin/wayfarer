package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The player reaches 3 blocks far. */
class HitBackTest {
	private static final double REACH = 3;

	@Test
	void waitsForWhatIsTooFarAway() {
		assertEquals(HitBack.NONE, HitBack.move(6, 4.5, REACH, false));
		assertEquals(HitBack.NONE, HitBack.move(4.5, 3, REACH, false), "just out of reach in the next tick");
	}

	@Test
	void aimsATickBeforeItIsInReach() {
		assertEquals(HitBack.AIM, HitBack.move(4, 2.5, REACH, false));
		assertEquals(HitBack.AIM, HitBack.move(3, 1.5, REACH, true), "not in reach yet");
	}

	@Test
	void hitsAsSoonAsItIsInReach() {
		assertEquals(HitBack.HIT, HitBack.move(2.5, 1, REACH, true));
	}

	@Test
	void aimsFirstAtWhatIsInReachAllAtOnce() {
		assertEquals(HitBack.AIM, HitBack.move(2.5, 1, REACH, false));
	}

	@Test
	void hitsAtOnceWhenItIsThereInTheNextTick() {
		assertEquals(HitBack.HIT, HitBack.move(1, 0, REACH, false));
	}

	@Test
	void leavesAloneWhatFliesAway() {
		assertEquals(HitBack.NONE, HitBack.move(1, 2, REACH, true));
	}
}
