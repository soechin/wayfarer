package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.SeenMob;
import wayfarer.core.using.AnimalRules.Candidate;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PetOrderTest {
	private static final double REACH = 3;
	private static final List<String> KINDS = List.of("wolf", "cat");
	private static final String OTHERS = "go on with goto, and call get_surroundings to look for others";

	@Test
	void takesWhatItCanTellToAPet() {
		assertEquals(PetOrder.SIT, PetOrder.of("sit"));
		assertEquals(PetOrder.STAND, PetOrder.of("stand"));
		assertNull(PetOrder.refusal("cat", "stand", KINDS));
	}

	@Test
	void refusesWhatNeverSits() {
		assertEquals("ERR INVALID_ARGUMENT | no horse sits down or gets up for a player | hint=give entity: wolf, cat", PetOrder.refusal("horse", "sit", KINDS).text());
	}

	@Test
	void refusesAnythingElseToDo() {
		assertEquals("ERR INVALID_ARGUMENT | a pet is not told to stay | hint=give state: sit or stand", PetOrder.refusal("wolf", "stay", KINDS).text());
	}

	@Test
	void theNearestIsToldAlsoWhenItIsYoung() {
		assertEquals(1, choose(PetOrder.SIT, one("1,2,3", 2, null), new Candidate(new SeenMob("4,5,6", 1, true, null), true, null)).animal());
		Candidate far = new Candidate(new SeenMob("1,2,3", 9, false, null), false, null);
		Candidate young = new Candidate(new SeenMob("4,5,6", 7.21, false, null), true, null);
		assertEquals(List.of(1, 0), choose(PetOrder.SIT, far, young).others());
		assertEquals("ERR CANNOT_REACH | the next wolf to tell to sit down is at 4,5,6, 7.3 blocks away; you reach 3.0 blocks from your eyes"
			+ " | hint=go closer with goto, then call it again", choose(PetOrder.SIT, far, young).refused().text());
	}

	@Test
	void nothingIsToBeDoneWhenAllOfTheirOwnDoSo() {
		assertEquals("OK pet=wolf pos=4,5,6 state=sit changed=false", choose(PetOrder.SIT, one("1,2,3", 2, Unfit.OBEYS), one("4,5,6", 1, Unfit.OBEYS),
			one("7,8,9", 0.5, Unfit.WILD), one("7,8,9", 0.6, Unfit.NOT_YOURS)).refused().text());
		assertEquals("OK pet=wolf pos=1,2,3 state=stand changed=false", choose(PetOrder.STAND, one("1,2,3", 2, Unfit.OBEYS)).refused().text());
	}

	@Test
	void saysWhyNoneCanBeTold() {
		assertEquals("ERR NOT_ALLOWED | no wolf near you can be told to sit down now (not tame: 1, somebody else's: 1); the nearest is at 1,2,3 | hint=" + OTHERS
			+ "; use tames a wolf with bone, a cat with cod or salmon, and a parrot with seeds",
			choose(PetOrder.SIT, one("1,2,3", 1, Unfit.WILD), one("4,5,6", 2, Unfit.NOT_YOURS)).refused().text());
	}

	@Test
	void oneThatCannotNowIsNotTakenForOneThatDoesSo() {
		assertEquals("ERR NOT_ALLOWED | no wolf near you can be told to sit down now (doing so already: 1, not on dry ground: 1); the nearest is at 1,2,3"
			+ " | hint=a pet does so only on dry ground: call order_pet again when it is there; when that fails too, " + OTHERS,
			choose(PetOrder.SIT, one("1,2,3", 1, Unfit.OBEYS), one("4,5,6", 2, Unfit.NOT_ON_GROUND)).refused().text());
	}

	@Test
	void saysHowManyMoreThereAre() {
		assertEquals("OK pet=wolf pos=1,2,3 state=sit more=2", PetOrder.SIT.done("wolf", "1,2,3", 2).text());
		assertEquals("OK pet=cat pos=1,2,3 state=stand", PetOrder.STAND.done("cat", "1,2,3", 0).text());
	}

	@Test
	void saysWhatKeptItFromThat() {
		String again = " | hint=call order_pet again; when that fails too, leave the pet as it is";
		assertEquals("ERR NOT_ORDERED | the wolf at 1,2,3 did not get up; something keeps it from that, or the server does not allow it here" + again,
			PetOrder.STAND.disobeyed("wolf", "1,2,3").text());
		assertEquals("ERR NOT_ORDERED | the cat is dead or gone" + again, PetOrder.gone("cat").text());
		assertEquals("ERR NOT_ALLOWED | it takes an empty hand or a tool, such as a pickaxe: a click on a pet with anything else that you carry could use that up"
			+ " | hint=make room with drop, then call it again", PetOrder.handsFull().text());
	}

	@Test
	void saysWhenTheServerMayStillDoIt() {
		assertEquals("telling the wolf to sit down", PetOrder.SIT.doing("wolf"));
		assertEquals("telling the wolf to get up, after a click that the server had not confirmed yet", PetOrder.STAND.unconfirmed("wolf"));
	}

	private static AnimalRules.Choice choose(PetOrder order, Candidate... pets) {
		return AnimalRules.choose(order.wish("wolf"), List.of(pets), REACH);
	}

	private static Candidate one(String pos, double distance, Unfit unfit) {
		return new Candidate(new SeenMob(pos, distance, true, null), false, unfit);
	}
}
