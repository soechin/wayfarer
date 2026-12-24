package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.brewing.BrewNews;
import wayfarer.core.brewing.BrewNews.Look;
import wayfarer.core.observe.BlockPlace;

/** Hears from afar when brewing stands are done, and sees whether they are still there. Client thread only. */
public final class BrewWatch {
	/**
	 * How far the player hears a brewing stand, in blocks. Vanilla: the server tells those within 64 blocks of its corner
	 * ({@code ServerLevel.levelEvent}). Design choice: four blocks less, because the server learns a moment later where the player is. Cost: from
	 * there to 64 blocks away, one from which something was taken out counts as done.
	 */
	private static final int HEARING = 60;

	private BrewWatch() {
	}

	/** Keeps {@code news} up to date every tick. */
	public static void register(BrewNews news) {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.player == null) {
				news.forget();
				return;
			}
			((BrewSounds) mc.level).wayfarer$takeBrewed().forEach(pos -> news.heard(BlockPlaces.of(mc.level, pos)));
			news.see(mc.level.getGameTime(), place -> look(mc.level, mc.player, place));
		});
	}

	private static Look look(ClientLevel level, LocalPlayer player, BlockPlace place) {
		BlockState state = BlockPlaces.seen(level, player, place);
		if (state == null) return Look.FAR;
		if (!state.is(Blocks.BREWING_STAND)) return Look.GONE;
		return player.distanceToSqr(place.x(), place.y(), place.z()) < HEARING * HEARING ? Look.NEAR : Look.UNHEARD;
	}
}
