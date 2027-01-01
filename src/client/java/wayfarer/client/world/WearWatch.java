package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import wayfarer.core.control.Notice;
import wayfarer.core.hud.HudText;
import wayfarer.core.observe.ItemList;
import wayfarer.core.observe.ItemList.Place;
import wayfarer.core.observe.WearNews;
import wayfarer.core.observe.WearWarning;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Watches how what the player wears and holds wears out. Client thread only. */
public final class WearWatch {
	private WearWatch() {
	}

	/**
	 * Keeps {@code news} up to date every tick, and tells the player with {@code notice} when something is about to break. To be called
	 * before a {@code PlayerControl} is made: actions end at the start of a tick, too, and what the AI is told with their reply must not be older than that. Otherwise it would hear of armor that was just changed.
	 * Cost: {@code get_status} reads the player between two ticks, so an event with it can be one use behind; the next one tells that.
	 *
	 * @param shown whether the HUD line shows a notice now, unless the HUD is hidden
	 */
	public static void register(WearNews news, Notice notice, BooleanSupplier shown) {
		WearWarning warning = new WearWarning();
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.player == null) {
				news.forget();
				warning.forget();
				return;
			}
			List<WearNews.Used> used = used(mc.player);
			news.see(used);
			ItemList.Item worn = warning.see(used.stream().map(WearNews.Used::item).toList(), shown.getAsBoolean() && !mc.gui.hud.isHidden());
			if (worn != null) notice.tell(HudText.WEARS_OUT.of(Names.of(Carried.item(worn.id())), String.valueOf(worn.uses())));
		});
	}

	/**
	 * What the player wears, and what is in hand unless it is something to wear, which does not wear out there. Of what is in the off hand
	 * only a shield counts, because no tool uses anything else there.
	 */
	private static List<WearNews.Used> used(LocalPlayer player) {
		List<WearNews.Used> items = new ArrayList<>();
		ItemStack held = player.getMainHandItem();
		if (Carried.placeToWear(player, held) == null) items.add(used(held, Place.IN_HAND));
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			items.add(used(Carried.worn(player, slot), slot == EquipmentSlot.OFFHAND ? Place.OFFHAND : Place.WORN));
		}
		return items;
	}

	private static WearNews.Used used(ItemStack stack, Place place) {
		return new WearNews.Used(Carried.listed(stack, place), stack.getMaxDamage());
	}
}
