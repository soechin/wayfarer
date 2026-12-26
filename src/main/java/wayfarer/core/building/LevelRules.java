package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.HelperBlocks;
import wayfarer.core.road.NaturalBlocks;

import java.util.Comparator;
import java.util.Set;

/** What {@code level_ground} digs and fills, in which order, and why it leaves some blocks where they are. */
public final class LevelRules {
	/**
	 * Design choice: so many layers below the highest block that is left are dug together with it, so that the player does not go over the whole area once
	 * for each layer. Derived: who stands on the floor reaches 5 layers above it (4.5 blocks from eyes 1.62 high), so ground that is no higher is dug from
	 * there, and its floor filled on the way. Cost: when the call ends early, a part of a hill is dug away while the rest is still there.
	 */
	static final int BELOW = 5;
	/** Vanilla: what the client answers where it knows no blocks ({@code EmptyLevelChunk.getBlockState}). */
	private static final String UNKNOWN = "void_air";
	private static final String LAVA = "lava";
	/** The floor stays as it is below them, and so do they. Those that the player puts up for the work are among them. */
	private static final Set<String> LIGHTS = Set.of("torch", "soul_torch", "copper_torch");

	private static final String NOT_LOADED = "the game does not know from here what is there";
	private static final String NOT_NATURAL = "it is not natural, so somebody may have built it";
	private static final String NO_TREE = "no leaves grow on it, so it may be a part of a building";
	private static final String STANDS_ON_IT = " stands on it, which somebody may have built";
	private static final String TAKES_NO = "level_ground takes away no ";
	private static final String INTO_LAVA = "level_ground places nothing into lava";
	private static final String FLOWS_OUT = ", which would flow out";
	private static final String DROPS_NOTHING = "with what you carry, it would break and drop nothing";
	private static final String WEARS_OUT = "the only tool with which it drops anything is about to break";
	private static final String LAST_WAY_OUT = "it is a step of the last way out of the area";
	private static final String LEAVES = "it is out of reach, and leaves go by themselves when no log is near them";
	private static final String NO_HELPERS = "; you carry too few helper blocks, which are blocks such as dirt";
	private static final String AGAIN = ", then call level_ground again with the same arguments";

	/**
	 * What there is to know of a kind of block.
	 *
	 * @param id      its id without {@code minecraft:}
	 * @param fluid   id of the water or lava in it, or null
	 * @param natural whether the world itself makes it
	 * @param gone    whether nothing has to be dug there before a block can be placed, as in air or short grass
	 * @param holds   whether one can stand on it, no lower than what one steps up again without a jump
	 * @param tool    what is wrong with the tools for a block that is wasted without a good one, or null
	 */
	public record Kind(String id, String fluid, boolean natural, boolean gone, boolean holds, String tool) {
		/** Whether a place that gets free is as it should be. */
		public boolean isNothing() {
			return gone && fluid == null && !natural && !id.equals(UNKNOWN);
		}
	}

	/**
	 * What there is to know of one place, besides what is in it.
	 *
	 * @param grown  whether what is there is no log, or one of a tree that has grown
	 * @param beside id of the water or lava next to it, or null
	 * @param onTop  id of what may be built and stands on top of it, be it on more ground, or null
	 */
	public record Around(boolean grown, String beside, String onTop) {
	}

	/** What is to happen with a place. */
	public enum Work {
		/** Nothing, because it is as it should be. */
		NONE,
		DIG,
		/** It gets a block. */
		FILL,
		/** Nothing, although it is not as it should be. */
		STAY
	}

	/** @param why why it stays, or null */
	public record Plan(Work work, String why) {
		private static final Plan NONE = new Plan(Work.NONE, null);
		private static final Plan DIG = new Plan(Work.DIG, null);
		private static final Plan FILL = new Plan(Work.FILL, null);

		private static Plan stay(String why) {
			return new Plan(Work.STAY, why);
		}
	}

	private LevelRules() {
	}

	/**
	 * What to do in a place that gets free.
	 *
	 * @param lowest whether it is right above the floor
	 */
	public static Plan above(Kind there, Around around, boolean lowest) {
		if (there.id().equals(UNKNOWN)) return Plan.stay(NOT_LOADED);
		if (there.isNothing() || lowest && LIGHTS.contains(there.id())) return Plan.NONE;
		return there.fluid() != null ? Plan.stay(TAKES_NO + there.fluid()) : dig(there, around);
	}

