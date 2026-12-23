package wayfarer.client.placing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnFluidBlockItem;

import java.util.LinkedHashMap;
import java.util.Map;

/** The blocks the player carries, by the id of the item without {@code minecraft:}. Client thread only. */
final class Supplies {
	private Supplies() {
	}

	/** The inventory slot to take the block from, the one in hand if possible, or -1 if the player carries none. */
	static int slot(LocalPlayer player, String block) {
		Inventory inventory = player.getInventory();
		if (is(inventory.getSelectedItem(), block)) return inventory.getSelectedSlot();
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			if (is(inventory.getItem(slot), block)) return slot;
		}
		return -1;
	}

	/** How many the player carries of each block that {@link Placing} can place. */
	static Map<String, Integer> all(LocalPlayer player) {
		Map<String, Integer> all = new LinkedHashMap<>();
		for (ItemStack item : player.getInventory().getNonEquipmentItems()) {
			if (item.getItem() instanceof BlockItem && !goesOnWater(item)) all.merge(id(item), item.getCount(), Integer::sum);
		}
		return all;
	}

	static boolean is(ItemStack item, String block) {
		return item.getItem() instanceof BlockItem && id(item).equals(block);
	}

	/** Vanilla: lily pads and frogspawn are not placed against a block, but where the player looks at water. */
	static boolean goesOnWater(ItemStack item) {
		return item.getItem() instanceof PlaceOnFluidBlockItem;
	}

	private static String id(ItemStack item) {
		return BuiltInRegistries.ITEM.getKey(item.getItem()).toShortString();
	}
}
