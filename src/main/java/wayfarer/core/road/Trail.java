package wayfarer.core.road;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * The places of a way, from the last one back to where it began, each with the blocks that matter for it. It finds the places near some block without
 * looking at all of them: it knows a box around each stretch of the way, and skips the stretches that are somewhere else.
 *
 * <p>Two stretches of the same length and the place after them become one, so a way twice as long has one or two more of them. A way never changes, so
 * several can go on from the same place. The method is that of E. W. Myers, "An applicative random-access stack" (1983).
 */
final class Trail<T> {
	private final T last;
	private final Trail<T> before;
	/** The way until the stretch that ends with the last place, or null when that stretch is all of it. */
	private final Trail<T> beforeStretch;
	/** How many places the stretch has. */
	private final int length;
	/** Around all blocks of its places. */
	private final Box around;

	/**
	 * @param before the way until then, or null at its beginning
	 * @param last   the place that comes next
	 * @param blocks those that matter for this place, at least one
	 */
	Trail(Trail<T> before, T last, List<Pos> blocks) {
		this.last = last;
		this.before = before;
		Trail<T> second = before == null ? null : before.beforeStretch;
		if (second != null && second.length == before.length) {
			beforeStretch = second.beforeStretch;
			length = before.length + second.length + 1;
			around = around(blocks).around(before.around).around(second.around);
		} else {
			beforeStretch = before;
			length = 1;
			around = around(blocks);
		}
	}

	T last() {
		return last;
	}

	/** The way without its last place, or null at its beginning. */
	Trail<T> before() {
		return before;
	}

	/** All places for which one of these blocks matters, the last one first, and maybe a few others. */
	List<T> near(List<Pos> blocks) {
		Box box = around(blocks);
		List<T> near = new ArrayList<>();
		Trail<T> at = this;
		while (at != null) {
			boolean meets = at.around.overlaps(box);
			if (meets) near.add(at.last);
			at = meets ? at.before : at.beforeStretch;
		}
		return near;
	}

	private static Box around(List<Pos> blocks) {
		return blocks.stream().map(pos -> new Box(pos.x(), pos.y(), pos.z(), pos.x(), pos.y(), pos.z())).reduce(Box::around).orElseThrow();
	}
}
