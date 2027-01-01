package wayfarer.core.fishing;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.fishing.FishRules.Choice;
import wayfarer.core.items.ArrivalProgress;
import wayfarer.core.others.Matter;
import wayfarer.core.result.ToolResult;

/** How long one call goes on fishing. */
public final class FishProgress {
	/** Design choice: as long as a call may take. Cost: for many catches the AI has to call several times. */
	public static final int MAX_TICKS = WaitLimits.LONGEST_CALL;
	/** Derived: when the line is reeled in now, whatever is on it, and what comes out of the water is followed, the reply comes in time. */
	static final int BRING_IN = MAX_TICKS - CastProgress.REEL_TICKS - ArrivalProgress.MAX_TICKS;
	/**
	 * Derived: a cast that begins now is out by {@link #BRING_IN}, however long the player and the server take. Vanilla: without an enchantment and
	 * without rain no fish bites in the first 6 seconds ({@code FishingHook.catchingFish}: at least 100 ticks until one comes, and 20 until it
	 * bites), so one that begins later would be in vain, too. Cost: with either, a catch can be missed at the very end of a call.
	 */
	static final int LAST_CAST = BRING_IN - CastProgress.CAST_TICKS;

	private static final String AGAIN = "call fish again";

	private final int count;
	private int ticks;
	private boolean windsUp;

	/** @param count how many catches are wanted */
	public FishProgress(int count) {
		this.count = count;
	}

	/** Counts one more game tick. */
	public void tick() {
		ticks++;
	}

	/** There is no further cast, because something has happened that the AI decides about first. */
	public void windUp() {
		windsUp = true;
	}

	/** Whether the line has to come in now, whatever is on it. */
	public boolean late() {
		return windsUp || ticks >= BRING_IN;
	}

	/**
	 * The reply when there is no further cast, or null when there is one.
	 *
	 * @param free how many inventory slots are empty. Cost: with none, more of a fish that the player has a stack of would still have room
	 * @param uses how often the rod in hand can still be used, or null
	 */
	public ToolResult end(Catches catches, int free, Choice rod, Integer uses) {
		if (catches.items().count() >= count) return catches.told(uses, null, null);
		if (windsUp) return catches.told(uses, Matter.STOPPED, Matter.first(AGAIN));
		if (ticks >= LAST_CAST) return catches.told(uses, "time_up", AGAIN + " to go on");
		if (free == 0) return catches.items().count() == 0 ? FishRules.noRoom() : catches.told(uses, "inventory_full", FishRules.noRoom().hint());
		if (rod.answer() != null) return catches.items().count() == 0 ? rod.answer() : catches.told(uses, "no_rod", rod.answer().hint() + ", then call fish again");
		return null;
	}
}
