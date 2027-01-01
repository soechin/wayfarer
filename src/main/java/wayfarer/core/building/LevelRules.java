package wayfarer.core.building;

import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.NaturalBlocks;
import wayfarer.core.road.Timber;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What {@code level_ground} digs and fills, and why it leaves some blocks where they are. */
public final class LevelRules {
	/** Vanilla: what the client answers where it knows no blocks ({@code EmptyLevelChunk.getBlockState}). */
	public static final String UNKNOWN = "void_air";
	private static final String LAVA = "lava";
	/**
	 * Design choice: with fewer blocks than this, and not enough for all holes, the player digs on until they have more. Otherwise they would walk to a hole
	 * after each block that they get. Cost: until then, what they dig beside a hole can fall into it.
	 */
	static final int WORTH_A_WALK = 8;
	/** The floor stays as it is below them, and so do they. Those that the player puts up for the work are among them. */
	private static final Set<String> LIGHTS = Set.of("torch", "soul_torch", "copper_torch");

	public static final String NOT_LOADED = "the game does not know from here what is there";
	private static final String NOT_NATURAL = "it is not natural, so somebody may have built it";
	private static final String STANDS_ON_IT = " stands on it, which somebody may have built";
	private static final String TAKES_NO = "level_ground takes away no ";
	private static final String ON_TOP_OF_IT = ", and there is some on top of it";
	private static final String INTO_LAVA = "level_ground places nothing into lava";
	static final String FLOWS_OUT = ", which would flow out";
	private static final String DROPS_NOTHING = "with what you carry, it would break and drop nothing";
	private static final String WEARS_OUT = "the only tool with which it drops anything is about to break";
	private static final String LAST_WAY_OUT = "it is a step of the last way out of the area";
	private static final String LEAVES = "it is out of reach, and leaves go by themselves when no log is near them";
	/** With how many helper blocks a player would reach it, and how many they carry. */
	private static final Pattern TOO_FEW = Pattern.compile("; it takes a pillar of (\\d+) blocks? such as dirt, and you carry (\\d+)$");
	private static final String IT_TAKES = "; it takes a ";
	/** What may be built and stands above the area, with where that is. */
	private static final String ABOVE_AREA = " above the area";
	private static final String ON_TOP = "the block on top of it is out of reach, and would be left in the air";
	private static final String IN_FRONT = " is in front of it, wherever you can stand";
	private static final String STAYS_IN_FRONT = " does not go away from in front of it";
	static final String BESIDE_HIGHEST = "call goto to a place beside the highest one";
	static final String CLOSE_IT = "place a block such as dirt into that water or lava with place_block";
	static final String OR_LEAVE_IT = ", or leave it there";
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
	 * @param doubt  why a log that is there may be a part of a building, as {@link Timber#doubt} tells it, or null for one of a tree and for anything else
	 * @param beside id of the water or lava next to it, or null
	 * @param onTop  id of what may be built and stands on top of it, be it on more ground, or null
	 */
	public record Around(String doubt, String beside, String onTop) {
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

	/**
	 * Whether the holes in the floor are filled before anything else is done, so that what is dug does not fall into a cave below them.
	 *
	 * @param carried how many blocks for them the player carries
	 * @param holes   how many of them are open to the air
	 */
	public static boolean fillsFirst(int carried, int holes) {
		return holes > 0 && carried >= Math.min(holes, WORTH_A_WALK);
	}

	/** What may be built and stands on top of the place right below this one, or null. */
	public static String onTop(Kind there, Around around) {
		if (there.isNothing() || there.fluid() != null || there.id().equals(UNKNOWN)) return null;
		return there.natural() && around.doubt() == null ? around.onTop() : there.id();
	}

	/**
	 * The same for the highest place of the area, from what is right above that.
	 *
	 * @param doubt as in {@link Around}
	 */
	public static String rightAbove(Kind there, String doubt) {
		String id = onTop(there, new Around(doubt, null, null));
		return id == null ? null : id + ABOVE_AREA;
	}

	private static Plan dig(Kind there, Around around) {
		if (!there.natural()) return Plan.stay(NOT_NATURAL);
		if (around.doubt() != null) return Plan.stay(around.doubt());
		if (around.onTop() != null) return Plan.stay(around.onTop() + STANDS_ON_IT);
		if (there.tool() != null) return Plan.stay(there.tool());
		return around.beside() == null ? Plan.DIG : Plan.stay(flowsOut(around.beside()));
	}

	/** Why a block stays that has water or lava beside it. */
	static String flowsOut(String beside) {
		return beside + " is beside it" + FLOWS_OUT;
	}

	/**
	 * What is wrong with the tools for a block that is to drop what it can drop, or null.
	 *
	 * @param outcome what comes of breaking it with the best of them
	 * @param needed  id of the simplest tool that is good enough, or null if none of vanilla is
	 */
	public static String wrongTool(ToolChoice.Outcome outcome, String needed) {
		return switch (outcome) {
			case DROPS -> null;
			case WEARS_OUT -> WEARS_OUT;
			case NO_DROP -> DROPS_NOTHING + (needed == null ? "" : IT_TAKES + needed + " or a better one");
		};
	}

	/**
	 * The same for the ground, where only what takes a pickaxe has to drop something. Design choice: the rest, such as snow, is dug with anything, because it is
	 * soft and what it drops is worth little. Derived: snow takes 1 second by hand and stone 7.5 (vanilla: {@code BlockBehaviour.getDestroyProgress} divides
	 * by 100 and the hardness when nothing drops, which is 0.2 and 1.5 in {@code Blocks}). Cost: the AI gets no snowballs.
	 */
	public static String wrongToolForGround(ToolChoice.Outcome outcome, String needed) {
		return needed != null && needed.endsWith("_pickaxe") ? wrongTool(outcome, needed) : null;
	}

	/** Why a block stays without which the player would not get away any more. */
	public static String lastWayOut() {
		return LAST_WAY_OUT;
	}

	/**
	 * Why a place stays as it is that the player gets at from nowhere.
	 *
	 * @param higher  on how many helper blocks they can stand with what they carry
	 * @param lacking how many it takes when these are too few, as {@link PillarHeights#lacking} tells it, or 0 when more of them do not help
	 * @param carried how many they carry
	 */
	public static String outOfReach(int higher, int lacking, int carried) {
		return BuildRules.noWay(higher) + (lacking == 0 ? "" : "; it takes a pillar of " + lacking + (lacking == 1 ? " block" : " blocks") + " such as dirt, and you carry " + carried);
	}

	/** Why a block stays below one that the player gets at from nowhere. */
	public static String carriesOthers() {
		return ON_TOP;
	}

	/**
	 * Why a block stays that the player does not see because of something that is no block.
	 *
	 * @param what what is there, such as {@code painting at 1,64,0}
	 * @param goes whether it can walk away, but has not
	 */
	public static String inFront(String what, boolean goes) {
		return what + (goes ? STAYS_IN_FRONT : IN_FRONT);
	}

	/** Why leaves stay that the player gets at from nowhere. */
	public static String leaves() {
		return LEAVES;
	}

	/** Why a hole in the floor stays that the player gets at from nowhere, because water or lava is above it. */
	public static String below(String fluid) {
		return TAKES_NO + fluid + ON_TOP_OF_IT;
	}

	/** Why nothing is placed in a place that is in the air. */
	public static String touchesNothing() {
		return BuildRules.NO_HOLD;
	}

	/** Why nothing is placed where something that may go away has stayed, see {@link BuildRules#inTheWay}. */
	public static String inTheWay(String who) {
		return BuildRules.inTheWay(who, "the block for the floor");
	}

	/** The next step after one of these reasons, or null for the usual one, as after what went wrong with a block. */
	static String hint(String why) {
		if (why.equals(NOT_LOADED)) return "call goto to a place beside the area" + AGAIN;
		if (why.equals(NOT_NATURAL) || why.endsWith(Timber.MAY_BE_BUILDING)) return "when nobody needs it, take it away with break_block" + AGAIN + "; otherwise leave it there";
		if (why.endsWith(ABOVE_AREA + STANDS_ON_IT)) {
			return "to dig below that, call level_ground with a smaller height, so that a layer of ground stays under it; when nobody needs it, take it away with "
				+ "break_block first" + AGAIN + "; otherwise leave it there";
		}
		if (why.endsWith(NaturalBlocks.GOES_WITH_IT) || why.endsWith(STANDS_ON_IT)) {
			return "when nobody needs that, take it away with break_block first" + AGAIN + "; otherwise leave it there";
		}
		String tool = getTool(why);
		if (tool != null) return tool + AGAIN + OR_LEAVE_IT;
		String past = getPast(why, "level_ground");
		if (past != null) return past;
		if (why.equals(ON_TOP)) return BESIDE_HIGHEST + AGAIN;
		if (why.startsWith(TAKES_NO) || why.equals(INTO_LAVA) || why.endsWith(FLOWS_OUT)) {
			return CLOSE_IT + AGAIN + OR_LEAVE_IT;
		}
		if (why.equals(LAST_WAY_OUT)) return "leave it there to get out over it, or dig stairs into the ground beside the area with break_block" + AGAIN;
		if (why.equals(LEAVES)) return "go on with something else; when they are still there some minutes later, call level_ground again with the same arguments";
		if (why.equals(BuildRules.NO_HOLD)) return "place a block next to it with place_block" + AGAIN;
		return why.startsWith(BuildRules.NO_WAY) ? getThere(why) + AGAIN : null;
	}

	/** What to do after {@link #wrongTool}, or null after any other reason. */
	static String getTool(String why) {
		if (why.equals(WEARS_OUT)) return "repair that tool, or craft another one like it";
		if (!why.startsWith(DROPS_NOTHING)) return null;
		int tool = why.indexOf(IT_TAKES);
		return tool < 0 ? "get a tool with which it drops something" : "craft a " + why.substring(tool + IT_TAKES.length());
	}

	/**
	 * What to do after {@link #inFront}, or null after any other reason.
	 *
	 * @param tool which tool to call again
	 */
	static String getPast(String why, String tool) {
		String again = "call " + tool + " again with the same arguments";
		if (why.endsWith(STAYS_IN_FRONT)) return "go on with something else; when that has gone away, " + again;
		return why.endsWith(IN_FRONT) ? "call goto to a place on another side of it, or get as many blocks such as dirt as it is above the ground, to get at it from above, then " + again + OR_LEAVE_IT : null;
	}

	/** What to do about a place that the player gets at from nowhere, after {@link #outOfReach}. */
	static String getThere(String why) {
		Matcher few = TOO_FEW.matcher(why);
		if (!few.find()) return "call goto to a place beside it";
		int more = Integer.parseInt(few.group(1)) - Integer.parseInt(few.group(2));
		return "get " + more + " more " + (more == 1 ? "block" : "blocks") + " such as dirt or cobblestone to stand on";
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
