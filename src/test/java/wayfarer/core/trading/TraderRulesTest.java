package wayfarer.core.trading;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.SeenMob;
import wayfarer.core.result.NextStep;
import wayfarer.core.trading.TraderRules.Candidate;
import wayfarer.core.trading.TraderRules.Unfit;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TraderRulesTest {
	private static final double REACH = 3;
	private static final String FARTHER = " to look for one farther away, then go beside it with goto; when it finds none, go somewhere else and call it again";
	private static final String TAKES_ONE = "a villager without a profession takes one from a block for it that nobody uses, such as a composter or a lectern: when there is none "
		+ "near it, place one; by day it notices the block within 2 seconds, walks there and has the profession then, so call trade again when get_surroundings lists it "
		+ "with one, such as villager[librarian]";
	private static final String OTHERS = "; when that fails too, go on with goto, and call get_surroundings to look for others";

	@Test
	void theNearestThatTradesIsTaken() {
		assertChosen(2, seen(2), unfit(1, Unfit.ASLEEP), seen(1.5));
	}

	@Test
	void oneThatThePlayerCannotClickOnIsPassedOver() {
		assertChosen(1, new Candidate("farmer", new SeenMob("1,2,3", 1, false, "oak_fence at 4,5,6"), null), seen(2));
	}

	@Test
	void saysHowFarTheNextOneIs() {
		assertEquals("ERR CANNOT_REACH | the next farmer to trade with is at 4,5,6, 7.3 blocks away; you reach 3.0 blocks from your eyes | hint=go closer with goto, then call it again",
			refused(new Candidate("wandering_trader", new SeenMob("7,8,9", 9, false, null), null), new Candidate("farmer", new SeenMob("4,5,6", 7.21, false, null), null),
				unfit(1, Unfit.YOUNG)));
	}

	@Test
	void allThatThePlayerCannotClickOnFromHereAreWorthTheWay() {
		assertOthers(List.of(2, 0), true, far(9), unfit(5, Unfit.ASLEEP), far(7));
		assertOthers(List.of(0, 1), false, new Candidate("farmer", new SeenMob("1,2,3", 2, false, "oak_fence at 4,5,6"), null), far(9));
		assertOthers(List.of(), false, far(9), seen(2));
		assertOthers(List.of(), false, unfit(5, Unfit.ASLEEP));
		assertOthers(List.of(), false);
	}

	@Test
	void saysWhatIsInFrontOfIt() {
		assertEquals("ERR CANNOT_REACH | oak_fence at 4,5,6 is in front of the wandering_trader at 1,2,3"
				+ " | hint=" + NextStep.from("a place from which nothing is between you and it"),
			refused(new Candidate("wandering_trader", new SeenMob("1,2,3", 2, false, "oak_fence at 4,5,6"), null)));
	}

	@Test
	void saysWhenThereIsNone() {
		assertEquals("ERR CANNOT_REACH | there is no villager near you | hint=call find_mobs with villager" + FARTHER, refused());
	}

	@Test
	void theNearestWithTheProfessionThatIsAskedForIsTaken() {
		TraderRules.Choice choice = TraderRules.choose("librarian", List.of(named("librarian", 2.5), seen(1), named("farmer", 1), named("librarian", 2)), REACH);
		assertNull(choice.refused());
		assertEquals(3, choice.trader());
		assertEquals(List.of(1), TraderRules.choose("wandering_trader", List.of(far(7), new Candidate("wandering_trader", new SeenMob("1,2,3", 9, false, null), null)), REACH).others());
	}

	@Test
	void whoHasNoProfessionCanStillGetTheOneThatIsAskedFor() {
		assertEquals("ERR NOT_ALLOWED | no librarian near you trades now (without a profession: 1, asleep: 1); the nearest is at 1,2,3 | hint=" + TAKES_ONE
				+ "; a villager sleeps at night: call trade again in the morning" + OTHERS,
			refused("librarian", named("farmer", 1), unfit(2, Unfit.JOBLESS), new Candidate("librarian", new SeenMob("4,5,6", 2.5, true, null), Unfit.ASLEEP)));
		assertEquals("ERR CANNOT_REACH | there is no wandering_trader near you | hint=call find_mobs with wandering_trader" + FARTHER, refused("wandering_trader", unfit(2, Unfit.JOBLESS)));
	}

	@Test
	void saysWhenThereIsNoneOfThatProfession() {
		assertEquals("ERR CANNOT_REACH | there is no librarian near you | hint=call find_mobs with villager" + FARTHER,
			refused("librarian", named("farmer", 1), unfit(2, Unfit.YOUNG)));
	}

	@Test
	void saysHowToNameATrader() {
		assertEquals("ERR INVALID_ARGUMENT | there is no trader villager | hint=give trader: the profession that get_surroundings has in brackets, such as librarian for "
			+ "villager[librarian], or wandering_trader", TraderRules.unknown("villager").text());
	}

	@Test
	void countsWhyNoneTrades() {
		assertEquals("ERR NOT_ALLOWED | no villager near you trades now (too young: 1, asleep: 2); the nearest is at 1,2,3"
			+ " | hint=a villager sleeps at night: call trade again in the morning; when that fails too, go on with goto, and call get_surroundings to look for others",
			refused(new Candidate("farmer", new SeenMob("4,5,6", 2, true, null), Unfit.ASLEEP), unfit(1, Unfit.ASLEEP), unfit(3, Unfit.YOUNG)));
	}

	@Test
	void tellsWhatHelpsToKnowAboutEachReason() {
		String answer = "ERR NOT_ALLOWED | no villager near you trades now (%s: 1); the nearest is at 1,2,3 | hint=%s";
		assertEquals(answer.formatted("nitwit", "go on with goto, and call get_surroundings to look for others; a nitwit never trades"), refused(unfit(1, Unfit.NITWIT)));
		assertEquals(answer.formatted("without a profession", TAKES_ONE + OTHERS), refused(unfit(1, Unfit.JOBLESS)));
	}

	private static Candidate far(double distance) {
		return new Candidate("villager", new SeenMob("1,2,3", distance, false, null), null);
	}

	private static void assertOthers(List<Integer> expected, boolean tooFar, Candidate... traders) {
		TraderRules.Choice choice = TraderRules.choose(null, List.of(traders), REACH);
		assertEquals(expected, choice.others());
		assertEquals(tooFar, choice.tooFar());
	}

	private static Candidate named(String profession, double distance) {
		return new Candidate(profession, new SeenMob("7,8,9", distance, true, null), null);
	}

	private static Candidate seen(double distance) {
		return unfit(distance, null);
	}

	private static Candidate unfit(double distance, Unfit why) {
		return new Candidate("villager", new SeenMob("1,2,3", distance, true, null), why);
	}

	private static void assertChosen(int expected, Candidate... traders) {
		TraderRules.Choice choice = TraderRules.choose(null, List.of(traders), REACH);
		assertNull(choice.refused());
		assertEquals(expected, choice.trader());
	}

	private static String refused(Candidate... traders) {
		return refused(null, traders);
	}

	private static String refused(String asked, Candidate... traders) {
		TraderRules.Choice choice = TraderRules.choose(asked, List.of(traders), REACH);
		assertEquals(-1, choice.trader());
		return choice.refused().text();
	}
}
