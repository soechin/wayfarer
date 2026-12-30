package wayfarer.core.items;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnchantmentWishTest {
	private static final List<String> HELD = List.of("efficiency:4", "fortune:3");

	@Test
	void withoutAWishEveryItemFits() {
		assertTrue(EnchantmentWish.fits(null, List.of()));
		assertTrue(EnchantmentWish.fits(null, HELD));
	}

	@Test
	void anEnchantmentFitsWithAndWithoutItsLevel() {
		for (String wanted : List.of("fortune", "fortune:3", "minecraft:fortune:3")) assertTrue(EnchantmentWish.fits(wanted, HELD), wanted);
		assertFalse(EnchantmentWish.fits("fortune:2", HELD));
	}

	@Test
	void whatTheItemLacksDoesNotFit() {
		for (String wanted : List.of("silk_touch", "fort", "")) assertFalse(EnchantmentWish.fits(wanted, HELD), wanted);
		assertFalse(EnchantmentWish.fits("fortune", List.of()));
	}

	@Test
	void ofSeveralItHasToHaveAll() {
		assertTrue(EnchantmentWish.fits("fortune, minecraft:efficiency:4", HELD));
		assertFalse(EnchantmentWish.fits("fortune,mending", HELD));
	}
}
