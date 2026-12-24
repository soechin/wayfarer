package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The numbers of the mobs are those of vanilla on normal difficulty, for a player without armor. */
class FightOddsTest {
	private static final Foe ZOMBIE = new Foe(6, 3, 0.23, 0, true, 1.25, Attack.HITS, false);
	private static final Foe ZOMBIE_ON_STAIRS = new Foe(6, 3, 0.23, 0, false, 1.25, Attack.HITS, false);
	private static final Foe ANGRY_ENDERMAN = new Foe(11, 7, 0.45, 0, true, 1.25, Attack.HITS, false);
	/** What pushes it does not lift it, so it is back before the next hit. */
	private static final Foe ENDERMAN_BELOW_A_CEILING = new Foe(11, 7, 0.45, 0, true, 0.1, Attack.HITS, false);
	private static final Foe HOGLIN = new Foe(11, 6, 0.3, 0.6, true, 1.25, Attack.HITS, false);
	private static final Foe SKELETON = new Foe(6, 4, 0.25, 0, true, 1.25, Attack.SHOOTS, false);

	@Test
	void whatIsPushedAwayCostsNothing() {
		assertLoss(0, ZOMBIE);
		// The fastest one that never got to the player when it was measured, a vindicator.
		assertLoss(0, new Foe(7, 14, 0.35, 0, true, 1.25, Attack.HITS, false));
	}

	@Test
	void aLittleResistanceDoesNotMatter() {
		assertLoss(0, new Foe(6, 3, 0.23, 0.05, true, 1.25, Attack.HITS, false));
	}

	/** The player goes back meanwhile. */
	@Test
	void whatIsFastOrHardlyPushedIsKeptOffAsWell() {
		assertLoss(0, ANGRY_ENDERMAN);
		assertLoss(0, HOGLIN);
	}

	@Test
	void whatIsBackBeforeTheNextHitHitsAllTheTime() {
		assertLoss(11 * 10 / 20.0 * 7, ENDERMAN_BELOW_A_CEILING);
	}

	@Test
	void withoutRoomItHitsAllTheTime() {
		assertLoss(6 * 10 / 20.0 * 3, ZOMBIE_ON_STAIRS);
	}

	@Test
	void whereThereIsRoomTheyAllHitAtOnce() {
		assertLoss((11 + 22) * 10 / 20.0 * 7, ENDERMAN_BELOW_A_CEILING, ENDERMAN_BELOW_A_CEILING);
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
	void archersHitOnceEachAndOnceMore() {
		assertLoss(2 * 4, SKELETON);
		assertLoss(4 * 4, SKELETON, SKELETON, SKELETON);
		assertLoss(2 * 4, SKELETON, ZOMBIE);
	}

	@Test
	void aCreeperExplodesOnlyWhereThereIsNoRoomAndNotWhenTheFirstHitKillsIt() {
		assertLoss(14.7, new Foe(6, 14.7, 0.25, 0, false, 1.25, Attack.EXPLODES, false));
		assertLoss(0, new Foe(6, 7.6, 0.25, 0, true, 1.25, Attack.EXPLODES, false));
		assertLoss(0, new Foe(1, 14.7, 0.25, 0, false, 1.25, Attack.EXPLODES, false));
	}

	@Test
	void aShieldStopsAnExplosionAndMostHitsWhereThereIsNoRoom() {
		assertLoss(0, new Foe(6, 14.7, 0.25, 0, false, 1.25, Attack.EXPLODES, true));
		assertLoss(6 * 10 / 60.0 * 3, new Foe(6, 3, 0.23, 0, false, 1.25, Attack.HITS, true));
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
	void thePlayerNeedsOneHitMoreThanTheFightCosts() {
		assertTrue(FightOdds.survives(List.of(ZOMBIE_ON_STAIRS), 9 + 3 + 0.1));
		assertFalse(FightOdds.survives(List.of(ZOMBIE_ON_STAIRS), 9 + 3));
		assertFalse(FightOdds.survives(List.of(ZOMBIE), 3), "although it costs nothing as a rule");
		assertTrue(FightOdds.survives(List.of(), 1));
	}

	@Test
	void thePlayerGetsAwayFromWhatIsSlower() {
		assertTrue(FightOdds.canGetAway(List.of(ZOMBIE, HOGLIN), 0.1, true));
		assertFalse(FightOdds.canGetAway(List.of(ZOMBIE, ANGRY_ENDERMAN), 0.1, true));
		assertFalse(FightOdds.canGetAway(List.of(ZOMBIE, SKELETON), 0.1, true), "arrows are faster");
	}

	/** A hoglin walks 3.9 blocks a second and a player 4.3, or 5.6 when they sprint. */
	@Test
	void aHungryPlayerGetsAwayFromFewer() {
		assertFalse(FightOdds.canGetAway(List.of(HOGLIN), 0.1, false));
		assertTrue(FightOdds.canGetAway(List.of(ZOMBIE), 0.1, false));
	}

	@Test
	void aFightThatThePlayerSurvivesIsNotRefused() {
		assertNull(FightOdds.refusal("enderman", "stone_sword", List.of(ANGRY_ENDERMAN), 20));
	}

	@Test
	void aFightThatCouldKillThePlayerIsRefused() {
		assertEquals("ERR NOT_ALLOWED | fighting the zombie with stone_sword could cost you 12 health, and you have 12"
			+ " | hint=get away, or call again with anyway=true", FightOdds.refusal("zombie", "stone_sword", List.of(ZOMBIE_ON_STAIRS), 11.5).text());
	}

	@Test
	void namesTheBareHandAndHowManyOthersThereAre() {
		assertEquals("ERR NOT_ALLOWED | fighting the zombie and the 2 other mobs that are after you with your bare hand could cost you 21 health,"
			+ " and you have 12 | hint=get away, or call again with anyway=true",
			FightOdds.refusal("zombie", "none", List.of(ZOMBIE_ON_STAIRS, ZOMBIE_ON_STAIRS, ZOMBIE), 12).text());
	}

	private static void assertLoss(double expected, Foe... foes) {
		assertEquals(expected, FightOdds.loss(List.of(foes)), 0.001);
	}
}
