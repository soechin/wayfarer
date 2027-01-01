package wayfarer.core.nav;

import java.util.List;
import java.util.function.Function;

/** Which falls the player must not take: the one place that decides it, for walking off a ledge and for losing the floor. */
public final class Fall {
	/**
	 * Vanilla: whoever falls that many blocks onto farmland tramples it with a chance of the rest, see {@code FarmlandBlock.fallOn}. Cost: there is no
	 * way onto a field that is only reached down such a step, as from a slab, which would trample it 1 time in 16.
	 */
	private static final double TRAMPLES = 0.5;

	/** Vanilla: the health of a player as a rule ({@code Attributes.MAX_HEALTH}). */
	private static final int HEALTH = 20;

	private Fall() {
	}

	/**
	 * Whether a fall that costs so much health kills. Design choice: one who has all of their health, so that a way does not depend on how much is left.
	 * Cost: whoever has lost some can die of a fall that is not counted as deadly.
	 */
	static boolean kills(double damage) {
		return damage >= HEALTH;
	}

	/** How many blocks down a floor matters, as whoever falls farther dies anyway. */
	static int deepest(Grid grid) {
		return HEALTH + grid.mostDrop();
	}

	/**
	 * How high the floor is onto which somebody falls who gets from {@code feet} into that column; without end below them where something hurts
	 * or there is none, and without end above where nobody is hurt. What one climbs catches them (vanilla: {@code
	 * LivingEntity.handleOnClimbable}), but does not keep them from what hurts below it. Cost: a ladder that ends high above the floor counts as safe, too.
	 *
	 * <p>Design choice: a fire that the player puts out when it is in the way is as bad as a fall that only hurts, so that the way leads through it instead of around
	 * it. Cost: it also leads past such a fire, where a push gets the player into it.
	 */
	static double bottom(Grid grid, Pos feet, int x, int z) {
		boolean isCaught = false;
		for (int y = feet.y() + 1; y >= feet.y() - deepest(grid); y--) {
			Cell cell = grid.cell(x, y, z);
			if (cell.isHarmful() || grid.hurts(x, y, z)) return Double.NEGATIVE_INFINITY;
			if (cell.kind() == Cell.Kind.TO_PUT_OUT) return feet.y() - grid.mostDrop() - 1;
			if (cell.top() > 0 || cell.kind() == Cell.Kind.AVOID) return isCaught ? Double.POSITIVE_INFINITY : y + (cell.top() > 0 ? cell.top() : 1);
			// Vanilla: water and a cobweb end a fall without harm (Entity.resetFallDistance).
			if (!cell.hasRoom()) return Double.POSITIVE_INFINITY;
			isCaught |= cell.isClimbable();
		}
		return isCaught ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;
	}

	/** Whether a fall of that many blocks can hurt, see {@link Body#MAX_DROP}. */
	static boolean hurts(double blocks) {
		return hurts(blocks, Body.SAFE_FALL_DISTANCE);
	}

	/**
	 * The same for a player who can fall farther, as with a potion for jumping. Vanilla: {@code LivingEntity.calculateFallPower}, also the small rest.
	 *
	 * @param safe their {@code Attributes.SAFE_FALL_DISTANCE}
	 */
	public static boolean hurts(double blocks, double safe) {
		return damage(blocks, safe) > 0;
	}

	/** The health that such a fall costs. Vanilla: {@code LivingEntity.calculateFallDamage}, without boots or a floor that make it less. */
	public static double damage(double blocks, double safe) {
		return Math.max(0, Math.floor(blocks + 1.0E-6 - safe));
	}

	/** Whether coming down that many blocks onto {@code ground} can destroy a crop. */
	static boolean tramples(Cell ground, double blocks) {
		return ground.kind() == Cell.Kind.FARMLAND && blocks > TRAMPLES;
	}

	/**
	 * What is bad about falling straight down, or null if it is safe. Design choice: a block that is not to be walked on counts
	 * for its whole space, whatever its shape. Cost: at an edge, the body may be told to fall onto one that it would just miss.
	 *
	 * @param floor the blocks at the height where the feet lose their floor, one in each column that the body is in
	 * @param feet  the height of the feet
	 * @param name  how to call the block at a position
	 * @return such as {@code onto lava at 1,2,3}
	 */
	public static String danger(Grid grid, List<Pos> floor, double feet, Function<Pos, String> name) {
		// A floor less than MAX_DROP + 1 below the feet is at most that many blocks below the first one.
		for (int down = 0; down <= Body.MAX_DROP + 1; down++) {
			Pos onto = null;
			double top = 0;
			for (Pos column : floor) {
				Pos at = column.down(down);
				Cell cell = grid.cell(at);
				if (cell.kind() == Cell.Kind.OPEN) continue;
				if (cell.top() == 0) return "onto " + name.apply(at);
				if (onto == null || cell.top() > top) {
					onto = at;
					top = cell.top();
				}
			}
			if (onto == null) continue;
			double blocks = feet - onto.y() - top;
			// At an edge, the body can miss the upper half of stairs.
			if (hurts(grid.cell(onto).kind() == Cell.Kind.STAIRS ? blocks + Cell.STAIR : blocks)) break;
			return tramples(grid.cell(onto), blocks) ? "onto " + name.apply(onto) : null;
		}
		return Body.MAX_DROP + 1 + " blocks or more";
	}
}
