package wayfarer.core.penning;

import org.junit.jupiter.api.Test;
import wayfarer.core.penning.PenReport.GateState;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PenReportTest {
	private static final String GATE = "0,1,0";
	private static final String YOU = "0,1,-1";

	@Test
	void saysWhereTheAnimalIsNow() {
		assertEquals("OK penned=cow pos=1,1,3 gate=0,1,0 animals=2 you=0,1,-1",
			new PenReport("cow", "1,1,3", false, true, GATE, GateState.CLOSED, 2, List.of(), null, YOU).done().text());
	}

	@Test
	void tellsOfThoseThatGotOutMeanwhile() {
		assertEquals("OK penned=cow pos=1,1,3 gate=0,1,0 animals=1 you=0,1,-1\nescaped\n- sheep pos=4,1,-3\n- pig pos=5,1,-3",
			new PenReport("cow", "1,1,3", false, true, GATE, GateState.CLOSED, 1, List.of("sheep pos=4,1,-3", "pig pos=5,1,-3"), null, YOU).done().text());
	}

	@Test
	void tellsOfALeadThatIsNotPickedUp() {
		assertEquals("OK penned=cow pos=1,1,3 gate=0,1,0 animals=1 lead_lies=1,1,4 you=0,1,-1",
			new PenReport("cow", "1,1,3", false, true, GATE, GateState.CLOSED, 1, List.of(), "1,1,4", YOU).done().text());
	}

	@Test
	void anErrorSaysHowThingsAre() {
		assertEquals("; the cow is at 0,1,-3, on your lead; the gate at 0,1,0 is open; you are at 0,1,-1",
			new PenReport("cow", "0,1,-3", true, false, GATE, GateState.OPEN, 0, List.of(), null, YOU).after());
		assertEquals("; the cow is at 0,1,3 in the pen, not on your lead; the gate at 0,1,0 is closed; you are at 0,1,-1; a lead lies at 1,1,4; "
				+ "out of the pen since the call began: sheep pos=4,1,-3, pig pos=5,1,-3",
			new PenReport("cow", "0,1,3", false, true, GATE, GateState.CLOSED, 1, List.of("sheep pos=4,1,-3", "pig pos=5,1,-3"), "1,1,4", YOU).after());
	}

	@Test
	void theLastClickOfACallIsNotConfirmed() {
		assertEquals("; the gate at 0,1,0 was open, and you have clicked on it to close it just now; you are at 0,1,-1",
			new PenReport("cow", null, false, false, GATE, GateState.CLICKED, 0, List.of(), null, YOU).after(), "before an animal was chosen");
	}
}
