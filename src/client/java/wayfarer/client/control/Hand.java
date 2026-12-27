package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.world.Carried;

/** Takes things from the inventory in hand. Client thread only. */
public final class Hand {
	private static final String SCREEN = "the user has a screen open";
	/** Whether the last {@link #hold} or {@link #take} wanted something from outside the hotbar. */
	private static boolean outside;

	private Hand() {
	}

	/** What keeps the player from clicking, whatever they have in hand, or null. */
	public static String busy(LocalPlayer player) {
		return player.isUsingItem() ? "you are using an item, such as a shield" : null;
	}

	/** The same with what the last {@link #hold} was to take in hand. */
	public static String busyWithIt(LocalPlayer player) {
		return outside && showsItems() ? SCREEN : busy(player);
	}

	/** The same as {@link #busy} for a click that opens a screen: that would take the place of one that the player looks at. */
	public static String busyToOpen(LocalPlayer player) {
		return Minecraft.getInstance().gui.screen() != null ? SCREEN : busy(player);
	}

	/** Whether a screen is open in which the player may be moving items, such as their inventory or a chest, so that the AI moves none. */
	public static boolean showsItems() {
		return Minecraft.getInstance().gui.screen() instanceof MenuAccess<?>;
	}

	/**
	 * Takes what is in an inventory slot in hand. One outside the hotbar, or an empty one there for the bare hand, changes
	 * places with what is in the hotbar slot that vanilla picks: the first empty one, otherwise the first with nothing
	 * enchanted, both counted from the one in hand. Cost: what was there goes to the inventory. While the player uses an item it
	 * does nothing: no click counts then, and they may be eating. What is outside the hotbar stays there while a screen {@link #showsItems}.
	 *
	 * @return whether it is in hand now
	 */
	public static boolean hold(LocalPlayer player, int slot) {
		outside = !Inventory.isHotbarSlot(slot);
		if (busyWithIt(player) != null) return false;
		Inventory inventory = player.getInventory();
		int hotbar = slot;
		if (!Inventory.isHotbarSlot(slot)) {
			hotbar = inventory.getSuitableHotbarSlot();
			// As pressing a number key over the item in the inventory does. Vanilla: the menu numbers these slots like the
			// inventory (InventoryMenu.INV_SLOT_START).
			Minecraft.getInstance().gameMode.handleContainerInput(player.inventoryMenu.containerId, slot, hotbar, ContainerInput.SWAP, player);
		}
		inventory.setSelectedSlot(hotbar);
		return true;
	}

	/**
	 * Takes something in hand that the player does not carry, as from the inventory of the creative mode. Vanilla: the server puts it into the slot that the
	 * client names ({@code ServerGamePacketListenerImpl.handleSetCreativeModeSlot}). When {@link #hold} does nothing, this does nothing either.
	 *
	 * @param item what {@link Carried#slotForNew} has a slot for
	 */
	public static void take(LocalPlayer player, ItemStack item) {
		outside = true;
		if (busyWithIt(player) != null) return;
		int slot = Carried.slotForNew(player);
		player.getInventory().setItem(slot, item);
		Minecraft.getInstance().gameMode.handleCreativeModeItemAdd(item.copy(), Inventory.isHotbarSlot(slot) ? InventoryMenu.USE_ROW_SLOT_START + slot : slot);
		hold(player, slot);
	}
}
