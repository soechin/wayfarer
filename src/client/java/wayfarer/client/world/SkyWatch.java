package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import wayfarer.core.observe.DayTime;
import wayfarer.core.observe.Sky;
import wayfarer.core.observe.SkyNews;

/** Reads the time of day and the weather. Client thread only. */
public final class SkyWatch {
	private SkyWatch() {
	}

	/** Keeps {@code news} up to date every tick. */
	public static void register(SkyNews news) {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null) news.forget();
			else news.see(sky(mc.level));
		});
	}

	/** Null outside the overworld. */
	public static Sky sky(ClientLevel level) {
		if (!level.dimension().equals(Level.OVERWORLD)) return null;
		return new Sky(DayTime.at(level.getOverworldClockTime()),
			level.isThundering() ? Sky.Weather.THUNDER : level.isRaining() ? Sky.Weather.RAIN : Sky.Weather.CLEAR);
	}
}
