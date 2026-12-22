package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.ToolChoice.Slot;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ToolChoiceTest {
	private static final Slot HAND = new Slot(0.1f, true, false);
	private static final Slot SLOW_TOOL = new Slot(0.1f, true, true);
	private static final Slot FAST_TOOL = new Slot(0.5f, true, true);
	private static final Slot NO_DROPS = new Slot(0.9f, false, true);
	private static final Slot CANNOT_BREAK = new Slot(0, true, false);

	@Test
	void theFastestIsTaken() {
		assertEquals(1, ToolChoice.best(List.of(HAND, FAST_TOOL, SLOW_TOOL), 0));
	}

	@Test
	void whatLeavesNothingIsNotTakenHoweverFast() {
		assertEquals(1, ToolChoice.best(List.of(NO_DROPS, HAND), 0));
	}

	@Test
	void aToolThatIsNoFasterThanTheHandIsSpared() {
		assertEquals(1, ToolChoice.best(List.of(SLOW_TOOL, HAND), 0));
	}

	@Test
	void ofEqualSlotsTheOneInHandIsKept() {
		assertEquals(2, ToolChoice.best(List.of(HAND, HAND, HAND), 2));
	}

	@Test
	void ofEqualSlotsNotInHandTheFirstIsTaken() {
		assertEquals(1, ToolChoice.best(List.of(CANNOT_BREAK, HAND, HAND), 0));
	}

	@Test
	void noSlotWillDo() {
		assertEquals(-1, ToolChoice.best(List.of(NO_DROPS, CANNOT_BREAK), 0));
	}
}
