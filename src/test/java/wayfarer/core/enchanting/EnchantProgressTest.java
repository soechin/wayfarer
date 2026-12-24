package wayfarer.core.enchanting;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.enchanting.EnchantProgress.State;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EnchantProgressTest {
	private static final List<Offer> NONE = offers(null, 0, 0, 0);
	private static final List<Offer> LEVELS = offers(null, 2, 5, 0);
	private static final List<Offer> ALL = offers("unbreaking:1", 2, 5, 0);

	private final EnchantProgress progress = new EnchantProgress();

	private static List<Offer> offers(String shows, int... levels) {
		return List.of(new Offer(1, levels[0], shows), new Offer(2, levels[1], shows), new Offer(3, levels[2], null));
	}

	@Test
	void theOffersAreThereOnceEachHasItsEnchantment() {
		assertEquals(State.WAITING, progress.tick(true, NONE, false));
		assertEquals(State.WAITING, progress.tick(true, LEVELS, false));
		assertEquals(State.WAITING, progress.tick(true, List.of(ALL.get(0), LEVELS.get(1), LEVELS.get(2)), false));
		assertEquals(State.OFFERED, progress.tick(true, ALL, false));
	}

	@Test
	void anOfferWithoutAnEnchantmentIsWaitedForOnlyASecond() {
		for (int i = 0; i < WaitLimits.SECOND; i++) assertEquals(State.WAITING, progress.tick(true, LEVELS, false));
		assertEquals(State.OFFERED, progress.tick(true, LEVELS, false));
	}

	@Test
	void anItemThatTheServerPutsBackEndsIt() {
		assertEquals(State.WAITING, progress.tick(true, NONE, false));
		assertEquals(State.TAKEN_BACK, progress.tick(false, NONE, false));
	}

	@Test
	void aServerThatTellsNoOffersEndsIt() {
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, progress.tick(true, NONE, false));
		assertEquals(State.UNANSWERED, progress.tick(true, NONE, false));
	}

	@Test
	void theOffersComeOnlyOnceSoThatNoneIsTakenTwice() {
		assertEquals(State.OFFERED, progress.tick(true, ALL, false));
		assertEquals(State.WAITING, progress.tick(true, ALL, false));
		assertEquals(State.WAITING, progress.tick(true, NONE, false));
		assertEquals(State.ENCHANTED, progress.tick(true, NONE, true));
	}

	@Test
	void aServerThatDoesNotEnchantEndsIt() {
		assertEquals(State.OFFERED, progress.tick(true, ALL, false));
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++) assertEquals(State.WAITING, progress.tick(true, ALL, false));
		assertEquals(State.UNCONFIRMED, progress.tick(true, ALL, false));
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 1;
		for (int i = 0; i < WaitLimits.UNCONFIRMED; i++, ticks++) progress.tick(true, NONE, false);
		while (progress.tick(true, LEVELS, false) != State.OFFERED) ticks++;
		ticks++;
		while (progress.tick(true, LEVELS, false) != State.UNCONFIRMED) ticks++;
		assertEquals(EnchantProgress.MAX_TICKS, ticks);
	}
}
