package wayfarer.core.mining;

import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.road.CallTime;
import wayfarer.core.road.HelperBlocks;
import wayfarer.core.road.RoadProgress;

/** How far one call to mine has come, and when it has to end although some blocks are left. */
public final class MineProgress {
	/**
	 * Design choice: what is still going on then is stopped, because the reply has to come before the AI gives up waiting for it, which Claude
	 * Code does after 60 seconds when nobody has told it otherwise. Cost: a large tree takes several calls.
	 */
	public static final int MAX_TICKS = 55 * WaitLimits.SECOND;
	/**
	 * Design choice: no further block is begun then. That leaves 13 seconds to get down from a pillar and to pick up what lies around, less what the
	 * block takes that was begun right before, such as 3 for a log by hand. Derived: with a wooden pickaxe, to take away {@link HelperBlocks#MAX_PILLAR} blocks
	 * of cobbled deepslate, the slowest that a pillar can be made of, takes 8 (vanilla: hardness 3.5 in {@code Blocks} and speed 2 in {@code ToolMaterial}, so
	 * 53 ticks each), and about a second more with the pauses between them ({@code Digging.NEXT_BLOCK}). Dirt by hand takes 3 in all. Cost: a call that needs
	 * none of that ends sooner than it has to, and a player with cobblestone but no pickaxe can be left on the pillar, because each block takes them 10 seconds.
	 */
	static final int LAST_BLOCK = 42 * WaitLimits.SECOND;

	private final CallTime time = new CallTime(LAST_BLOCK, MAX_TICKS);
	private int failures;

	/** Counts one more game tick; whether it is the last one there is. */
	public boolean tick() {
		return time.tick();
	}

	/** Whether there is time for something that takes so many ticks. If not, nothing is begun any more. */
	public boolean hasTimeFor(int more) {
		return time.hasTimeFor(more);
	}

	/** Takes note of something that went wrong which should not have. */
	public void failed() {
		failures++;
	}

	/** Takes note of a block that is dug or placed, which makes up for what went wrong before. A walk does not: it only leads to the next try. */
	public void worked() {
		failures = 0;
	}

	/** Whether one thing after another went wrong. */
	public boolean isStuck() {
		return failures >= RoadProgress.MAX_FAILURES;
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
		if (isStuck()) return Stop.STUCK;
		return hasTimeFor(0) ? null : Stop.TIME_UP;
	}
}
