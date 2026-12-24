package wayfarer.client.world;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.List;

/** Enchantments as the AI is told them, such as {@code sharpness:2}. */
public final class Enchantments {
	private Enchantments() {
	}

	/** Those of an item, or those that an enchanted book holds, in alphabetical order, because vanilla has none. */
	public static List<String> of(ItemStack stack) {
		return EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().stream().map(entry -> text(entry.getKey(), entry.getIntValue())).sorted().toList();
	}

	public static String text(Holder<Enchantment> enchantment, int level) {
		return enchantment.unwrapKey().orElseThrow().identifier().toShortString() + ":" + level;
	}
}
