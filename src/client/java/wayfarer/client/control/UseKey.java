package wayfarer.client.control;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The use key as the AI presses it: once, and only on one side of one block. Mixed into {@code Minecraft}. */
public interface UseKey {
	/**
	 * Presses the key in the coming tick if the player then looks at this side of {@code block}. Nothing happens when something
	 * is in front of it, a screen is open, or the player is using an item.
	 */
	void wayfarer$use(BlockPos block, Direction side);

	/** Whether the last press was made and sent to the server. */
	boolean wayfarer$used();
}
