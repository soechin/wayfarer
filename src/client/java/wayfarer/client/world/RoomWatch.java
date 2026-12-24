package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import wayfarer.core.observe.RoomNews;

/** Watches whether the inventory has an empty slot. Client thread only. */
public final class RoomWatch {
	/**
	 * Vanilla: the server counts how often it has told what is in the inventory, beginning with 1, and the client begins with 0
	 * ({@code AbstractContainerMenu.incrementStateId}, {@code initializeContents}). After 32767 it begins again, and until the next change
	 * nothing is seen.
	 */
	private static final int NOT_TOLD_YET = 0;

	private RoomWatch() {
	}

	/**
	 * Keeps {@code news} up to date every tick, at its start for the reason given at {@link WearWatch#register}. On entering a world or
	 * another dimension, and after a respawn, the inventory looks empty until the server says what is in it; that does not count. Neither
	 * does the slot of a thing that lies in a block, such as an enchanting table, while its screen is open: it mostly comes back.
	 */
	public static void register(RoomNews news) {
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.player == null) news.forget();
			else if (mc.player.containerMenu == mc.player.inventoryMenu && mc.player.inventoryMenu.getStateId() != NOT_TOLD_YET) {
				news.see(Carried.free(mc.player));
			}
		});
	}
}
