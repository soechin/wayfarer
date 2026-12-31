package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.SeenMob;
import wayfarer.core.result.NextStep;
import wayfarer.core.using.AnimalRules.Candidate;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AnimalRulesTest {
	private static final double REACH = 3;

	@Test
	void theNearestIsTaken() {
		assertChosen(1, near(2), near(1), near(1.5));
	}

	@Test
	void oneThatItDoesNothingToIsPassedOver() {
		assertChosen(1, unfit(1, Unfit.SHEARED), near(2));
	}

	@Test
	void oneThatThePlayerCannotClickOnIsPassedOver() {
		assertChosen(1, new Candidate(new SeenMob("1,2,3", 1, false, "stone at 4,5,6"), false, null), near(2));
	}

	@Test
	void aGrownOneComesBeforeAYoungOne() {
		assertChosen(1, new Candidate(new SeenMob("1,2,3", 1, true, null), true, null), near(2));
	}

	@Test
	void aYoungOneIsTakenWhenThereIsNoOther() {
		assertChosen(1, unfit(1, Unfit.NOT_HUNGRY), new Candidate(new SeenMob("1,2,3", 2, true, null), true, null));
	}

	@Test
	void saysHowFarTheNextOneIs() {
		assertEquals("ERR CANNOT_REACH | the next cow to use wheat on is at 1,2,3, 7.3 blocks away; you reach 3.0 blocks from your eyes"
			+ " | hint=go closer with goto, then call it again", refused(new Candidate(new SeenMob("7,8,9", 9, false, null), false, null), new Candidate(new SeenMob("1,2,3", 7.21, false, null), false, null),
			unfit(1, Unfit.NOT_HUNGRY)));
	}

	@Test
	void allThatThePlayerCannotClickOnFromHereAreWorthTheWay() {
		// But no young one beside a grown one.
		assertOthers(List.of(3, 0), true, far(9, false), far(4, true), unfit(5, Unfit.NOT_HUNGRY), far(7, false));
		assertOthers(List.of(0), true, far(4, true));
		assertOthers(List.of(0, 1), false, new Candidate(new SeenMob("1,2,3", 2, false, "oak_planks at 4,5,6"), false, null), far(9, false));
		assertOthers(List.of(), false, far(9, false), near(2));
		assertOthers(List.of(), false, unfit(5, Unfit.NOT_HUNGRY));
	}

	@Test
	void saysWhatIsInFrontOfIt() {
		assertEquals("ERR CANNOT_REACH | oak_planks at 4,5,6 is in front of the cow at 1,2,3"
				+ " | hint=" + NextStep.from("a place from which nothing is between you and it"),
			refused(new Candidate(new SeenMob("1,2,3", 2, false, "oak_planks at 4,5,6"), false, null)));
	}

	@Test
	void saysWhenThereIsNone() {
		assertEquals("ERR CANNOT_REACH | there is no cow near you"
				+ " | hint=call find_mobs with cow to look for one farther away, then go beside it with goto; when it finds none, go somewhere else and call it again", refused());
	}

	@Test
	void countsWhyItDoesNothingToAny() {
		assertEquals("ERR NOT_ALLOWED | wheat does nothing now to the cow near you (too young: 1, not hungry: 2); the nearest is at 1,2,3"
			+ " | hint=go on with goto, and call get_surroundings to look for others; an animal eats again within 5 minutes after it was fed or had young",
			refused(new Candidate(new SeenMob("4,5,6", 2, true, null), true, Unfit.YOUNG), unfit(1, Unfit.NOT_HUNGRY), unfit(3, Unfit.NOT_HUNGRY)));
	}

	@Test
	void tellsWhatHelpsToKnowAboutEachReason() {
		String answer = "ERR NOT_ALLOWED | wheat does nothing now to the cow near you (%s: 1); the nearest is at 1,2,3 | hint=go on with goto, and call get_surroundings to look for others; %s";
		assertEquals(answer.formatted("sheared already", "the wool comes back when a sheep eats grass"), refused(unfit(1, Unfit.SHEARED)));
		assertEquals(answer.formatted("on a lead", "a click would only take the lead off"), refused(unfit(1, Unfit.ON_A_LEAD)));
		assertEquals(answer.formatted("rolled up", "it unrolls some seconds after no undead mob and no sprinting or riding player is near"),
			refused(unfit(1, Unfit.ROLLED_UP)));
		assertEquals(answer.formatted("no reaction", "the server may not allow it here"), refused(unfit(1, Unfit.UNMOVED)));
	}

	@Test
	void tellsWhyAnAnimalIsNotTamed() {
		assertEquals("ERR NOT_ALLOWED | wheat does nothing now to the cow near you (tamed already: 1); the nearest is at 1,2,3"
			+ " | hint=go on with goto, and call get_surroundings to look for others", refused(unfit(1, Unfit.TAMED)));
		assertEquals("ERR NOT_ALLOWED | wheat does nothing now to the cow near you (angry: 1); the nearest is at 1,2,3"
			+ " | hint=a wolf is calm again at most 39 seconds after it has given up whom it attacks: call use again then; when that fails too, go on with goto,"
			+ " and call get_surroundings to look for others", refused(unfit(1, Unfit.ANGRY)));
	}

	@Test
	void tellsWhyAPetIsNotHealed() {
		String answer = "ERR NOT_ALLOWED | wheat does nothing now to the cow near you (%s: 1); the nearest is at 1,2,3 | hint=go on with goto, and call get_surroundings to look for others%s";
		assertEquals(answer.formatted("not hurt", "; a pet is healed only when it is hurt, and get_surroundings tells its health then"), refused(unfit(1, Unfit.NOT_HURT)));
		assertEquals(answer.formatted("somebody else's", ""), refused(unfit(1, Unfit.NOT_YOURS)));
	}

	@Test
	void saysHowAShyOneComesToThePlayer() {
		assertEquals("ERR CANNOT_REACH | the next cat to use cod on is at 1,2,3, 12.4 blocks away; a wild one runs away from you, and comes to you when you stand"
			+ " still at most 9 blocks away with cod in hand | hint=go closer with goto, then call it again",
			AnimalRules.shy("cod", "cat", new SeenMob("1,2,3", 12.31, false, null), 9).text());
	}

	@Test
	void saysWhenNoShyOneComes() {
		assertEquals("ERR NOT_USED | no cat came near enough in 60 seconds, although you stood still with cod in hand"
			+ " | hint=call use again, or go to another one with goto first", AnimalRules.nobodyComes("cod", "cat", 60).text());
	}

	@Test
	void tellsWhyAPiglinTakesNoGold() {
		String answer = "ERR NOT_ALLOWED | gold_ingot does nothing now to the piglin near you (%s); the nearest is at 1,2,3 | hint=%s";
		String busy = "a piglin looks at gold for 6 seconds: call barter again after that; when that fails too, go on with goto, and call get_surroundings to look for others";
		String brute = "; a piglin_brute never barters, and attacks everybody";
		assertEquals(answer.formatted("a piglin_brute: 1", "go on with goto, and call get_surroundings to look for others" + brute), withGold(Unfit.BRUTE));
		assertEquals(answer.formatted("attacking somebody: 1", "a piglin that a player has made angry is calm again after 30 seconds: call barter again then"
			+ "; when that fails too, go on with goto, and call get_surroundings to look for others"), withGold(Unfit.ATTACKING));
		assertEquals(answer.formatted("busy with other gold: 1", busy), withGold(Unfit.BUSY));
		assertEquals(answer.formatted("a piglin_brute: 1, busy with other gold: 1", busy + brute), withGold(Unfit.BRUTE, Unfit.BUSY));
	}

	@Test
	void namesAnotherOneWhenEnoughWereTried() {
		assertEquals("ERR NOT_USED | nothing came of using wheat on 5 cow near you | hint=go next to the one at 1,2,3 with goto, then call use again",
			AnimalRules.triedEnough("wheat", "cow", 5, "1,2,3").text());
	}

	private static String withGold(Unfit... why) {
		return AnimalRules.choose(AnimalRules.toUse("gold_ingot", "piglin"), Stream.of(why).map(one -> unfit(1, one)).toList(), REACH).refused().text();
	}

	private static Candidate near(double distance) {
		return new Candidate(new SeenMob("1,2,3", distance, true, null), false, null);
	}

	private static Candidate far(double distance, boolean young) {
		return new Candidate(new SeenMob("1,2,3", distance, false, null), young, null);
	}

	private static void assertOthers(List<Integer> expected, boolean tooFar, Candidate... animals) {
		AnimalRules.Choice choice = AnimalRules.choose(AnimalRules.toUse("wheat", "cow"), List.of(animals), REACH);
		assertEquals(expected, choice.others());
		assertEquals(tooFar, choice.tooFar());
	}

	private static Candidate unfit(double distance, Unfit why) {
		return new Candidate(new SeenMob("1,2,3", distance, true, null), false, why);
	}

	private static void assertChosen(int expected, Candidate... animals) {
		AnimalRules.Choice choice = AnimalRules.choose(AnimalRules.toUse("wheat", "cow"), List.of(animals), REACH);
		assertNull(choice.refused());
		assertEquals(expected, choice.animal());
	}

	private static String refused(Candidate... animals) {
		return AnimalRules.choose(AnimalRules.toUse("wheat", "cow"), List.of(animals), REACH).refused().text();
	}
}
