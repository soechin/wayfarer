package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.FightOdds.Hurl;
import wayfarer.core.attacking.FightOdds.Strikes;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static wayfarer.core.attacking.Fights.foe;

/** The numbers of the mobs are those of vanilla on normal difficulty, for a player without armor. */
class FightOddsTest {
	private static final Foe ZOMBIE = foe(6, 3, 0.23, 0, true, 1.25, Attack.HITS, false);
	private static final Foe ZOMBIE_ON_STAIRS = foe(6, 3, 0.23, 0, false, 1.25, Attack.HITS, false);
	private static final Foe ANGRY_ENDERMAN = foe(11, 7, 0.45, 0, true, 1.25, Attack.HITS, false);
	/** What pushes it does not lift it, so it is back before the next hit. */
	private static final Foe ENDERMAN_BELOW_A_CEILING = foe(11, 7, 0.45, 0, true, 0.1, Attack.HITS, false);
	private static final Foe HOGLIN = foe(11, 6, 0.3, 0.6, true, 1.25, Attack.HITS, false);
	private static final Foe SKELETON = foe(6, 4, 0.25, 0, true, 1.25, Attack.SHOOTS, false);
	/** Measured, see {@code Melee.EARLY}: how likely a mob strikes too early while the shield is down, which is 3 ticks of the 14 in which it may. */
	private static final double EARLY = 3 * 33 / 195.0 / 14;

	@Test
	void whatIsPushedAwayCostsNothing() {
		assertLoss(0, ZOMBIE);
		// The fastest one that never got to the player when it was measured, a vindicator.
		assertLoss(0, foe(7, 14, 0.35, 0, true, 1.25, Attack.HITS, false));
	}

	@Test
	void aLittleResistanceDoesNotMatter() {
		assertLoss(0, foe(6, 3, 0.23, 0.05, true, 1.25, Attack.HITS, false));
	}

	/** The player goes back meanwhile. */
	@Test
	void whatIsFastOrHardlyPushedIsKeptOffAsWell() {
		assertLoss(0, ANGRY_ENDERMAN);
		assertLoss(0, HOGLIN);
	}

	/** As fast as the one that is kept off, but it reaches farther, as with a spear or on something wide. */
	@Test
	void whatIsFastAndReachesFarIsNotKeptOff() {
		assertLoss(11 * 10 / 20.0 * 7, new Foe(11, 0.45, 0, true, 1.25, new Strikes(Attack.HITS, 2.25, _ -> 7, 20, false, Hurl.AS_USUAL)));
	}

	@Test
	void aChargeCostsMoreWithEachWholeBlockASecond() {
		assertEquals(3 + 3, FightOdds.charge(3, 0.2, 0.95, 0.92));
		assertEquals(3 + 4, FightOdds.charge(3, 0.22, 0.95, 0.92));
		assertEquals(0, FightOdds.charge(3, 0.04, 0.95, 0.92), "too slow to do anything");
	}

	/** It is reckoned by how fast the mob comes. */
	@Test
	void aHitCostsWhatItDoesToWhoStandsStill() {
		assertEquals(3, ZOMBIE.damage());
		assertEquals(3 + 2, Fights.ZOMBIE_WITH_SPEAR.damage());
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
		// Only one hit in 10 ticks counts, so the third one does not make it worse.
		assertLoss((11 + 22 + 22) * 10 / 20.0 * 7, ENDERMAN_BELOW_A_CEILING, ENDERMAN_BELOW_A_CEILING, ENDERMAN_BELOW_A_CEILING);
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
		assertLoss(14.7, foe(6, 14.7, 0.25, 0, false, 1.25, Attack.EXPLODES, false));
		assertLoss(0, foe(6, 7.6, 0.25, 0, true, 1.25, Attack.EXPLODES, false));
		assertLoss(0, foe(1, 14.7, 0.25, 0, false, 1.25, Attack.EXPLODES, false));
	}

	@Test
	void aShieldStopsAnExplosionAndWhatOneMobDoesWhereThereIsNoRoom() {
		assertLoss(0, foe(6, 14.7, 0.25, 0, false, 1.25, Attack.EXPLODES, true));
		assertLoss(6 * 3 * EARLY, foe(6, 3, 0.23, 0, false, 1.25, Attack.HITS, true));
	}

	/** A hoglin does not strike before its time. */
	@Test
	void behindTheShieldAHitCostsOnlyWhatStrikesTooEarly() {
		assertEquals(3 * EARLY, FightOdds.worth(List.of(foe(6, 3, 0.23, 0, true, 1.25, Attack.HITS, true)))[0], 1e-9, "also when it could be kept off");
		assertEquals(0, FightOdds.worth(List.of(new Foe(6, 0.23, 0, false, 1.25, new Strikes(Attack.HITS, Melee.MOB_REACH, _ -> 3, 40, true, Hurl.AS_USUAL))))[0]);
		assertEquals(0, FightOdds.worth(List.of(foe(6, 4, 0.23, 0, false, 1.25, Attack.SHOOTS, true)))[0]);
	}

