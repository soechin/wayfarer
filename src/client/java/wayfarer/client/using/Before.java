package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import wayfarer.client.world.Carried;

/**
 * How many of the item in hand the player carried at the click.
 *
 * @param update the number of what the server had told last about the inventory
 */
record Before(LocalPlayer player, Item item, int count, int update) {
	static Before of(LocalPlayer player, Item item) {
		return new Before(player, item, Carried.count(player, item), player.inventoryMenu.getStateId());
	}

	/**
	 * Whether one was used up, and that by the server. More of it proves nothing: the player can have picked some up. Vanilla: the client
	 * fills the bucket and feeds a young animal by itself first, and the server then tells what is in the slot. In creative mode nothing
	 * is used up, so there is nothing to tell by.
	 */
	boolean usedUp() {
		return player.hasInfiniteMaterials() || player.inventoryMenu.getStateId() != update && fewer();
	}

	/** Whether there is less of it now, be it only on the client. */
	boolean fewer() {
		return Carried.count(player, item) < count;
	}
}
