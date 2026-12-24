package wayfarer.client.world;

import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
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

	/**
	 * What a grindstone gives experience for: the least cost of each enchantment that it takes off, together. Vanilla ({@code getExperienceFromItem}
	 * of the result slot of {@code GrindstoneMenu}).
	 */
	public static int worth(ItemStack stack) {
		return EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().stream().filter(entry -> !entry.getKey().is(EnchantmentTags.CURSE))
			.mapToInt(entry -> entry.getKey().value().getMinCost(entry.getIntValue())).sum();
	}

	public static String text(Holder<Enchantment> enchantment, int level) {
		return enchantment.unwrapKey().orElseThrow().identifier().toShortString() + ":" + level;
	}
}