	/** What to do in a place of the floor. */
	public static Plan floor(Kind there, Around around) {
		if (there.id().equals(UNKNOWN)) return Plan.stay(NOT_LOADED);
		if (LAVA.equals(there.fluid())) return Plan.stay(INTO_LAVA);
		if (there.holds()) return Plan.NONE;
		return there.gone() ? Plan.FILL : dig(there, around);
	}

	/** What may be built and stands on top of the place right below this one, or null. */
	public static String onTop(Kind there, Around around) {
		if (there.isNothing() || there.fluid() != null) return null;
		return there.natural() && around.grown() ? around.onTop() : there.id();
	}

	private static Plan dig(Kind there, Around around) {
		if (!there.natural()) return Plan.stay(NOT_NATURAL);
		if (!around.grown()) return Plan.stay(NO_TREE);
		if (around.onTop() != null) return Plan.stay(around.onTop() + STANDS_ON_IT);
		if (there.tool() != null) return Plan.stay(there.tool());
		return around.beside() == null ? Plan.DIG : Plan.stay(around.beside() + " is beside it" + FLOWS_OUT);
	}

	/**
	 * What is wrong with the tools for ore.
	 *
	 * @param needed id of the simplest tool that is good enough, or null if none of vanilla is
	 */
	public static String dropsNothing(String needed) {
		return DROPS_NOTHING + (needed == null ? "" : "; it takes a " + needed + " or a better one");
	}

	/** The same when the only good one is to be repaired. */
	public static String wearsOut() {
		return WEARS_OUT;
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
	 * Whether a column of ground is too high to begin with it from there. Its upper part would stay in the air, where the player does not get at it any more, so
	 * they have to go up first.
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

	/** Why a block stays without which the player would not get away any more. */
	public static String lastWayOut() {
		return LAST_WAY_OUT;
	}

	/**
	 * Why a place stays as it is that the player gets at from nowhere.
	 *
	 * @param higher on how many helper blocks they can stand with what they carry
	 */
	public static String outOfReach(int higher) {
		return BuildRules.noWay(higher) + (higher < HelperBlocks.MAX_PILLAR ? NO_HELPERS : "");
	}

	/** Why leaves stay that the player gets at from nowhere. */
	public static String leaves() {
		return LEAVES;
	}

	/** Why nothing is placed in a place that is in the air. */
	public static String touchesNothing() {
		return BuildRules.NO_HOLD;
	}

	/** Why nothing is placed where something that may go away has stayed. */
	public static String inTheWay() {
		return BuildRules.inTheWay("the block for the floor");
	}

	/** The next step after one of these reasons, or null for the usual one, as after what went wrong with a block. */
	static String hint(String why) {
		if (why.equals(NOT_LOADED)) return "call goto to a place beside the area" + AGAIN;
		if (why.equals(NOT_NATURAL) || why.equals(NO_TREE)) return "when nobody needs it, take it away with break_block" + AGAIN + "; otherwise leave it there";
		if (why.endsWith(NaturalBlocks.GOES_WITH_IT) || why.endsWith(STANDS_ON_IT)) {
			return "when nobody needs that, take it away with break_block first" + AGAIN + "; otherwise leave it there";
		}
		if (why.startsWith(DROPS_NOTHING) || why.equals(WEARS_OUT)) return "craft a better pickaxe" + AGAIN + ", or leave it there";
		if (why.startsWith(TAKES_NO) || why.equals(INTO_LAVA) || why.endsWith(FLOWS_OUT)) {
			return "place a block such as dirt into that water or lava with place_block" + AGAIN + ", or leave it there";
		}
		if (why.equals(LAST_WAY_OUT)) return "leave it there to get out over it, or dig stairs into the ground beside the area with break_block" + AGAIN;
		if (why.equals(LEAVES)) return "go on with something else; when they are still there some minutes later, call level_ground again with the same arguments";
		if (why.equals(BuildRules.NO_HOLD)) return "place a block next to it with place_block" + AGAIN;
		if (!why.startsWith(BuildRules.NO_WAY)) return null;
		String road = "call make_path to a place beside it";
		return (why.endsWith(NO_HELPERS) ? "when it is too high to reach from the ground, get " + HelperBlocks.MAX_PILLAR + " blocks such as dirt or "
			+ "cobblestone, otherwise " + road : road) + AGAIN;
	}

	/** The next step when there is nothing to fill the holes with. */
	static String getBlocks() {
		return "get one of these for each hole: " + String.join(", ", FloorBlocks.ALL) + AGAIN;
	}

	/** The next step when the call has only ended too early. */
	static String again() {
		return "call level_ground again with the same arguments";
	}

	/** The next step when the inventory is full. */
	static String makeRoom() {
		return "put things into a chest or drop some" + AGAIN;
	}
}
