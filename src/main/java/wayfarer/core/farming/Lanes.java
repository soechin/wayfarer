package wayfarer.core.farming;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * The order in which a player goes over a field: up one lane and down the next one, along its longer side and from the corner where they are. So they
 * never walk back over what is done.
 */
public final class Lanes {
	/**
	 * Derived: whoever stands in the middle of 3 by 3 blocks is right beside all of them, the farthest is a corner with its middle 1.41 blocks away. So they do
	 * these without a step, and what drops comes to them.
	 */
	private static final int WIDTH = 3;

	/** A piece of a lane that is as long as it is wide, or less at an edge of the field. */
	public record Patch(Box ground) {
		/** The block to stand on to get at all of it. */
		public Pos middle() {
			return new Pos((ground.x1() + ground.x2()) / 2, ground.y1(), (ground.z1() + ground.z2()) / 2);
		}

		/** Whether that block is one of its ground. */
		public boolean has(Pos pos) {
			return pos.x() >= ground.x1() && pos.x() <= ground.x2() && pos.z() >= ground.z1() && pos.z() <= ground.z2();
		}
	}

	private record Cut(int from, int to) {
	}

	private final List<Patch> patches = new ArrayList<>();
	/** The one that the player has got to. */
	private int at;

	/** @param from where the player is when they begin */
	public Lanes(Box ground, Pos from) {
		boolean alongX = ground.x2() - ground.x1() >= ground.z2() - ground.z1();
		List<Cut> x = cuts(ground.x1(), ground.x2(), from.x());
		List<Cut> z = cuts(ground.z1(), ground.z2(), from.z());
		List<Cut> along = alongX ? x : z;
		for (Cut lane : alongX ? z : x) {
			for (Cut piece : along) {
				Cut inX = alongX ? piece : lane;
				Cut inZ = alongX ? lane : piece;
				patches.add(new Patch(new Box(inX.from(), ground.y1(), inZ.from(), inX.to(), ground.y1(), inZ.to())));
			}
			along = along.reversed();
		}
	}

	/** One side cut into pieces, from the end on that is nearer to the player. */
	private static List<Cut> cuts(int low, int high, int player) {
		List<Cut> cuts = new ArrayList<>();
		if (Math.abs((long) player - low) <= Math.abs((long) player - high)) {
			for (int from = low; from <= high; from += WIDTH) cuts.add(new Cut(from, Math.min(from + WIDTH - 1, high)));
		} else {
			for (int to = high; to >= low; to -= WIDTH) cuts.add(new Cut(Math.max(to - WIDTH + 1, low), to));
		}
		return cuts;
	}

	/**
	 * Where to go on: the first one from the last one on, and when there is none any more, the nearest one of those before.
	 *
	 * @param open  whether there is something to do; there is at least one like that
	 * @param place where the player is
	 */
	public Patch next(Predicate<Patch> open, Pos place) {
		Patch next = patches.stream().skip(at).filter(open).findFirst()
			.orElseGet(() -> patches.stream().filter(open).min(Comparator.comparingDouble(patch -> place.distance(patch.middle()))).orElseThrow());
		at = patches.indexOf(next);
		return next;
	}
}
