package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Foe;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The numbers of the mobs are those of vanilla on normal difficulty, for a player without armor. */
class FightOddsTest {
	private static final Foe ZOMBIE = new Foe(6, 3, 0.23, 0, true, false, false);
	private static final Foe ZOMBIE_ON_STAIRS = new Foe(6, 3, 0.23, 0, false, false, false);
	private static final Foe ANGRY_ENDERMAN = new Foe(11, 7, 0.45, 0, true, false, false);
	private static final Foe HOGLIN = new Foe(11, 6, 0.3, 0.6, true, false, false);

	@Test
	void whatIsPushedAwayCostsNothing() {
		assertLoss(0, ZOMBIE);
		// The fastest one that never got to the player when it was measured, a vindicator.
		assertLoss(0, new Foe(7, 14, 0.35, 0, true, false, false));
	}

	@Test
	void aLittleResistanceDoesNotMatter() {
		assertLoss(0, new Foe(6, 3, 0.23, 0.05, true, false, false));
	}

	@Test
	void whatIsTooFastHitsNowAndThen() {
		assertLoss(11 * 10 / 40.0 * 7, ANGRY_ENDERMAN);
	}

	@Test
	void whatIsHardlyPushedHitsAllTheTime() {
		assertLoss(11 * 10 / 20.0 * 6, HOGLIN);
	}

	@Test
	void withoutRoomNothingIsPushedAway() {
		assertLoss(6 * 10 / 20.0 * 3, ZOMBIE_ON_STAIRS);
	}

	@Test
	void whereThereIsRoomTheyAllHitAtOnce() {
		assertLoss((11 + 22) * 10 / 20.0 * 6, HOGLIN, HOGLIN);
	}

	@Test
	void whereThereIsNoRoomTheyComeOneAfterTheOther() {
		assertLoss(2 * 6 * 10 / 20.0 * 3, ZOMBIE_ON_STAIRS, ZOMBIE_ON_STAIRS);
	}

	@Test
	void onlySoManyAreKeptOff() {
		assertEquals(0, FightOdds.loss(Collections.nCopies(FightOdds.HELD_AT_ONCE, ZOMBIE)));
		assertEquals(2 * 3, FightOdds.loss(Collections.nCopies(FightOdds.HELD_AT_ONCE + 2, ZOMBIE)));
	}

	@Test
	void aCreeperExplodesUnlessTheFirstHitKillsIt() {
		assertLoss(7.6, new Foe(6, 7.6, 0.25, 0, true, true, false));
		assertLoss(0, new Foe(1, 7.6, 0.25, 0, true, true, false));
	}

	@Test
	void aShieldStopsMostOfWhatCannotBeKeptOff() {
		assertLoss(11 * 10 / 60.0 * 6, new Foe(11, 6, 0.3, 0.6, true, false, true));
		assertLoss(11 * 10 / 60.0 * 7, new Foe(11, 7, 0.45, 0, true, false, true));
		assertLoss(6 * 10 / 60.0 * 3, new Foe(6, 3, 0.23, 0, false, false, true));
	}

	@Test
	void aShieldStopsAnExplosion() {
		assertLoss(0, new Foe(6, 7.6, 0.25, 0, true, true, true));
	}

	@Test
	void whatIsKeptOffDoesNotHitTheShieldEither() {
		assertLoss(0, new Foe(6, 3, 0.23, 0, true, false, true));
	}

	@Test
	void anExplosionIsWorseWithAWallBehindTheCreeper() {
		assertEquals(7.6, FightOdds.blast(3, true), 0.05);
		assertEquals(14.7, FightOdds.blast(3, false), 0.05);
	}

	@Test
	void farEnoughAwayAnExplosionDoesNextToNothing() {
		assertEquals(1, FightOdds.blast(2, true));
	}

	@Test
	void whatCostsAllTheHealthIsNotSurvived() {
		double loss = FightOdds.loss(List.of(HOGLIN));
		assertTrue(FightOdds.survives(List.of(HOGLIN), loss + 0.1));
		assertFalse(FightOdds.survives(List.of(HOGLIN), loss));
	}

	@Test
	void aFightThatThePlayerSurvivesIsNotRefused() {
		assertNull(FightOdds.refusal("enderman", "stone_sword", List.of(ANGRY_ENDERMAN), 20));
	}

	@Test
	void aFightThatWouldKillThePlayerIsRefused() {
		assertEquals("ERR NOT_ALLOWED | fighting the hoglin with stone_sword would cost you about 33 health, and you have 20"
			+ " | hint=get away, or call again with anyway=true", FightOdds.refusal("hoglin", "stone_sword", List.of(HOGLIN), 19.5).text());
	}

	@Test
	void namesTheBareHandAndHowManyOthersThereAre() {
		assertEquals("ERR NOT_ALLOWED | fighting the hoglin and the 2 other mobs that are after you with your bare hand would cost you about 33 health,"
			+ " and you have 20 | hint=get away, or call again with anyway=true",
			FightOdds.refusal("hoglin", "none", List.of(HOGLIN, ZOMBIE, ZOMBIE), 20).text());
	}

	private static void assertLoss(double expected, Foe... foes) {
		assertEquals(expected, FightOdds.loss(List.of(foes)), 0.001);
	}
}
