package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;

/** Takes things from the inventory in hand. Client thread only. */
public final class Hand {
	private Hand() {
	}

	/** What keeps the player from clicking with something in hand, or null. */
	public static String busy(LocalPlayer player) {
		if (Minecraft.getInstance().gui.screen() != null) return "the player has a screen open";
		return player.isUsingItem() ? "the player is using an item, such as a shield" : null;
	}

	/**
	 * Takes what is in an inventory slot in hand. One outside the hotbar, or an empty one there for the bare hand, changes
	 * places with what is in the hotbar slot that vanilla picks: the first empty one, otherwise the first with nothing
	 * enchanted, both counted from the one in hand. Cost: what was there goes to the inventory. While a screen is open or the
	 * player uses an item it does nothing: no click counts then, and the player may be moving items or eating.
	 */
	public static void hold(LocalPlayer player, int slot) {
		if (busy(player) != null) return;
		Inventory inventory = player.getInventory();
		int hotbar = slot;
		if (!Inventory.isHotbarSlot(slot)) {
			hotbar = inventory.getSuitableHotbarSlot();
			// As pressing a number key over the item in the inventory does. Vanilla: the menu numbers these slots like the
			// inventory (InventoryMenu.INV_SLOT_START).
			Minecraft.getInstance().gameMode.handleContainerInput(player.inventoryMenu.containerId, slot, hotbar, ContainerInput.SWAP, player);
		}
		inventory.setSelectedSlot(hotbar);
	}
}
