package wayfarer.core.mining;

import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.control.WaitLimits;

/** How far one call to mine has come, and when it has to end although some blocks are left. */
public final class MineProgress {
	/**
	 * Design choice: what is still going on then is stopped, because the reply has to come before the AI gives up waiting for it, which Claude
	 * Code does after 60 seconds when nobody has told it otherwise. Cost: a large tree takes several calls.
	 */
	public static final int MAX_TICKS = 55 * WaitLimits.SECOND;
	/**
	 * Design choice: no further block is begun then, which leaves 13 seconds to get down from a pillar and to pick up what lies around. Derived:
	 * to take away {@link MineRules#MAX_PILLAR} logs by hand takes 9 (vanilla: 3 each). Cost: a call that needs none of that ends sooner than it has to.
	 */
	static final int LAST_BLOCK = 42 * WaitLimits.SECOND;
	/**
	 * Design choice: what goes wrong is followed by another look at the world, but not for ever. Cost: where the server allows no digging at all,
	 * it takes this many blocks to find out.
	 */
	static final int MAX_FAILURES = 3;

	private int ticks;
	private int failures;
	private boolean late;

	/** Counts one more game tick; whether it is the last one there is. */
	public boolean tick() {
		return ++ticks >= MAX_TICKS;
	}

	/** Whether there is time for something that takes so many ticks. If not, nothing is begun any more. */
	public boolean hasTimeFor(int more) {
		late |= ticks >= LAST_BLOCK || ticks + more > MAX_TICKS;
		return !late;
	}

	/** Takes note of something that went wrong which should not have. */
	public void failed() {
		failures++;
	}

	/** Takes note of a block that is dug or placed, or a walk that got there, which makes up for what went wrong before. */
	public void worked() {
		failures = 0;
	}

	/**
	 * Why no further block may be begun, or null.
	 *
	 * @param outcome what comes of breaking the next one
	 * @param room    whether the inventory has room for what that drops
	 */
	public Stop stop(ToolChoice.Outcome outcome, boolean room) {
		if (outcome == ToolChoice.Outcome.NO_DROP) return Stop.NO_TOOL;
		if (outcome == ToolChoice.Outcome.WEARS_OUT) return Stop.TOOL_WEARS_OUT;
		if (!room) return Stop.INVENTORY_FULL;
		if (failures >= MAX_FAILURES) return Stop.STUCK;
		return hasTimeFor(0) ? null : Stop.TIME_UP;
	}
}
