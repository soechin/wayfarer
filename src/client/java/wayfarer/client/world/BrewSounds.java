package wayfarer.client.world;

import net.minecraft.core.BlockPos;

import java.util.Set;

/** Which brewing stands the player has heard, as they are done. Mixed into {@code ClientLevel}. */
public interface BrewSounds {
	/** Where they are, each since the last call. */
	Set<BlockPos> wayfarer$takeBrewed();
}
