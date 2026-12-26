package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.Comparator;

/** In which order many blocks are dug, and from where, so that nothing is left in the air, and nobody digs away what holds them up. */
public final class DigOrder {
	/**
	 * Design choice: so many layers below the highest block that is left are dug together with it, so that the player does not go over the whole area once
	 * for each layer. Derived: who stands on the floor reaches 5 layers above it (4.5 blocks from eyes 1.62 high), so ground that is no higher is dug from
	 * there, and its floor filled on the way. Cost: when the call ends early, a part of a hill is dug away while the rest is still there.
	 */
	static final int BELOW = 5;

	private DigOrder() {
	}

	/**
	 * Whether a player who stands in {@code place} may dig the block. Not the one that holds them up, and nothing below that, so that no hole comes to be in
	 * front of them that is deeper than one step.
	 */
	public static boolean mayDigFrom(Pos place, Pos block) {
		return block.y() >= lowestFrom(place.y()) && !block.equals(place.down(1));
	}

	/** How low a block may be that a player digs whose feet are at that height. */
	public static int lowestFrom(int feet) {
		return feet - 1;
	}

	/**
	 * Whether a column of blocks is too high to begin with it from there. Its upper part would stay in the air, where the player does not get at it any more,
	 * so they have to go up first.
	 *
	 * @param feet how high the player stands
	 * @param top  how high the highest block of the column is
	 */
	public static boolean isTooHigh(int feet, int top) {
		return top > feet + BELOW;
	}

	/** How low a block may be that is dug or placed as long as the highest one that is left is at that height. */
	public static int lowestWith(int highest) {
		return highest - BELOW;
	}

	/**
	 * Which of the blocks in reach comes first: the highest, so that nothing comes down on what is still to be dug, and of these the nearest, because it hides
	 * what is behind it.
	 *
	 * @param place where the player stands
	 */
	public static Comparator<Pos> order(Pos place) {
		return Comparator.comparingInt(Pos::y).reversed().thenComparingDouble(place::distance);
	}
}
