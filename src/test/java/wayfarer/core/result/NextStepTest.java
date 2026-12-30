package wayfarer.core.result;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NextStepTest {
	@Test
	void namesGotoFirstAndMakePathForWhereThereIsNoWay() {
		assertEquals("call goto to a place beside it, then call it again; when goto finds no way, call make_path to that place, which digs and places blocks",
			NextStep.from("a place beside it"));
	}
}
