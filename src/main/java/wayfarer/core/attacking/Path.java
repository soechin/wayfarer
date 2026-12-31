package wayfarer.core.attacking;

import wayfarer.core.nav.Stride.At;
import wayfarer.core.nav.Stride.Fell;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Where the player gets when they go on in one way.
 *
 * @param now    where they are
 * @param after  where they are after each tick
 * @param higher how much higher than now their feet are then, below 0 when they have come down
 * @param fell   the falls on that way that hurt
 */
record Path(At now, List<At> after, List<Double> higher, List<Fell> fell) {
	Path(At now, List<At> after, List<Double> higher) {
		this(now, after, higher, List.of());
	}

	/** On level ground. */
	Path(At now, List<At> after) {
		this(now, after, Collections.nCopies(after.size(), 0.0));
	}

	/** How far it looks ahead. */
	int ticks() {
		return after.size();
	}

	/** Where the player is after so many ticks, or now when that is over. */
	At at(int tick) {
		return tick <= 0 ? now : after.get(tick - 1);
	}

	double higher(int tick) {
		return tick <= 0 ? 0 : higher.get(tick - 1);
	}

	/** The same way when something holds the player up from that tick on. */
	Path heldFrom(int tick) {
		return tick > ticks() ? this : new Path(now, IntStream.rangeClosed(1, ticks()).mapToObj(t -> at(Math.min(t, tick - 1))).toList(), higher,
			fell.stream().filter(fall -> fall.tick() < tick).toList());
	}
}
