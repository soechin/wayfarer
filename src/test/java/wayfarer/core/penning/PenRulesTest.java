package wayfarer.core.penning;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PenRulesTest {
	private static final Gate GATE = new Gate(new Pos(0, 1, 0), new Pos(0, 0, 1));
	private static final Gate OTHER = new Gate(new Pos(3, 1, 3), new Pos(-1, 0, 0));

	@Test
	void refusesAnAnimalThatIsWiderThanAGate() {
		assertNull(PenRules.tooWide("cow", 0.9));
		assertNull(PenRules.tooWide("shulker", 1));
		assertEquals("ERR NOT_ALLOWED | a horse is 1.4 blocks wide and does not fit through a fence gate, which is 1 wide | hint=name another kind, such as cow, sheep, "
			+ "pig or chicken; tell the user that this tool cannot bring a horse into a pen", PenRules.tooWide("horse", 1.3964844).text());
	}

	@Test
	void refusesAPenWithSeveralOpenGates() {
		assertEquals("ERR NOT_ALLOWED | the gates of the pen at 0,1,0 and 3,1,3 are open | hint=close all but one with switch_block, then call it again",
			PenRules.severalOpen(List.of(GATE, OTHER)).text());
	}

	@Test
	void refusesAPenThatIsTooSmall() {
		assertEquals("ERR NOT_ALLOWED | the pen is too small: an animal on a lead stays up to 4 blocks behind you, so that it would stop in the gate at 0,1,0 | "
			+ "hint=make the pen at least 4 blocks deep behind that gate, then call it again", PenRules.tooSmall(GATE).text());
	}

	@Test
	void whenItDoesNotComeToTheGateItSaysHowToMakeRoom() {
		assertEquals("ERR NOT_PENNED | it does not come to the gate: something near that keeps it away, such as a wall or a corner of the fence | hint=make open ground in "
			+ "front of the gate at 0,1,0, 4 blocks deep and to both sides of it, or place a fence gate on another side of the pen that has open ground in front of it, "
			+ "then call it again", PenRules.notComing(GATE).text());
	}

	@Test
	void withoutALeadItSaysWhereToGetOne() {
		assertEquals("ERR NO_ITEM | you carry no lead | hint=call craft with item=lead, then call it again", PenRules.withoutLead(null).text());
		assertEquals("ERR NO_ITEM | you carry no lead, but one lies at 1,2,3 | hint=call goto to there, which picks it up, then call it again",
			PenRules.withoutLead("1,2,3").text());
	}

	@Test
	void doesNotCloseTheGateOnSomebody() {
		assertEquals("ERR NOT_PENNED | somebody stands in the gate or in front of it, and this tool closes it on nobody, because they could come out on the wrong side | "
			+ "hint=call it again, which tries once more; when that fails too, call switch_block with the gate and state=closed, which closes it with them in it, then call it "
			+ "again", PenRules.taken().text());
	}
}
