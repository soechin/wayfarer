package wayfarer.client.control;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;

/** The use key as the AI presses it: once, and only on what it is meant for. Mixed into {@code Minecraft}. */
public interface UseKey {
	/**
	 * Presses the key in the coming tick if the player then looks at this side of {@code block}. Nothing happens when something
	 * is in front of it, a screen is open, or the player is using an item.
	 */
	void wayfarer$use(BlockPos block, Direction side);

	/** Presses the key in the coming tick if the crosshair is then on this very entity. Otherwise nothing happens, as above. */
	void wayfarer$use(Entity entity);

	/**
	 * Presses the key in the coming tick as if there were nothing in the crosshair, so that no chest opens and no mob is touched, but the
	 * item in hand is used. For one that looks for its target by itself, such as a bucket. Nothing happens when a screen is open, or the
	 * player is using an item.
	 */
	void wayfarer$useInHand();

	/** Whether the last press was made and sent to the server. */
	boolean wayfarer$used();
}
