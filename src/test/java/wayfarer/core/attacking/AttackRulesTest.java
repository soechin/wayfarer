package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.AttackRules.Candidate;
import wayfarer.core.attacking.AttackRules.Spared;
import wayfarer.core.attacking.AttackRules.Trait;
import wayfarer.core.observe.SeenMob;
import wayfarer.core.result.NextStep;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static wayfarer.core.attacking.AttackRules.Trait.ANGRY;
import static wayfarer.core.attacking.AttackRules.Trait.CUT_OFF;
import static wayfarer.core.attacking.AttackRules.Trait.HITS_BACK;
import static wayfarer.core.attacking.AttackRules.Trait.HUNTED;
import static wayfarer.core.attacking.AttackRules.Trait.RECOVERING;
import static wayfarer.core.attacking.AttackRules.Trait.STRUCK;
import static wayfarer.core.attacking.AttackRules.Trait.WANTED;
import static wayfarer.core.attacking.AttackRules.Trait.YOUNG;

class AttackRulesTest {
	private static final double REACH = 3;

	@Test
	void theNearestIsHit() {
		assertHit(1, near(2.5, WANTED), near(1, WANTED), near(2, WANTED));
	}

	@Test
	void oneThatCannotBeClickedOnIsPassedOver() {
		assertHit(1, far(1, "stone at 4,5,6", WANTED), near(2, WANTED));
	}

	@Test
	void oneThatIsSparedIsPassedOver() {
		assertHit(1, spared(1, Spared.TAME), near(2, WANTED));
	}

	@Test
	void ofTwoThatHitBackTheOneThatIsNotHurtYetIsHit() {
		assertHit(1, near(1, WANTED, HITS_BACK, RECOVERING), near(2, WANTED, HITS_BACK));
	}

	@Test
	void oneThatHitsBackComesBeforeAnAnimal() {
		assertHit(1, near(1, WANTED, STRUCK), near(2, HITS_BACK, ANGRY));
	}

	@Test
	void anAnimalThatWasHitIsFinishedFirst() {
		assertHit(1, near(1, WANTED), near(2, WANTED, STRUCK, RECOVERING));
	}

	@Test
	void aGrownAnimalComesBeforeAYoungOne() {
		assertHit(1, near(1, WANTED, YOUNG), near(2, WANTED));
	}

	@Test
	void oneThatIsAngryIsWaitedFor() {
		assertHit(-1, far(9, null, WANTED, HITS_BACK, ANGRY));
	}

	@Test
	void oneThatWasPushedAwayIsWaitedFor() {
		assertHit(-1, far(4, null, WANTED, HITS_BACK, STRUCK));
	}

	@Test
	void oneThatDoesNotComeIsOutOfReach() {
		assertEquals("ERR CANNOT_REACH | the next zombie to attack is at 1,2,3, 5.0 blocks away; you reach 3.0 blocks from your eyes"
			+ " | hint=go closer with goto, then call it again", refused(far(9, null, WANTED, HITS_BACK), far(5, null, WANTED, HITS_BACK)));
	}

	@Test
	void anAnimalThatRunsAwayIsNotWaitedFor() {
		assertEquals("ERR CANNOT_REACH | the next zombie to attack is at 1,2,3, 4.0 blocks away; you reach 3.0 blocks from your eyes"
			+ " | hint=go closer with goto, then call it again", refused(far(4, null, WANTED, STRUCK)));
	}

	@Test
	void saysWhatIsInFrontOfIt() {
		assertEquals("ERR CANNOT_REACH | glass at 4,5,6 is in front of the zombie at 1,2,3 | hint=" + NextStep.from("a place from which nothing is between you and it"),
			refused(far(2, "glass at 4,5,6", WANTED, HITS_BACK)));
	}

	@Test
	void saysWhenThereIsNoneOfTheKind() {
		assertEquals("ERR CANNOT_REACH | there is no zombie near you"
				+ " | hint=call find_mobs with zombie to look for one farther away, then go beside it with goto; when it finds none, go somewhere else and call it again", refused(near(1, HITS_BACK, ANGRY)));
	}

	@Test
	void countsWhyNoneMayBeHit() {
		assertEquals("ERR NOT_ALLOWED | attack does not hit the zombie near you (tame: 1, has a name: 2)"
			+ " | hint=go on with goto, and call get_surroundings to look for others",
			refused(spared(1, Spared.NAMED), spared(1, Spared.TAME), spared(2, Spared.NAMED)));
	}

