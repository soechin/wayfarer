package wayfarer.core.penning;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.SeenMob;
import wayfarer.core.penning.LeadRules.Candidate;
import wayfarer.core.penning.LeadRules.Choice;
import wayfarer.core.penning.LeadRules.Held;
import wayfarer.core.penning.LeadRules.Unfit;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LeadRulesTest {
	private static final double COW = 0.9;
	private static final double HORSE = 1.3964844;

	private static Candidate cow(double distance, Unfit unfit) {
		return new Candidate(new SeenMob("1,2,3", distance, true, null), unfit);
	}

	private static String refused(Candidate... animals) {
		Choice choice = LeadRules.choose("cow", List.of(animals));
		assertEquals(-1, choice.animal());
		return choice.refused().text();
	}

	@Test
	void takesTheNearest() {
		Choice choice = LeadRules.choose("cow", List.of(cow(9, null), cow(4, null), cow(5, null)));
		assertNull(choice.refused());
		assertEquals(1, choice.animal());
	}

	@Test
	void leavesTheUnfitWhereTheyAre() {
		assertEquals(2, LeadRules.choose("cow", List.of(cow(1, Unfit.YOUNG), cow(2, Unfit.IN_THE_PEN), cow(8, null))).animal());
	}

	@Test
	void withoutAnyItSaysHowToFindOne() {
		assertEquals(SeenMob.none("cow").text(), refused());
	}

	@Test
	void saysWhyNoneOfThemIsTaken() {
		assertEquals("ERR NOT_ALLOWED | no cow near you is to be led into the pen (too young: 2, tame: 1, on a lead already: 1, in this pen already: 1, "
				+ "cut off from you, as in a pen: 1, not to be put on a lead: 1) | hint=go on with goto, and call get_surroundings to look for others; it grows up within "
				+ "20 minutes; that one belongs to a player; somebody else holds that lead, or it is tied to a fence; no mob of that kind follows on a lead, or not now",
			refused(cow(1, Unfit.YOUNG), cow(1, Unfit.YOUNG), cow(1, Unfit.TAME), cow(1, Unfit.ON_A_LEAD), cow(1, Unfit.IN_THE_PEN), cow(1, Unfit.CUT_OFF),
				cow(1, Unfit.NEVER)));
	}

	@Test
	void doesNotSetOutForOneThatIsFarAway() {
		assertEquals(0, LeadRules.choose("cow", List.of(cow(LeadRules.FARTHEST, null))).animal());
		assertEquals("ERR CANNOT_REACH | the next cow to put on a lead is at 1,2,3, 32.1 blocks away; this tool goes after one that is at most 32 blocks away"
			+ " | hint=go closer with goto, then call it again", refused(cow(LeadRules.FARTHEST + 0.1, null)));
	}

	/** Otherwise the AI wonders why this tool does not see the one right in front of it. */
	@Test
	void saysWhyItPassesOverNearerOnesWhenTheNextIsTooFarAway() {
		assertEquals("ERR CANNOT_REACH | the next cow to put on a lead is at 1,2,3, 45.2 blocks away; this tool goes after one that is at most 32 blocks away; no nearer cow "
				+ "is to be led into the pen (too young: 1, cut off from you, as in a pen: 2) | hint=go closer with goto, then call it again",
			refused(cow(4, Unfit.CUT_OFF), cow(45.2, null), cow(50, Unfit.TAME), cow(6, Unfit.YOUNG), cow(9, Unfit.CUT_OFF), cow(60, null)));
	}

	@Test
	void goesOnWithOneOfTheKindThatThePlayerHoldsAlready() {
		assertNull(LeadRules.refusal("cow", List.of()));
		assertNull(LeadRules.refusal("cow", List.of(new Held("cow", COW, "1,2,3"))));
	}

	@Test
	void leadsOneAnimalAtATime() {
		assertEquals("ERR NOT_ALLOWED | you hold the lead of pig at 1,2,3 already, and this tool leads one animal at a time | hint=call it with kind=pig first",
			LeadRules.refusal("cow", List.of(new Held("pig", COW, "1,2,3"))).text());
		assertEquals("ERR NOT_ALLOWED | you hold the lead of cow at 1,2,3, cow at 4,5,6 already, and this tool leads one animal at a time | hint=ask the user to take "
			+ "all but one off the lead, then call it again", LeadRules.refusal("cow", List.of(new Held("cow", COW, "1,2,3"), new Held("cow", COW, "4,5,6"))).text());
	}

	/** This tool would refuse to go on with it, too. */
	@Test
	void oneThatFitsThroughNoGateHasToComeOffTheLead() {
		assertEquals("ERR NOT_ALLOWED | you hold the lead of horse at 1,2,3 already, and this tool leads one animal at a time | hint=ask the user to take it off the lead, "
			+ "then call it again", LeadRules.refusal("cow", List.of(new Held("horse", HORSE, "1,2,3"))).text());
	}
}
