package wayfarer.core.attacking;

import wayfarer.core.nav.Stride.At;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Where the player gets when they go on in one way.
 *
 * @param now   where they are
 * @param after where they are after each tick
 */
record Path(At now, List<At> after) {
	/** How far it looks ahead. */
	int ticks() {
		return after.size();
	}

	/** Where the player is after so many ticks, or now when that is over. */
	At at(int tick) {
		return tick <= 0 ? now : after.get(tick - 1);
	}

	/** The same way when something holds the player up from that tick on. */
	Path heldFrom(int tick) {
		return tick > ticks() ? this : new Path(now, IntStream.rangeClosed(1, ticks()).mapToObj(t -> at(Math.min(t, tick - 1))).toList());
	}
}
