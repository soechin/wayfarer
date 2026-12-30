package wayfarer.core.result;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NextStepTest {
	@Test
	void leadsToThatPlaceWithGoto() {
		assertEquals("call goto to a place beside it, then call it again", NextStep.from("a place beside it"));
	}
}
