package wayfarer.client.mixin;

import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads in which chunk a player is whom the locator bar shows and whose block the server does not tell. */
@Mixin(targets = "net.minecraft.world.waypoints.TrackedWaypoint$ChunkWaypoint")
public interface WaypointChunkAccessor {
	@Accessor("chunkPos")
	ChunkPos wayfarer$chunk();
}
