package wayfarer.core.breaking;

import wayfarer.core.control.WaitLimits;

/**
 * Follows the breaking of one block, one game tick at a time: from the first hit until the server has confirmed that the
 * block is gone. The client removes the block on its own first, and the server may put it back.
 */
public final class BreakProgress {
	/**
	 * Design choice: a block that takes longer, such as deepslate ore with a wooden pickaxe in water, is not worth it. Cost:
	 * the AI has to get a better tool or stand elsewhere first.
	 */
	public static final int MAX_SECONDS = 30;
	static final int MAX_HITTING = MAX_SECONDS * WaitLimits.SECOND;
	/** Design choice: a margin on top of the calculated time, for a server that answers late. Not measured. */
	static final int PUT_BACK_MARGIN = WaitLimits.SECOND;

	public enum State {
		/** Keep hitting the block. */
		HITTING,
		/** The block is gone on the client; wait for the server. */
		CONFIRMING,
		/** The server says the block is gone. */
		BROKEN,
		/** The hits have not met the block for a while: something is in the way. */
		BLOCKED,
		/** Still not broken after {@link #MAX_SECONDS}. */
		TOO_LONG,
		/** The server put the block back and does not break it later either. */
		PUT_BACK,
		/** The server did not answer. */
		UNCONFIRMED
	}

	private final int estimate;
	private int hitting;
	private int blocked;
	private int waited;
	private int back;
	private boolean leftOff;
	/** The number of the last change sent to the server when the block went away, or -1 while it is still being hit. */
	private int sent = -1;

	/** @param estimate the game ticks that breaking the block should take, see {@link #ticks} */
	public BreakProgress(int estimate) {
		this.estimate = estimate;
	}

	/** Derived: the game ticks until a block is broken that loses {@code progress} of itself in each. */
	public static int ticks(float progress) {
		return (int) Math.ceil(1 / progress);
	}

	/** Whether a block that takes this many game ticks is worth starting on. */
	public static boolean tooSlow(int estimate) {
		return estimate > MAX_HITTING;
	}

	/** To be called when the player had to stop hitting the block for a moment. Vanilla: it is whole again then ({@code MultiPlayerGameMode.stopDestroyBlock}). */
	public void leaveOff() {
		leftOff |= hitting();
	}

	/** Whether that has happened, so that breaking it has taken longer than it should. */
	public boolean hasLeftOff() {
		return leftOff;
	}

	/** Whether the block has to be hit still, rather than the server waited for. */
	public boolean hitting() {
		return sent < 0;
	}

	/** Derived: the most game ticks from the first {@link #tick} to a final state. */
	public int maxTicks() {
		return MAX_HITTING + WaitLimits.UNCONFIRMED + maxBack() + 1;
	}

	/**
	 * Vanilla: a server that is behind the client when the client is done puts the block back, goes on breaking it by itself
	 * and removes it later ({@code ServerPlayerGameMode.hasDelayedDestroy}). Derived: it needs at most the whole breaking time
	 * again if it runs at half speed or faster.
	 */
	private int maxBack() {
		return estimate + PUT_BACK_MARGIN;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param hit          whether the last tick's hit met the block
	 * @param broke        whether that hit broke the block on the client; the server may have put it back already
	 * @param gone         whether the block is gone in the client's world
	 * @param lastSent     the number of the last block change the client sent to the server
	 * @param acknowledged the number of the last block change the server has answered
	 */
	public State tick(boolean hit, boolean broke, boolean gone, int lastSent, int acknowledged) {
		if (hitting()) {
			if (!broke && !gone) return hit(hit);
			sent = lastSent;
		}
		if (acknowledged < sent) return ++waited > WaitLimits.UNCONFIRMED ? State.UNCONFIRMED : State.CONFIRMING;
		if (gone) return State.BROKEN;
		return ++back > maxBack() ? State.PUT_BACK : State.CONFIRMING;
	}

	/**
	 * What the player was doing, for the AI, when the action ends early in this state. The server nearly always breaks a block that is gone
	 * on the client, or goes on breaking it by itself.
	 */
	public static String soFar(String doing, State state) {
		return doing + (state == State.CONFIRMING || state == State.UNCONFIRMED ? ", after the last hit, which the server had not confirmed yet" : "");
	}

	private State hit(boolean hit) {
		blocked = hit ? 0 : blocked + 1;
		if (blocked > WaitLimits.BLOCKED) return State.BLOCKED;
		return ++hitting > MAX_HITTING ? State.TOO_LONG : State.HITTING;
	}
}
