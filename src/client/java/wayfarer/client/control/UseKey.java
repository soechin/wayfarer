package wayfarer.client.control;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;

/** The use key as the AI presses it: once, and only on what it is meant for; to eat, it is held. Mixed into {@code Minecraft}. */
public interface UseKey {
	/**
	 * Presses the key in the coming tick if the player then looks at this side of {@code block}. Nothing happens when something
	 * is in front of it, or the player is using an item. What opens a screen is not to be clicked on while the player looks at another one, see
	 * {@link Hand#busyToOpen}.
	 */
	void wayfarer$use(BlockPos block, Direction side);

	/** Presses the key in the coming tick if the crosshair is then on this very entity. Otherwise nothing happens, as above. */
	void wayfarer$use(Entity entity);

	/**
	 * Presses the key in the coming tick as if there were nothing in the crosshair, so that no chest opens and no mob is touched, but the
	 * item in hand is used. For one that looks for its target by itself, such as a bucket. Nothing happens when the player is
	 * using an item.
	 */
	void wayfarer$useInHand();

	/** The same with what is in the off hand, such as a shield. */
	void wayfarer$useOffHand();

	/** How many clicks on entities were sent to the server until now, also by the player. */
	int wayfarer$entityClicks();

	/** Whether the last press was made and sent to the server. */
	boolean wayfarer$used();

	/**
	 * Holds the key during the coming tick, so that the player goes on using the item they are using, such as food. It begins nothing: when
	 * that is eaten, there is no second one and no click on what is in the crosshair.
	 */
	void wayfarer$hold();

	/**
	 * Lets go of the key at once, so that the food in use is not eaten. Without {@link #wayfarer$hold} that happens in the coming tick. A bow that the AI has
	 * drawn does not shoot then, but is put down, so that no arrow flies when an action ends for whatever reason. For that there is {@link #wayfarer$loose}.
	 */
	void wayfarer$letGo();

	/** Lets go of the key at once and shoots with that the bow in use. */
	void wayfarer$loose();

	/** Whether the AI has begun to use the item that the player uses now, and not the player themselves. */
	boolean wayfarer$hasBegun();
}
