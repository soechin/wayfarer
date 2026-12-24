package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.smelting.FurnaceKind;
import wayfarer.core.smelting.FurnaceNews;
import wayfarer.core.smelting.FurnaceNews.Look;

/** Sees from afar whether furnaces burn. Client thread only. */
public final class FurnaceWatch {
	private FurnaceWatch() {
	}

	/** Keeps {@code news} up to date every tick. */
	public static void register(FurnaceNews news) {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.player == null) news.forget();
			else news.see(mc.level.getGameTime(), place -> look(BlockPlaces.seen(mc.level, mc.player, place)));
		});
	}

	/** @param state what is there, or null when that is too far away */
	private static Look look(BlockState state) {
		if (state == null) return Look.FAR;
		if (FurnaceKind.of(BlockSurroundings.id(state)) == null) return Look.GONE;
		return state.getValue(AbstractFurnaceBlock.LIT) ? Look.BURNING : Look.OUT;
	}
}
