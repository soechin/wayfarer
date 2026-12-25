package wayfarer.core.items;

import wayfarer.core.control.WaitLimits;

import java.util.EnumMap;
import java.util.Map;

/** Follows an item that comes to the player, such as a catch, one game tick at a time, until it is known where it is. */
public final class ArrivalProgress {
	/** What the player sees of it. */
	public enum Seen {
		/**
		 * There is nothing. Vanilla: the server sends the catch before it takes the bobber away ({@code FishingHook.retrieve}). But a player who
		 * rides has it in that very tick, because they pick up what is near what they ride, too ({@code Player.aiStep}), and then only the inventory
		 * shows it, as with {@link #GONE}. Design choice: as long as for that. Cost: a line without a catch is answered half a second later.
		 */
		NOTHING(WaitLimits.SECOND / 2),
		/**
		 * It flies toward the player, or floats. Design choice: 3 seconds. Derived: a catch from 12 blocks away flies for about half a second, with a
		 * tenth of the way in the first tick ({@code FishingHook.retrieve}). Cost: with every item that ends up in water, the player waits that long.
		 */
		MOVING(WaitLimits.BLOCKED),
		/** It lies on the ground. Design choice: watched for some ticks more, because the player can still pick it up. Cost: as many ticks. */
		LYING(5),
		/**
		 * It is gone. Vanilla: the server tells of the inventory in its next tick ({@code ServerPlayer.tick}). Design choice: half a second is enough
		 * for that. Cost: when it takes longer, the item counts as lost.
		 */
		GONE(WaitLimits.SECOND / 2),
		/** The player has it. */
		CARRIED(0);

		/** The most game ticks that this is waited for to change. */
		private final int most;

		Seen(int most) {
			this.most = most;
		}
	}

	/** Derived: the most game ticks from the first {@link #over} until it is. */
	public static final int MAX_TICKS = Seen.NOTHING.most + Seen.MOVING.most + Seen.LYING.most + Seen.GONE.most + 1;

	/** How long each was seen in all: an item can lie for a moment and go on. */
	private final Map<Seen, Integer> ticks = new EnumMap<>(Seen.class);

	/** Whether there is nothing more to wait for, from what the player sees in this tick. */
	public boolean over(Seen seen) {
		return ticks.merge(seen, 1, Integer::sum) > seen.most;
	}
}
