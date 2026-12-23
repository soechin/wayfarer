package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The numbers the client gives its block changes, to tell whether the server has answered one. Until then the client shows
 * its own guess. Mixed into {@code ClientLevel}.
 */
public interface BlockChanges {
	/** The number of the last change sent to the server. */
	int wayfarer$lastSent();

	/** The number of the last change the server has answered; it has answered all before it, too. */
	int wayfarer$acknowledged();

	/**
	 * Remembers from now on what is at {@code pos} each time the server answers. It can change again before the next tick, as where
	 * water has been taken and flows back.
	 */
	void wayfarer$watch(BlockPos pos);

	/** What was at the watched place when the server answered last, or null if it has not since. */
	BlockState wayfarer$answered();
}
