package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.ToolChoice.Slot;
import wayfarer.core.breaking.ToolChoice.Wear;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ToolChoiceTest {
	private static final Slot HAND = new Slot(0.1f, true, Wear.NONE);
	private static final Slot SLOW_TOOL = new Slot(0.1f, true, Wear.ORDINARY);
	private static final Slot FAST_TOOL = new Slot(0.5f, true, Wear.ORDINARY);
	private static final Slot WRONG_TOOL = new Slot(0.9f, false, Wear.ORDINARY);
	private static final Slot CANNOT_BREAK = new Slot(0, true, Wear.NONE);

	@Test
	void theFastestIsTaken() {
		assertEquals(2, ToolChoice.best(List.of(HAND, SLOW_TOOL, FAST_TOOL), 0));
	}

	@Test
	void theWrongToolIsNotTakenHoweverFast() {
		assertEquals(1, ToolChoice.best(List.of(WRONG_TOOL, HAND), 0));
		assertEquals(1, ToolChoice.best(List.of(new Slot(0.9f, false, Wear.NONE), FAST_TOOL), 0));
	}

	@Test
	void theWrongToolIsTakenWhenThereIsNoRightOne() {
		assertEquals(1, ToolChoice.best(List.of(CANNOT_BREAK, WRONG_TOOL), 0));
	}

	@Test
	void aToolThatIsNoFasterThanTheHandIsSpared() {
		assertEquals(1, ToolChoice.best(List.of(SLOW_TOOL, HAND), 0));
	}

	@Test
	void anOrdinaryToolIsTakenAlthoughAPreciousOneIsFaster() {
		assertEquals(1, ToolChoice.best(List.of(new Slot(0.6f, true, Wear.PRECIOUS), FAST_TOOL, HAND), 0));
	}

	@Test
	void silkTouchAndNearlyBrokenToolsAreTakenOnlyWhenNotEvenTheHandWillDo() {
		Slot silkTouch = new Slot(0.7f, true, Wear.SILK_TOUCH);
		Slot nearlyBroken = new Slot(0.8f, true, Wear.NEARLY_BROKEN);
		assertEquals(2, ToolChoice.best(List.of(nearlyBroken, silkTouch, HAND), 0));
		assertEquals(1, ToolChoice.best(List.of(nearlyBroken, silkTouch), 0));
		assertEquals(0, ToolChoice.best(List.of(nearlyBroken), 0));
	}

	@Test
	void aBetterToolIsTakenWhenTheOthersWouldTakeTooLong() {
		float tooSlow = 1f / (BreakProgress.MAX_HITTING + 1);
		assertEquals(1, ToolChoice.best(List.of(new Slot(tooSlow, true, Wear.ORDINARY), new Slot(2 * tooSlow, true, Wear.PRECIOUS)), 0));
	}

	@Test
	void ofEqualSlotsTheOneInHandIsKept() {
		assertEquals(2, ToolChoice.best(List.of(HAND, HAND, HAND), 2));
		assertEquals(2, ToolChoice.best(List.of(FAST_TOOL, FAST_TOOL, FAST_TOOL), 2));
	}

	@Test
	void ofEqualSlotsNotInHandTheFirstIsTaken() {
		assertEquals(1, ToolChoice.best(List.of(CANNOT_BREAK, HAND, HAND), 0));
	}

	@Test
	void noSlotWillDo() {
		assertEquals(-1, ToolChoice.best(List.of(CANNOT_BREAK), 0));
	}

	@Test
	void aToolIsSparedForItsMaterialAndForSilkTouch() {
		int many = Wear.LAST_USES + 1;
		assertEquals(Wear.ORDINARY, Wear.of(false, false, false, many));
		assertEquals(Wear.ORDINARY, Wear.of(false, true, false, many));
		assertEquals(Wear.PRECIOUS, Wear.of(true, true, false, many));
		assertEquals(Wear.SILK_TOUCH, Wear.of(true, true, true, many));
	}

	@Test
	void onlyGoodToolsAreSparedWhenTheyAreAboutToBreak() {
		assertEquals(Wear.ORDINARY, Wear.of(false, false, false, Wear.LAST_USES));
		assertEquals(Wear.NEARLY_BROKEN, Wear.of(false, true, false, Wear.LAST_USES));
		assertEquals(Wear.NEARLY_BROKEN, Wear.of(true, false, false, Wear.LAST_USES));
		assertEquals(Wear.NEARLY_BROKEN, Wear.of(true, true, true, Wear.LAST_USES));
	}
}
