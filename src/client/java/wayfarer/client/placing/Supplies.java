package wayfarer.client.placing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnFluidBlockItem;
import wayfarer.client.control.Hand;
import wayfarer.client.world.Carried;

import java.util.LinkedHashMap;
import java.util.Map;

/** The blocks the player carries or can take, by the id of the item without {@code minecraft:}. Client thread only. */
final class Supplies {
	private Supplies() {
	}

	/** What the player has to place the block with: what they carry, in creative mode also a new one, or nothing. */
	static ItemStack stack(LocalPlayer player, String block) {
		int slot = slot(player, block);
		if (slot >= 0) return player.getInventory().getItem(slot);
		return left(player, block) > 0 ? new ItemStack(Carried.item(block)) : ItemStack.EMPTY;
	}

	/** Takes that in hand, unless the player's hands are busy. */
	static void hold(LocalPlayer player, String block) {
		int slot = slot(player, block);
		if (slot >= 0) Hand.hold(player, slot);
		else Hand.take(player, stack(player, block));
	}

	/** How many the player can still place. */
	static int left(LocalPlayer player, String block) {
		return exists(player, block) ? Carried.toPlace(player, Carried.item(block)) : 0;
	}

	/** Whether there is such a block in this world. */
	static boolean exists(LocalPlayer player, String block) {
		return Carried.item(block) instanceof BlockItem item && Carried.exists(player, item);
	}

	/** The inventory slot to take the block from, the one in hand if possible, or -1 if the player carries none. */
	private static int slot(LocalPlayer player, String block) {
		return Carried.slot(player, item -> is(item, block));
	}

	/** How many the player carries of each block that {@link Placing} can place. */
	static Map<String, Integer> all(LocalPlayer player) {
		Map<String, Integer> all = new LinkedHashMap<>();
		for (ItemStack item : player.getInventory().getNonEquipmentItems()) {
			if (item.getItem() instanceof BlockItem && !goesOnWater(item)) all.merge(Carried.id(item.getItem()), item.getCount(), Integer::sum);
		}
		return all;
	}

	static boolean is(ItemStack item, String block) {
		return item.getItem() instanceof BlockItem && Carried.id(item.getItem()).equals(block);
	}

	/** Vanilla: lily pads and frogspawn are not placed against a block, but where the player looks at water. */
	static boolean goesOnWater(ItemStack item) {
		return item.getItem() instanceof PlaceOnFluidBlockItem;
	}
}
