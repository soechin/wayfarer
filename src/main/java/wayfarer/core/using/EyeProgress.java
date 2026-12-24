package wayfarer.core.using;

import wayfarer.core.control.WaitLimits;

/** Follows an ender eye that was thrown, one game tick at a time, until it is known what has become of it. */
public final class EyeProgress {
	/** What the player sees of the eye. */
	public enum Eye {
		/**
		 * One fewer is carried, but no eye is there. Vanilla: the server does not show it before the chunk is loaded
		 * ({@code PersistentEntitySectionManager}), such as right after the player has come from far away. Waited for like any answer of the server.
		 */
		UNSEEN(WaitLimits.UNCONFIRMED),
		/** Vanilla: for 80 ticks ({@code EyeOfEnder.tick}). As with any answer of the server, a lag of some seconds is waited for. */
		FLYING(80 + WaitLimits.UNCONFIRMED),
		/**
		 * It is gone, and no item is there, or no longer. Design choice: vanilla puts the item there in the same tick, so half a second is enough
		 * for it to arrive. Cost: when it takes longer, the eye counts as broken.
		 */
		GONE(WaitLimits.SECOND / 2),
		/** It falls down as an item, or slides. Design choice: as long as it takes for 44 blocks. Cost: after a deeper fall it is told where it was then. */
		FALLING(WaitLimits.BLOCKED),
		/**
		 * It lies on the ground. Design choice: watched for half a second more, because it can lie where it is destroyed. Vanilla: an item has
		 * 5 health ({@code ItemEntity.DEFAULT_HEALTH}), and fire or a cactus takes 1 in each tick. Cost: every reply comes that much later.
		 */
		LYING(WaitLimits.SECOND / 2),
		/** The player has it again. */
		SETTLED(0);

		/** The most game ticks that this is waited for to change. */
		private final int most;

		Eye(int most) {
			this.most = most;
		}
	}

	/** Derived: the most game ticks from the first {@link #over} until it is. It can be gone twice: before the item is there, and once that is destroyed. */
	public static final int MAX_TICKS = Eye.UNSEEN.most + Eye.FLYING.most + 2 * Eye.GONE.most + Eye.FALLING.most + Eye.LYING.most
		+ Eye.SETTLED.most + 1;

	private Eye last;
	private int waited;

	/** Whether there is nothing more to wait for, from what the player sees in this tick. */
	public boolean over(Eye eye) {
		if (eye != last) waited = 0;
		last = eye;
		return ++waited > eye.most;
	}
}
