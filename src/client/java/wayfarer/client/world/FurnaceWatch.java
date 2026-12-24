package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.smelting.FurnaceKind;
import wayfarer.core.smelting.FurnaceNews;
import wayfarer.core.smelting.FurnaceNews.Look;
import wayfarer.core.smelting.FurnaceNews.Place;

/** Sees from afar whether furnaces burn. Client thread only. */
public final class FurnaceWatch {
	private FurnaceWatch() {
	}

	/** Keeps {@code news} up to date every tick. */
	public static void register(FurnaceNews news) {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.player == null) news.forget();
			else news.see(mc.level.getGameTime(), place -> look(mc.level, mc.player, place));
		});
	}

	public static Place place(Level level, BlockPos pos) {
		return new Place(level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ());
	}

	private static Look look(ClientLevel level, LocalPlayer player, Place place) {
		BlockPos pos = new BlockPos(place.x(), place.y(), place.z());
		if (!place.equals(place(level, pos)) || !burnsOn(level, player, pos)) return Look.FAR;
		BlockState state = level.getBlockState(pos);
		if (FurnaceKind.of(BlockSurroundings.id(state)) == null) return Look.GONE;
		return state.getValue(AbstractFurnaceBlock.LIT) ? Look.BURNING : Look.OUT;
	}

	/**
	 * Whether the player is near enough for the furnace to go on. Vanilla: blocks work in the chunks within the simulation distance, and in
	 * one more around them ({@code DistanceManager.getPlayerTicketLevel}, {@code ChunkLevel.isBlockTicking}). Design choice: not to count that
	 * one. Cost: a furnace there is done earlier than the AI hears.
	 */
	private static boolean burnsOn(ClientLevel level, LocalPlayer player, BlockPos pos) {
		return level.isLoaded(pos) && ChunkPos.containing(pos).getChessboardDistance(player.chunkPosition()) <= level.getServerSimulationDistance();
	}
}
