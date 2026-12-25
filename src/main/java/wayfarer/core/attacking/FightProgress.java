package wayfarer.core.attacking;

import wayfarer.core.control.WaitLimits;

/** Follows a fight, one game tick at a time, and tells when to give it up. */
public final class FightProgress {
	public enum State {
		/** Go on, and hit when a mob is in reach and {@link #mayHit}. */
		FIGHTING,
		/** No mob has come into reach for a while. */
		NONE_CAME,
		/** Something like an arrow has hurt the player, who gets neither to where it came from nor behind something. */
		HURT_FROM_AFAR,
		/** No click was possible for a while. */
		BLOCKED,
		/** Several hits in a row did nothing. */
		NO_EFFECT,
		/** It has taken too long. */
		TOO_LONG
	}

	/** What became of the click that the last tick was to make. */
	public enum Click {
		/** There was none to make. */
		NONE,
		/** Something was in the way of it. */
		MISSED,
		SENT
	}

	/**
	 * How long to wait for a mob to come into reach. Design choice: a zombie walks about 23 blocks in this time (derived from its speed of 2.3
	 * blocks a second), so one that is after the player and near enough to be told of gets there. Cost: the player waits this long for one that
	 * cannot reach them.
	 */
	static final int COMING = 10 * WaitLimits.SECOND;
	/**
	 * Design choice: the answer to a hit takes one round trip, estimated well below a second on a server that can be played on. Cost: when
	 * it takes longer, the player hits less often.
	 */
	static final int REACTION = WaitLimits.SECOND;
	/** Design choice: a hit can miss when the mob moves at that moment, but not so often in a row. Cost: 5 seconds against a mob that nothing hurts. */
	static final int MOST_WITHOUT_EFFECT = 5;
	/**
	 * Design choice: a mob that takes longer has far more health than the weapon is good for. Cost: such a fight needs another call. Only for a fight
	 * that the AI has asked for and waits for.
	 */
	public static final int MAX_TICKS = 60 * WaitLimits.SECOND;

	private final boolean mayEnd;
	private int ticks;
	private int blocked;
	private int away;
	private boolean waiting;
	private int waited;
	private int withoutEffect;

	/**
	 * @param mayEnd whether it is {@link State#TOO_LONG} after {@link #MAX_TICKS}. Not when the player defends themselves: whoever stops among mobs that
	 *               are still after them stands there and dies.
	 */
	public FightProgress(boolean mayEnd) {
		this.mayEnd = mayEnd;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param reacted whether the mob that was clicked on last shows that it is hurt
	 * @param inReach whether a mob can be hit now
	 * @param coming  whether to reckon with one that is out of reach, because it comes, or the player goes to it or gets away from it
	 * @param shot    whether something like an arrow has hurt the player
	 */
	public State tick(Click click, boolean reacted, boolean inReach, boolean coming, boolean shot) {
		if (mayEnd && ++ticks >= MAX_TICKS) return State.TOO_LONG;
		if (click == Click.MISSED && ++blocked > WaitLimits.BLOCKED) return State.BLOCKED;
		if (click == Click.SENT) {
			blocked = 0;
			waiting = true;
			waited = 0;
		}
		if (waiting && reacted) {
			waiting = false;
			withoutEffect = 0;
		} else if (waiting && ++waited > REACTION) {
			waiting = false;
			if (++withoutEffect >= MOST_WITHOUT_EFFECT) return State.NO_EFFECT;
		}
		if (inReach) {
			away = 0;
			return State.FIGHTING;
		}
		if (shot && !coming) return State.HURT_FROM_AFAR;
		return ++away > COMING ? State.NONE_CAME : State.FIGHTING;
	}

	/** Whether the last hit has been answered, so that the next one is not wasted. */
	public boolean mayHit() {
		return !waiting;
	}
}