	/** As on a stairway, in iron helmet and chestplate on hard. */
	@Test
	void behindTheShieldNobodyLeavesACreeperThatTheyWouldNotSurviveWithoutIt() {
		Foe open = foe(4, 20.6, 0.25, 0, false, 1.25, Attack.EXPLODES, false);
		Foe blocked = foe(4, 20.6, 0.25, 0, false, 1.25, Attack.EXPLODES, true);
		assertTrue(FightOdds.isToLeave(List.of(open), 20, 0.1, true));
		assertFalse(FightOdds.isToLeave(List.of(blocked), 20, 0.1, true));
		assertTrue(FightOdds.survives(List.of(blocked), 1));
		assertFalse(FightOdds.survives(List.of(blocked, ZOMBIE), 3), "the zombie may still hit");
	}

	/** An archer does not come near, so it does not belong to those that are held off. */
	@Test
	void archersDoNotMakeTheOthersCostMore() {
		assertLoss(4 + 4, ZOMBIE, ZOMBIE, ZOMBIE, ZOMBIE, SKELETON);
		assertLoss(5 * 4 + 4, SKELETON, SKELETON, SKELETON, SKELETON, SKELETON);
	}

	/** Its blow does not come alone: the player hits each right after its own blow, and the others strike whenever they do. */
	@Test
	void theMoreMobsStrikeTheFewerGapsThereAreForAHit() {
		Foe slow = foe(1, 7, 0.45, 0, true, 0.1, Attack.HITS, true);
		assertLoss(7 * EARLY * (3 + 2 + 1), slow, slow, slow);
		assertLoss(7 * (FightOdds.withoutGap(4, 20) + FightOdds.withoutGap(3, 20) + EARLY * (5 + 4 + 3 + 2 + 1)), slow, slow, slow, slow, slow);
	}

	/** By the formula for points on a circle, written out for a few. */
	@Test
	void howLikelyThereIsNoGap() {
		assertEquals(0, FightOdds.withoutGap(0, 20));
		assertEquals(0, FightOdds.withoutGap(1, 20));
		assertEquals(0, FightOdds.withoutGap(2, 20), 1e-9);
		assertEquals(1 - 3 * 0.65 * 0.65 + 3 * 0.3 * 0.3, FightOdds.withoutGap(3, 20), 1e-9);
		assertEquals(1, FightOdds.withoutGap(1, 7), "it strikes again before the shield is up");
		assertTrue(FightOdds.withoutGap(5, 40) < FightOdds.withoutGap(5, 20));
	}

	/** As a slime, which hurts whoever it touches. */
	@Test
	void whatStrikesWithoutAPauseStrikesTheOneWhoHitsIt() {
		Foe slime = new Foe(6, 0.23, 0, false, 1.25, new Strikes(Attack.HITS, Melee.MOB_REACH, _ -> 4, 1, false, Hurl.AS_USUAL));
		assertLoss(6 * 4, slime);
	}

	@Test
	void whatStrikesSeldomCostsLess() {
		Foe hoglin = new Foe(11, 0.3, 0.6, false, 1.25, new Strikes(Attack.HITS, Melee.MOB_REACH, _ -> 6, 40, false, Hurl.AS_USUAL));
		assertLoss(11 * 10 / 40.0 * 6, hoglin);
	}

	@Test
	void aHitIsWorthWhatItSaves() {
		assertEquals(10 / 20.0 * 3, FightOdds.worth(List.of(ZOMBIE_ON_STAIRS))[0], 1e-9);
		assertEquals(0, FightOdds.worth(List.of(ZOMBIE))[0]);
		assertEquals(0, FightOdds.worth(List.of(foe(1, 4, 0.25, 0, true, 1.25, Attack.SHOOTS, false)))[0], "its arrows came before the player was at it");
	}

	/** Two endermen strike together, but only one of their blows counts. Each strikes once in two hits of the player. */
	@Test
	void aHitSavesWhatAllThatAreLeftDoMeanwhile() {
		Foe nearlyDead = foe(1, 7, 0.45, 0, true, 0.1, Attack.HITS, false);
		assertWorth(List.of(ENDERMAN_BELOW_A_CEILING, ENDERMAN_BELOW_A_CEILING), 7, 7 / 2.0);
		assertWorth(List.of(ENDERMAN_BELOW_A_CEILING, nearlyDead), 7, 7 / 2.0 + 11 * 7 / 2.0);
		assertWorth(List.of(nearlyDead, ENDERMAN_BELOW_A_CEILING), 7, 7 / 2.0);
	}