	@Test
	void anAnimalOutOfReachIsPrey() {
		assertPrey(1, far(9, null, WANTED), far(5, null, WANTED), far(4, null, WANTED, YOUNG), far(3, null, HITS_BACK, ANGRY));
	}

	@Test
	void theOneThatWasHitIsFollowed() {
		assertPrey(1, far(5, null, WANTED), far(9, null, WANTED, STRUCK));
	}

	@Test
	void aYoungOneInReachIsLeftForAGrownOne() {
		assertPrey(1, near(1, WANTED, YOUNG), far(9, null, WANTED));
	}

	@Test
	void anotherOneInReachIsNot() {
		assertHit(0, near(2, WANTED), far(4, null, WANTED));
	}

	@Test
	void theFightWithOneThatHitsBackIsNot() {
		AttackRules.Choice choice = AttackRules.choose("zombie", List.of(near(1, HITS_BACK, ANGRY, RECOVERING), far(4, null, WANTED)), REACH);
		assertEquals(0, choice.mob());
		assertEquals(-1, choice.prey());
	}

	@Test
	void oneThatThePlayerHasFoundNoWayToIsPassedOver() {
		assertPrey(1, far(4, null, WANTED, CUT_OFF), far(9, null, WANTED));
		assertHit(1, near(1, WANTED, CUT_OFF), near(2, WANTED, YOUNG));
	}

	@Test
	void whatHitsBackIsFarAwayOrSparedIsNoPrey() {
		assertPrey(-1, far(5, null, WANTED, HITS_BACK), far(HuntProgress.FARTHEST + 0.1, null, WANTED), spared(5, Spared.NAMED));
	}

	@Test
	void theOneThatIsHuntedStaysPreyHoweverFarAwayItIs() {
		assertPrey(0, far(HuntProgress.FARTHEST + 1, null, WANTED, HUNTED), far(HuntProgress.FARTHEST + 0.1, null, WANTED));
		// Another one is not begun with from so far away.
		assertPrey(-1, far(HuntProgress.FARTHEST + 1, null, WANTED, HUNTED, CUT_OFF), far(HuntProgress.FARTHEST + 0.1, null, WANTED));
	}

	@Test
	void saysHowFarAwayAnAnimalMayBe() {
		assertEquals("ERR CANNOT_REACH | the next zombie to attack is at 1,2,3, 32.1 blocks away; attack goes after one that is at most 32 blocks away"
			+ " | hint=go closer with goto, then call it again", refused(far(HuntProgress.FARTHEST + 0.1, null, WANTED)));
	}

	@Test
	void theFightGoesOnWhileOneIsAfterThePlayer() {
		assertTrue(AttackRules.goesOn(List.of(near(1, WANTED), far(9, null, HITS_BACK, ANGRY))));
		assertTrue(AttackRules.goesOn(List.of(near(1, HITS_BACK, STRUCK))));
	}

	@Test
	void theFightIsOverWhenNoneIsAfterThePlayer() {
		assertFalse(AttackRules.goesOn(List.of(near(1, WANTED, STRUCK), near(1, HITS_BACK),
			new Candidate(new SeenMob("1,2,3", 1, true, null), Spared.NAMED, Set.of(HITS_BACK, ANGRY)))));
	}

	private static Candidate near(double distance, Trait... traits) {
		return new Candidate(new SeenMob("1,2,3", distance, true, null), null, Set.of(traits));
	}

	private static Candidate far(double distance, String blocker, Trait... traits) {
		return new Candidate(new SeenMob("1,2,3", distance, false, blocker), null, Set.of(traits));
	}

	private static Candidate spared(double distance, Spared why) {
		return new Candidate(new SeenMob("1,2,3", distance, true, null), why, Set.of(WANTED));
	}

	private static void assertHit(int expected, Candidate... mobs) {
		AttackRules.Choice choice = AttackRules.choose("zombie", List.of(mobs), REACH);
		assertNull(choice.refused());
		assertEquals(expected, choice.mob());
		assertEquals(-1, choice.prey());
	}

	private static void assertPrey(int expected, Candidate... mobs) {
		AttackRules.Choice choice = AttackRules.choose("zombie", List.of(mobs), REACH);
		assertEquals(expected, choice.prey());
		assertEquals(-1, choice.mob());
	}

	private static String refused(Candidate... mobs) {
		return AttackRules.choose("zombie", List.of(mobs), REACH).refused().text();
	}
}
