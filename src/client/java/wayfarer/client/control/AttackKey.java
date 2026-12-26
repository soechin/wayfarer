package wayfarer.client.control;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/**
 * The attack key as the AI holds it: for one game tick at a time and for one block or entity only. What it did can be asked in the
 * tick after that. Mixed into {@code Minecraft}.
 */
public interface AttackKey {
	/** Holds the key during the coming tick if the player then looks at {@code block}. */
	void wayfarer$attack(BlockPos block);

	/** Presses the key in the coming tick if the crosshair is then on this very entity. Otherwise nothing happens. */
	void wayfarer$attack(Entity entity);

	/** The same for an {@link Aside}: it comes before the others, and what they did can still be asked after it. */
	void wayfarer$hitBack(Entity entity);

	/** Whether this is what {@link #wayfarer$hitBack} has clicked on last. */
	boolean wayfarer$hasHitBack(Entity entity);

	/**
	 * Forgets what the last {@link #wayfarer$attack} did. Otherwise a block that is begun in the same tick in which the one before is
	 * done would count as broken from the start.
	 */
	void wayfarer$forget();

	/**
	 * Whether the last {@link #wayfarer$attack} met its block or entity; otherwise something was in front of it, or the player was
	 * using an item.
	 */
	boolean wayfarer$attacked();

	/**
	 * Whether it broke the block on the client. A server that is near may have put the block back since: its answer arrives
	 * before the next tick.
	 */
	boolean wayfarer$broke();
}
