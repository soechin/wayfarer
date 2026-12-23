package wayfarer.client.eating;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import wayfarer.client.world.Carried;
import wayfarer.core.eating.EatRules.Effect;
import wayfarer.core.eating.EatRules.Food;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** What the player carries to eat or drink, and the effects on them, as the rules see it. Client thread only. */
final class Foods {
	private Foods() {
	}

	/** Everything of it in the inventory. */
	static List<Food> carried(LocalPlayer player) {
		return player.getInventory().getNonEquipmentItems().stream().map(Foods::of).filter(Objects::nonNull).toList();
	}

	/** How many the player carries of exactly this. */
	static int count(LocalPlayer player, Food food) {
		return player.getInventory().getNonEquipmentItems().stream().filter(stack -> food.equals(of(stack))).mapToInt(ItemStack::getCount).sum();
	}

	/** What there is to know about it before it is eaten, or null if it is nothing to eat or drink. */
	static Food of(ItemStack stack) {
		Consumable consumable = stack.get(DataComponents.CONSUMABLE);
		if (consumable == null) return null;
		String id = Carried.id(stack.getItem());
		PotionContents potion = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
		String name = potion.potion().map(kind -> id + "[" + BuiltInRegistries.POTION.getKey(kind.value()).toShortString() + "]").orElse(id);
		// Vanilla: only what fills the player up depends on whether they are hungry (Consumable.canConsume).
		FoodProperties food = stack.get(DataComponents.FOOD);
		return new Food(id, name, food == null || food.canAlwaysEat(), harm(stack, consumable, potion),
			consumable.onConsumeEffects().stream().anyMatch(TeleportRandomlyConsumeEffect.class::isInstance),
			// Vanilla: its tooltip lists them only in creative mode (SuspiciousStewEffects.addToTooltip).
			stack.has(DataComponents.SUSPICIOUS_STEW_EFFECTS));
	}

	/** Ids of the effects it can give that vanilla counts as harmful, also those that come only by chance. */
	private static List<String> harm(ItemStack stack, Consumable consumable, PotionContents potion) {
		List<MobEffectInstance> effects = new ArrayList<>();
		for (var effect : consumable.onConsumeEffects()) {
			if (effect instanceof ApplyStatusEffectsConsumeEffect given) effects.addAll(given.effects());
		}
		potion.getAllEffects().forEach(effects::add);
		List<String> harm = new ArrayList<>(effects.stream().map(effect -> effect.getEffect().value())
			.filter(effect -> effect.getCategory() == MobEffectCategory.HARMFUL).map(Foods::id).toList());
		// Vanilla counts it as neutral (OminousBottleAmplifier, MobEffects), but it brings a raid to the next village.
		if (stack.has(DataComponents.OMINOUS_BOTTLE_AMPLIFIER)) harm.add(id(MobEffects.BAD_OMEN.value()));
		return harm;
	}

	/** The effects that are on the player now. */
	static List<Effect> effects(LocalPlayer player) {
		return player.getActiveEffects().stream().map(effect -> new Effect(id(effect.getEffect().value()), effect.getAmplifier(), effect.getDuration()))
			.toList();
	}

	private static String id(MobEffect effect) {
		return BuiltInRegistries.MOB_EFFECT.getKey(effect).toShortString();
	}
}
