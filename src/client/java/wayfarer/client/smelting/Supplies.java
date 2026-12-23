package wayfarer.client.smelting;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import wayfarer.client.world.Carried;
import wayfarer.core.smelting.BurnTimes;
import wayfarer.core.smelting.Order.Supply;

import java.util.List;
import java.util.stream.Stream;

/** What the player carries to smelt and to burn. Client thread only. */
public final class Supplies {
	private Supplies() {
	}

	/**
	 * Whether the AI may put it into a furnace. Design choice: only what is as it was made, so that a damaged, enchanted or renamed item
	 * never burns. Cost: worn out iron tools cannot be smelted into nuggets.
	 */
	static boolean usable(ItemStack stack) {
		return stack.getComponentsPatch().isEmpty();
	}

	static Supply of(LocalPlayer player, Item item) {
		int carried = carried(player).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
		return new Supply(Carried.id(item), carried, item.getDefaultMaxStackSize(), burns(new ItemStack(item)));
	}

	static List<Supply> fuels(LocalPlayer player) {
		return carried(player).filter(stack -> burns(stack) > 0).map(ItemStack::getItem).distinct().map(item -> of(player, item)).toList();
	}

	private static Stream<ItemStack> carried(LocalPlayer player) {
		return player.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty() && usable(stack));
	}

	/** Game ticks that one of them burns in a furnace; 0 if it is no fuel, or if vanilla does not have this time. */
	public static int burns(ItemStack stack) {
		CookingFuel fuel = stack.get(DataComponents.COOKING_FUEL);
		return switch (fuel == null ? null : fuel.burnTime()) {
			case ResolvableInt.Constant time -> time.value();
			case ResolvableInt.Reference time -> BurnTimes.ticks(time.key().identifier().toString());
			case null, default -> 0;
		};
	}
}
