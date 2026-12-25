package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutlookTest {
	@Test
	void whatMattersMoreIsComparedFirst() {
		List<Outlook> order = List.of(new Outlook(0, 0, false, 0, 0, 5, 0, 1), new Outlook(0, 0, false, 0, 0, 5, 0, 2), new Outlook(0, 0, false, 0, 0, 5, -1, 0),
			new Outlook(0, 0, false, 0, 0, 6, 0, 0), new Outlook(0, 0, false, 1, 0, 2, 0, 0), new Outlook(0, 0, true, 0, 0, 2, 0, 0),
			new Outlook(0, 0.2, false, 0, 0, 2, 0, 0), new Outlook(0.5, 0, false, 0, 0, 2, 0, 0));
		for (int i = 1; i < order.size(); i++) assertTrue(order.get(i - 1).compareTo(order.get(i)) < 0, "at " + i);
	}

	@Test
	void whatAHitSavesMakesUpForWhatItCosts() {
		assertTrue(new Outlook(0, 0, false, 1, 1.5, 5, 0, 0).compareTo(new Outlook(0, 0, false, 0, 0, 5, 0, 0)) < 0);
		assertTrue(new Outlook(0, 0, false, 2, 1.5, 5, 0, 0).compareTo(new Outlook(0, 0, false, 0, 0, 5, 0, 0)) > 0);
	}

	/** Otherwise a player with little health would never lower the shield for a hit. */
	@Test
	void aSmallRiskIsAsGoodAsNone() {
		Outlook hits = new Outlook(0, 0.04, false, 0.1, 0.1, 2, 0, 0);
		Outlook waits = new Outlook(0, 0, false, 0, 0, Hits.NEVER, 0, 0);
		assertTrue(hits.compareTo(waits) < 0);
		assertTrue(new Outlook(0, 0.06, false, 0.1, 0.1, 2, 0, 0).compareTo(waits) > 0);
	}

	/** What costs less is not left out of what they look at because of that. */
	@Test
	void nothingIsBetterThanAtBest() {
		Outlook bad = new Outlook(0.5, 0.2, true, 3, 1, 5, -1, 2);
		assertEquals(new Outlook(0.5, 0, false, 0, 1, 5, 0, 0), bad.atBest());
		assertTrue(bad.atBest().compareTo(bad) < 0);
	}

	@Test
	void roundingDoesNotMatter() {
		assertEquals(0, new Outlook(0, 0, false, 1, 0, 5, 0, 1).compareTo(new Outlook(0, 1e-9, false, 1 + 1e-9, 0, 5, 1e-9, 1)));
	}
}
