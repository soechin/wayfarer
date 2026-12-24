package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import wayfarer.core.observe.ItemList;
import wayfarer.core.observe.ItemList.Place;
import wayfarer.core.observe.WearNews;

import java.util.ArrayList;
import java.util.List;

/** Watches how what the player wears and holds wears out. Client thread only. */
public final class WearWatch {
	private WearWatch() {
	}

	/**
	 * Keeps {@code news} up to date every tick. To be called before a {@code PlayerControl} is made: actions end at the start of a tick,
	 * too, and what the AI is told with their reply must not be older than that. Otherwise it would hear of armor that was just changed.
	 * Cost: {@code get_status} reads the player between two ticks, so an event with it can be one use behind; the next one tells that.
	 */
	public static void register(WearNews news) {
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.player == null) news.forget();
			else news.see(used(mc.player));
		});
	}

	/**
	 * What the player wears, and what is in hand unless it is something to wear, which does not wear out there. Of what is in the off hand
	 * only a shield counts, because no tool uses anything else there.
	 */
	private static List<ItemList.Item> used(LocalPlayer player) {
		List<ItemList.Item> items = new ArrayList<>();
		ItemStack held = player.getMainHandItem();
		if (Carried.placeToWear(player, held) == null) items.add(Carried.listed(held, Place.IN_HAND));
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			items.add(Carried.listed(Carried.worn(player, slot), slot == EquipmentSlot.OFFHAND ? Place.OFFHAND : Place.WORN));
		}
		return items;
	}
}
