package wayfarer.core.sleeping;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import wayfarer.core.sleeping.SleepRules.Bed;
import wayfarer.core.sleeping.SleepRules.Refusal;
import wayfarer.core.sleeping.SleepRules.Sleepers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SleepRulesTest {
	private static final Bed BED = bed(null, List.of());
	private static final Bed STRAW = new Bed("straw_bed at 1,2,3", null, false, true, List.of());

	private static Bed bed(String cover, List<String> monsters) {
		return new Bed("red_bed at 1,2,3", cover, true, false, monsters);
	}

	private static void checkRefused(String expected, Refusal refusal, Bed bed) {
		assertEquals("ERR " + expected, SleepRules.refused(refusal, bed, Assertions::fail).text());
	}

	@Test
	void tellsThatThePlayerHasSleptAndWhatTheBedIsNow() {
		assertEquals("OK slept=true spawn=set", SleepRules.awake(BED, true, false).text());
		assertEquals("OK slept=true spawn=unchanged bed=gone", SleepRules.awake(STRAW, true, false).text());
	}

	@Test
	void byDayItOnlySetsTheSpawn() {
		assertEquals("OK slept=false spawn=set", SleepRules.refused(Refusal.DAY, BED, Assertions::fail).text());
	}

	@Test
	void byDayABedThatSetsNoSpawnIsOfNoUse() {
		checkRefused("NOT_ALLOWED | you can sleep only at night or in a thunderstorm, and straw_bed at 1,2,3 does not become your spawn"
			+ " | hint=go on, and sleep when time in get_surroundings is dusk or night", Refusal.DAY, STRAW);
	}

	@Test
	void wakingUpAtNightIsNoSleep() {
		String woke = " before the night was over, such as because something hurt you or the user got up; ";
		String hint = " | hint=call sleep again; when that fails too, go on without sleeping";
		assertEquals("ERR NOT_SLEPT | you woke up in red_bed at 1,2,3" + woke + "the bed is your spawn now" + hint, SleepRules.awake(BED, false, false).text());
		assertEquals("ERR NOT_SLEPT | you woke up in straw_bed at 1,2,3" + woke + "the bed is gone" + hint, SleepRules.awake(STRAW, false, false).text());
	}

	@Test
	void whatEndsItSaysWhatTheBedIsNow() {
		assertEquals("; the bed is your spawn now", SleepRules.soFar(BED, true, true));
		assertEquals("; the bed is gone", SleepRules.soFar(STRAW, true, true));
		assertEquals("; the bed may be your spawn now", SleepRules.soFar(BED, true, false));
		assertEquals("; the bed may be gone", SleepRules.soFar(STRAW, true, false));
		assertEquals("", SleepRules.soFar(BED, false, false));
	}

	@Test
	void saysThatOthersKeepTheNight() {
		assertEquals("ERR NOT_SLEPT | you lay in red_bed at 1,2,3, but the night does not pass while others are awake; the bed is your spawn now"
			+ " | hint=go on without sleeping, or call sleep again when they go to bed", SleepRules.stillNight(BED, null).text());
		assertEquals("ERR NOT_SLEPT | you lay in red_bed at 1,2,3, but the night does not pass while others are awake: 1 player slept, and it takes 2; the bed is your spawn now"
			+ " | hint=go on without sleeping, or call sleep again when they go to bed", SleepRules.stillNight(BED, new Sleepers(1, 2)).text());
		assertEquals("ERR NOT_SLEPT | you lay in straw_bed at 1,2,3, but the night does not pass while others are awake: 2 players slept, and it takes 3; the bed is gone"
			+ " | hint=go on without sleeping, or call sleep again when they go to bed", SleepRules.stillNight(STRAW, new Sleepers(2, 3)).text());
		assertEquals(SleepRules.stillNight(BED, null), SleepRules.stillNight(BED, new Sleepers(2, 2)));
	}

	@Test
	void saysThatTheNightNeverPassesInThisWorld() {
		checkRefused("NOT_ALLOWED | nobody can sleep through the night in this world; the bed is your spawn now | hint=go on without sleeping",
			Refusal.NIGHT_STAYS, BED);
	}

	@Test
	void wakingUpAtTheSameTimeMeansThatTheNightNeverPasses() {
		assertEquals(SleepRules.refused(Refusal.NIGHT_STAYS, STRAW, Assertions::fail).text(), SleepRules.awake(STRAW, false, true).text());
	}

	@Test
	void namesTheMonsters() {
		checkRefused("NOT_ALLOWED | you cannot sleep while monsters are near red_bed at 1,2,3: zombie dist=3; creeper dist=5; the bed is your spawn now"
			+ " | hint=attack them, then call sleep again; when that fails too, sleep in a bed that is farther than 8 blocks away from them",
			Refusal.MONSTERS, bed(null, List.of("zombie dist=3", "creeper dist=5")));
	}

	@Test
	void monstersThatAreGoneAreNoReasonAnyMore() {
		checkRefused("NOT_ALLOWED | a monster was near straw_bed at 1,2,3, but is gone | hint=call sleep again", Refusal.MONSTERS, STRAW);
	}

	@Test
	void namesWhatIsAboveTheBed() {
		String hint = " leaves no room above red_bed at 1,2,3 | hint=break that block first, or use another bed";
		checkRefused("NOT_ALLOWED | stone at 1,3,3" + hint, Refusal.COVERED, bed("stone at 1,3,3", List.of()));
		checkRefused("NOT_ALLOWED | a block" + hint, Refusal.COVERED, BED);
	}

	@Test
	void aBedForSomebodyElseIsRefused() {
		assertEquals("ERR NOT_ALLOWED | somebody sleeps in red_bed at 1,2,3 | hint=call sleep with the nearest free bed, blue_bed at 4,5,6",
			SleepRules.refused(Refusal.OCCUPIED, BED, () -> "blue_bed at 4,5,6").text());
	}

	@Test
	void saysWhenNoOtherBedIsFree() {
		assertEquals("ERR NOT_ALLOWED | somebody sleeps in red_bed at 1,2,3, and no other bed within 32 blocks of you is free"
			+ " | hint=place one with place_block and call sleep with it, or go on without sleeping", SleepRules.refused(Refusal.OCCUPIED, BED, () -> null).text());
	}

	@Test
	void aBedTooFarAwayIsRefused() {
		checkRefused("CANNOT_REACH | you are too far away to lie down in red_bed at 1,2,3 | hint=go beside the bed with goto", Refusal.TOO_FAR, BED);
	}

	@Test
	void thePlayerLiesDownWithinThreeBlocksToASideAndTwoUpOrDown() {
		assertTrue(SleepRules.isBeside(3, -2, -3));
		assertFalse(SleepRules.isBeside(-3.1, 0, 0));
		assertFalse(SleepRules.isBeside(0, 2.1, 0));
		assertFalse(SleepRules.isBeside(0, 0, 3.1));
	}

	@Test
	void aBedThatExplodesIsRefused() {
		assertEquals("ERR NOT_ALLOWED | a bed explodes when you use it in minecraft:the_nether | hint=sleep in the overworld",
			SleepRules.destroyed(false, "minecraft:the_nether", true).text());
	}

	@Test
	void aStrawBedBreaksWhereOthersExplode() {
		assertEquals("ERR NOT_ALLOWED | a straw_bed breaks when you use it in minecraft:the_end | hint=sleep in the overworld",
			SleepRules.destroyed(true, "minecraft:the_end", true).text());
	}

	@Test
	void whereNobodyKnowsWhatABedDoesItIsRefusedAsWell() {
		assertEquals("ERR NOT_ALLOWED | a bed may explode when you use it in aether:the_aether | hint=sleep in the overworld",
			SleepRules.destroyed(false, "aether:the_aether", false).text());
		assertEquals("ERR NOT_ALLOWED | a straw_bed may break when you use it in aether:the_aether | hint=sleep in the overworld",
			SleepRules.destroyed(true, "aether:the_aether", false).text());
	}
}
