package wayfarer.client.control;

import net.minecraft.core.BlockPos;

/**
 * The attack key as the AI holds it: for one game tick at a time and for one block only. What it did can be asked in the tick
 * after that. Mixed into {@code Minecraft}.
 */
public interface AttackKey {
	/** Holds the key during the coming tick if the player then looks at {@code block}. */
	void wayfarer$attack(BlockPos block);

	/**
	 * Forgets what the last {@link #wayfarer$attack} did. Otherwise a block that is begun in the same tick in which the one before is
	 * done would count as broken from the start.
	 */
	void wayfarer$forget();

	/**
	 * Whether the last {@link #wayfarer$attack} met its block; otherwise something was in front of it, a screen was open, or
	 * the player was using an item.
	 */
	boolean wayfarer$attacked();

	/**
	 * Whether it broke the block on the client. A server that is near may have put the block back since: its answer arrives
	 * before the next tick.
	 */
	boolean wayfarer$broke();
}
