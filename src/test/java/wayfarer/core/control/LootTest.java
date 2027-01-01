package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.hud.LanguageFile;
import wayfarer.core.hud.Phrase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LootTest {
	private final Loot loot = new Loot();

	private String text() {
		return loot.text() == null ? null : LanguageFile.ENGLISH.text(loot.text());
	}

	private void add(String item, int count) {
		loot.add(new Phrase(item), count);
	}

	private void wait(int ticks, boolean fighting) {
		for (int i = 0; i < ticks; i++) loot.tick(fighting);
	}

	@Test
	void itIsShownForThreeSeconds() {
		assertNull(text(), "at first");
		wait(1, false);
		add("bone", 1);
		wait(3 * WaitLimits.SECOND - 1, false);
		assertEquals("Picked up: bone ×1", text());
		wait(1, false);
		assertNull(text());
		add("arrow", 2);
		assertEquals("Picked up: arrow ×2", text(), "without what was there before");
	}

	@Test
	void theSameItemIsCountedTogetherAndShownAnew() {
		add("bone", 1);
		wait(Loot.SHOWN - 1, false);
		add("arrow", 2);
		wait(Loot.SHOWN - 1, false);
		add("bone", 3);
		wait(Loot.SHOWN - 1, false);
		assertEquals("Picked up: bone ×4, arrow ×2", text());
	}

	@Test
	void inAFightTheTimeDoesNotCount() {
		add("bone", 1);
		wait(10 * Loot.SHOWN, true);
		wait(Loot.SHOWN - 1, false);
		assertEquals("Picked up: bone ×1", text());
		wait(1, false);
		assertNull(text());
	}

	@Test
	void ofManyKindsTheLastOnesAreNamed() {
		add("stone", 9);
		add("coal", 2);
		add("iron", 1);
		assertEquals("Picked up: stone ×9, coal ×2, iron ×1", text());
		add("gold", 1);
		assertEquals("Picked up: coal ×2, iron ×1, gold ×1 (4 kinds in all)", text());
	}

	@Test
	void forgetsAtOnce() {
		add("bone", 1);
		loot.forget();
		assertNull(text());
		wait(1, false);
		assertNull(text());
	}
}
