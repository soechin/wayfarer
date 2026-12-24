package wayfarer.client.world;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.observe.BlockPlace;

/** Finds the blocks again that go on working when the player has left them. Client thread only. */
public final class BlockPlaces {
	private BlockPlaces() {
	}

	public static BlockPlace of(Level level, BlockPos pos) {
		return new BlockPlace(level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ());
	}

	/** What is there now, or null when the player is too far away to see it, and for it to go on. */
	static BlockState seen(ClientLevel level, LocalPlayer player, BlockPlace place) {
		BlockPos pos = new BlockPos(place.x(), place.y(), place.z());
		return place.equals(of(level, pos)) && worksOn(level, player, pos) ? level.getBlockState(pos) : null;
	}

	/**
	 * Whether the player is near enough for the block to go on. Vanilla: blocks work in the chunks within the simulation distance, and in
	 * one more around them ({@code DistanceManager.getPlayerTicketLevel}, {@code ChunkLevel.isBlockTicking}). Design choice: not to count that
	 * one. Cost: a furnace there is done earlier than the AI hears.
	 */
	private static boolean worksOn(ClientLevel level, LocalPlayer player, BlockPos pos) {
		return level.isLoaded(pos) && ChunkPos.containing(pos).getChessboardDistance(player.chunkPosition()) <= level.getServerSimulationDistance();
	}
}
