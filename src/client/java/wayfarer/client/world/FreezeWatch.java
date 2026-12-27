package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import wayfarer.core.observe.FreezeNews;

/** Watches whether the world stands still. Client thread only. */
public final class FreezeWatch {
	private FreezeWatch() {
	}

	/** Keeps {@code news} up to date every tick. The server tells every player when that changes ({@code ClientboundTickingStatePacket}). */
	public static void register(FreezeNews news) {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null) news.forget();
			else news.see(mc.level.tickRateManager().isFrozen());
		});
	}
}
