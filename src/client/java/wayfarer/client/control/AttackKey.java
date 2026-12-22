package wayfarer.client.control;

import net.minecraft.core.BlockPos;

/** The attack key as the AI holds it: for one game tick at a time and for one block only. Mixed into {@code Minecraft}. */
public interface AttackKey {
	/** Holds the key during the coming tick if the player then looks at {@code block}. */
	void wayfarer$attack(BlockPos block);

	/**
	 * Whether the last {@link #wayfarer$attack} met its block; otherwise something was in front of it, a screen was open, or
	 * the player was using an item.
	 */
	boolean wayfarer$attacked();
}
