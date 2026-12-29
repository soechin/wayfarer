package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Where what a block drops can come to when the player takes the block away, before anybody can pick it up. Over a hopper it is gone, and in a machine it stays
 * for good in the place of what belongs there.
 */
public final class Spill {
	/** Vanilla: how far from the middle of the block it comes out at most, in each direction ({@code Block.popResource}). */
	private static final double AROUND = 0.25;
	/** Vanilla: how wide and how high an item is ({@code EntityTypes.ITEM}). */
	private static final double SIZE = 0.25;
	/** Vanilla: how fast it goes up at first, and at most to each side ({@code ItemEntity} constructor). */
	private static final double UP = 0.2;
	private static final double ASIDE = 0.1;
	/** Vanilla: {@code ItemEntity.getDefaultGravity} and {@code Entity.getAirDrag}. */
	private static final double GRAVITY = 0.04;
	private static final double AIR_DRAG = 0.98;

	private Spill() {
	}

	/**
	 * Whether it can come to one of these places. It gets from one place to the next, down or to a side, as long as it is still higher than what is there, and
	 * no farther to a side than it flies until then. Cost: whether it really gets around a corner on its way is not looked at.
	 *
	 * @param block  the one that is taken away
	 * @param filled how much of its height what is there fills, all over: 1 for a full block, and 0 for nothing, or what something falls past
	 * @param isOver whether a place is right over a hopper that takes what comes there
	 */
	public static boolean reaches(Pos block, ToDoubleFunction<Pos> filled, Predicate<Pos> isOver) {
		Set<Pos> seen = new HashSet<>(Set.of(block));
		Deque<Pos> next = new ArrayDeque<>(seen);
		while (!next.isEmpty()) {
			Pos at = next.remove();
			if (isOver.test(at)) return true;
			for (Pos beside : at.beside()) {
				double height = filled.applyAsDouble(beside);
				if (height < 1 && isWithin(block, beside, aside(block.y() - beside.y() - height)) && seen.add(beside)) next.add(beside);
			}
			Pos below = at.down(1);
			if ((at.equals(block) || filled.applyAsDouble(at) == 0) && filled.applyAsDouble(below) < 1 && seen.add(below)) next.add(below);
		}
		return false;
	}

	/** Whether that place is no more than so many blocks from the block to each side. */
	public static boolean isWithin(Pos block, Pos place, int aside) {
		return Math.abs(place.x() - block.x()) <= aside && Math.abs(place.z() - block.z()) <= aside;
	}

	/**
	 * How many blocks to a side it is at most as long as it has not fallen deeper than {@code down} below the foot of the block; less than 0 is above that.
	 * Vanilla: an item moves down before it moves to a side, so that it no longer gets over what is higher than it is by then ({@code Entity.move}).
	 */
	public static int aside(double down) {
		double bottom = 0.5 + AROUND - SIZE / 2;
		double side = AROUND + SIZE / 2;
		double up = UP;
		double out = ASIDE;
		double farthest = side;
		while (up > 0 || bottom >= -down) {
			up -= GRAVITY;
			bottom += up;
			side += out;
			up *= AIR_DRAG;
			out *= AIR_DRAG;
			if (bottom >= -down) farthest = side;
		}
		return (int) Math.ceil(farthest - 0.5);
	}
}
