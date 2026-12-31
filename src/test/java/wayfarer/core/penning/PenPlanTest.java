package wayfarer.core.penning;

import org.junit.jupiter.api.Test;
import wayfarer.core.penning.PenPlan.Facts;
import wayfarer.core.penning.PenPlan.Next;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Each test begins with the player outside of the closed gate, and changes what is there now. */
class PenPlanTest {
	private boolean led;
	private boolean animal;
	private boolean at;
	private boolean player;
	private boolean open;
	private boolean before;
	private boolean ready;
	private boolean astray;
	private boolean givenUp;

	private Next next() {
		return PenPlan.next(new Facts(led, animal, at, player, open, before, ready, astray, givenUp));
	}

	@Test
	void fetchesTheAnimalFirst() {
		assertEquals(Next.FETCH, next());
	}

	@Test
	void closesAGateThatIsOpenBeforeThat() {
		open = true;
		assertEquals(Next.CLOSE, next());
	}

	@Test
	void goesInAloneWhileTheAnimalWaitsOnTheLead() {
		led = true;
		assertEquals(Next.TO_GATE, next());
		before = true;
		assertEquals(Next.PRESS, next());
		ready = true;
		assertEquals(Next.OPEN, next());
		open = true;
		assertEquals(Next.GO_IN, next());
	}

	@Test
	void closesAGateThatIsOpenAlsoWithAnAnimalOnTheLead() {
		led = true;
		open = true;
		assertEquals(Next.CLOSE, next());
		animal = true;
		assertEquals(Next.CLOSE, next(), "and with one in the pen");
	}

	/** As when the user has led it there and gone out. No place in the pen draws it to the gate from there. */
	@Test
	void goesInToAnAnimalOnTheLeadThatIsInThePenAlready() {
		led = true;
		animal = true;
		astray = true;
		assertEquals(Next.TO_GATE, next());
		before = true;
		ready = true;
		assertEquals(Next.OPEN, next());
		open = true;
		assertEquals(Next.GO_IN, next());
		player = true;
		assertEquals(Next.CLOSE, next());
		open = false;
		assertEquals(Next.UNTIE, next());
	}

	@Test
	void closesTheGateBehindThem() {
		led = true;
		player = true;
		open = true;
		assertEquals(Next.CLOSE, next());
	}

	@Test
	void letsTheAnimalInOnceItIsAtTheGate() {
		led = true;
		player = true;
		assertEquals(Next.WELCOME, next());
		open = true;
		at = true;
		assertEquals(Next.LEAD_IN, next());
		at = false;
		assertEquals(Next.CLOSE, next(), "not while it is somewhere else");
	}

	@Test
	void leadsAroundAnAnimalThatWouldNotComeToTheGate() {
		led = true;
		astray = true;
		assertEquals(Next.LEAD_AROUND, next());
		open = true;
		assertEquals(Next.CLOSE, next(), "the gate comes first");
	}

	@Test
	void goesOutToOneThatDoesNotComeToTheGate() {
		led = true;
		astray = true;
		player = true;
		ready = true;
		assertEquals(Next.OPEN, next());
		open = true;
		assertEquals(Next.GO_OUT, next());
		animal = true;
		assertEquals(Next.CLOSE, next(), "it is in the pen after all");
	}

	@Test
	void closesTheGateBehindTheAnimalBeforeItComesOffTheLead() {
		led = true;
		player = true;
		animal = true;
		open = true;
		assertEquals(Next.CLOSE, next());
		open = false;
		assertEquals(Next.UNTIE, next());
	}

	@Test
	void goesOutAndClosesTheGate() {
		player = true;
		animal = true;
		assertEquals(Next.TO_GATE, next());
		before = true;
		assertEquals(Next.PRESS, next());
		ready = true;
		assertEquals(Next.OPEN, next());
		open = true;
		assertEquals(Next.GO_OUT, next());
		player = false;
		assertEquals(Next.CLOSE, next());
		open = false;
		assertEquals(Next.NOTHING, next());
	}

	@Test
	void whoGivesUpOnlyClosesTheGate() {
		givenUp = true;
		led = true;
		open = true;
		assertEquals(Next.CLOSE, next());
		open = false;
		assertEquals(Next.NOTHING, next());
	}
}