	@Test
	void toKillOneOfMoreThanAreKeptOffSavesABlow() {
		Foe nearlyDead = foe(1, 3, 0.23, 0, true, 1.25, Attack.HITS, false);
		assertWorth(List.of(ZOMBIE, ZOMBIE, ZOMBIE, ZOMBIE, nearlyDead), 0, 0, 0, 0, 3);
		assertWorth(List.of(nearlyDead, ZOMBIE, ZOMBIE, ZOMBIE), 0, 0, 0, 0);
	}

	private static void assertWorth(List<Foe> foes, double... each) {
		assertArrayEquals(each, FightOdds.worth(foes), 1e-9);
	}

	@Test
	void anExplosionIsWorseWithAWallBehindTheCreeper() {
		assertEquals(7.6, FightOdds.blast(3, true), 0.05);
		assertEquals(14.7, FightOdds.blast(3, false), 0.05);
	}

	@Test
	void beyondTwiceItsRadiusAnExplosionDoesNothing() {
		assertEquals(43, FightOdds.blast(3, 0.0));
		assertEquals(1, FightOdds.blast(3, 6.0));
		assertEquals(0, FightOdds.blast(3, 6.1));
	}

	@Test
	void thePlayerNeedsOneHitMoreThanTheFightCosts() {
		assertTrue(FightOdds.survives(List.of(ZOMBIE_ON_STAIRS), 9 + 3 + 0.1));
		assertFalse(FightOdds.survives(List.of(ZOMBIE_ON_STAIRS), 9 + 3));
		assertFalse(FightOdds.survives(List.of(ZOMBIE), 3), "although it costs nothing as a rule");
		assertTrue(FightOdds.survives(List.of(), 1));
	}

	@Test
	void whomTheFightWouldKillLeavesWhatIsSlower() {
		assertTrue(FightOdds.isToLeave(List.of(ZOMBIE, HOGLIN), 1, 0.1, true));
		assertFalse(FightOdds.isToLeave(List.of(ZOMBIE, HOGLIN), 20, 0.1, true), "they survive it");
		assertFalse(FightOdds.isToLeave(List.of(ZOMBIE, ANGRY_ENDERMAN), 1, 0.1, true));
		assertFalse(FightOdds.isToLeave(List.of(foe(100, 30, 0.3 * 1.2, 1, true, 2, Attack.HITS, false)), 1, 0.1, true), "a warden is hardly slower");
	}

	/** Two zombies on a stairway cost up to 21 health, a skeleton up to 12, and all of them up to 30. */
	@Test
	void anArcherIsNoReasonToStayWithWhatKillsThem() {
		List<Foe> all = List.of(ZOMBIE_ON_STAIRS, ZOMBIE_ON_STAIRS, SKELETON);
		assertTrue(FightOdds.isToLeave(all, 25, 0.1, true), "they would survive the zombies alone, and the skeleton alone");
		assertTrue(FightOdds.isToLeave(all, 15, 0.1, true), "the zombies alone would kill them");
		assertTrue(FightOdds.isToLeave(all, 5, 0.1, true), "each would kill them alone");
		assertFalse(FightOdds.isToLeave(List.of(SKELETON, SKELETON), 5, 0.1, true), "nobody gets away from arrows");
		assertFalse(FightOdds.isToLeave(List.of(ZOMBIE, SKELETON), 12, 0.1, true), "the arrows alone would kill them, and the zombie would not");
	}

	/** A hoglin walks 3.9 blocks a second and a player 4.3, or 5.6 when they sprint. */
	@Test
	void aHungryPlayerGetsAwayFromFewer() {
		assertFalse(FightOdds.isToLeave(List.of(HOGLIN), 1, 0.1, false));
		assertTrue(FightOdds.isToLeave(List.of(ZOMBIE), 1, 0.1, false));
	}

	@Test
	void aFightThatThePlayerSurvivesIsNotRefused() {
		assertNull(FightOdds.refusal("enderman", "stone_sword", List.of(ANGRY_ENDERMAN), 20));
	}

	@Test
	void aFightThatCouldKillThePlayerIsRefused() {
		assertEquals("ERR NOT_ALLOWED | fighting the zombie with stone_sword could cost you 12 health, and you have 12"
			+ " | hint=go away from it with goto; to fight although it may kill you, call attack again with anyway=true",
			FightOdds.refusal("zombie", "stone_sword", List.of(ZOMBIE_ON_STAIRS), 11.5).text());
	}

	@Test
	void namesTheBareHandAndHowManyOthersThereAre() {
		assertEquals("ERR NOT_ALLOWED | fighting the zombie and the 2 other mobs that are after you with your bare hand could cost you 21 health,"
			+ " and you have 12 | hint=go away from it with goto; to fight although it may kill you, call attack again with anyway=true",
			FightOdds.refusal("zombie", "none", List.of(ZOMBIE_ON_STAIRS, ZOMBIE_ON_STAIRS, ZOMBIE), 12).text());
	}

	private static void assertLoss(double expected, Foe... foes) {
		assertEquals(expected, FightOdds.loss(List.of(foes)), 0.001);
	}
}
