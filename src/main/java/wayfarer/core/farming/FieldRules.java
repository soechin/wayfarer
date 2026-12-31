package wayfarer.core.farming;

import wayfarer.core.building.LevelRules;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

/** What {@code farm} does in each place of a field, and why it leaves some of them as they are. */
public final class FieldRules {
	/** Design choice: a hoe would make farmland of it, but somebody has made it with a shovel to walk on. Cost: the AI tills such a place with {@code use}. */
	private static final String PATH = "dirt_path";

	/**
	 * What gives way to a crop, although it stands on the ground. Vanilla ({@code loot_table/blocks}): of what the world lets grow on dirt and grass blocks, these
	 * drop themselves only to shears or silk touch, so as a rule nobody has planted them or misses them. It is much less than what a road digs through
	 * ({@code NaturalBlocks}), such as flowers, mushrooms and pumpkins, which somebody may have planted there or want to have. Cost: grass that somebody has cut
	 * and put there to look nice goes as well.
	 */
	public static final List<String> WILD_GRASS = List.of("short_grass", "tall_grass", "fern", "large_fern", "short_dry_grass", "tall_dry_grass", "bush", "dead_bush");

	/** Vanilla: with less, a crop on farmland does not grow ({@code CropBlock.randomTick}). It holds with one less ({@code CropBlock.hasSufficientLight}). */
	public static final int LIGHT = 9;

	private static final String TOO_DARK = "it is too dark there for crops, which grow only with a light level of " + LIGHT + " or more";
	private static final String NO_ROOM = "the inventory has no room for what it drops";
	private static final String NO_HOE = "you carry no hoe to make farmland of it";
	private static final String HOE_WEARS_OUT = "every hoe that you carry is about to break, and worth a repair";
	private static final String NO_SEEDS = "you carry no more ";
	private static final String BUT_IN_OFF_HAND = " but what is in your off hand, from where farm does not plant";
	private static final String NO_WAY = "no way leads to it from where you are";
	private static final String GATE = ", and closed fence gates stay closed, such as the one at ";
	private static final String AGAIN = ", then call farm again with the same arguments";

	/** What is to be done in a place, or what is there otherwise. */
	public enum Work {
		/** The crop is ripe. */
		HARVEST,
		/** Farmland is to be made of the ground, and then planted. {@link #WILD_GRASS} on it is broken first. */
		TILL,
		/** The ground is ready for the crop, once {@link #WILD_GRASS} on it is broken. */
		PLANT,
		/** Nothing yet, because the crop is not ripe. */
		GROWS,
		/** Nothing, because the AI wants the ripe crop to stay. */
		RIPE,
		/** Nothing, because something is on the ground that could be planted otherwise. */
		TAKEN,
		/** Nothing, because the AI has not said what to plant on the farmland. */
		EMPTY,
		/** Nothing, because it is no part of a field. */
		NONE,
		/** Nothing, although there would be something to do. */
		STAYS
	}

	/** Which hoe the player has. */
	public enum Hoe {
		NONE,
		/** Only such that are about to break and too good for that. */
		WEARS_OUT,
		GOOD
	}

	/**
	 * @param crop which one is there or is to be planted, or null
	 * @param why  why it stays as it is, or null
	 */
	public record Plan(Work work, Crop crop, String why) {
	}

	private FieldRules() {
	}

	/**
	 * What to do in one place.
	 *
	 * @param before what was harvested there and has not been planted again yet, or null
	 */
	public static Plan plan(Soil there, Crop before, Wish wish) {
		if (there.ground().equals(LevelRules.UNKNOWN)) return stays(LevelRules.NOT_LOADED);
		Crop grown = Crop.ofBlock(there.on());
		if (grown != null) return new Plan(!there.ripe() ? Work.GROWS : wish.keepsRipe() ? Work.RIPE : Work.HARVEST, grown, null);
		Crop crop = before != null && wish.again() ? before : wish.crop();
		if (crop == null) return new Plan(there.free() && there.ground().equals(Crop.FARMLAND) ? Work.EMPTY : Work.NONE, null, null);
		boolean ready = there.ground().equals(crop.soil());
		if (!ready && !(crop.isTilled() && there.turns() && !there.ground().equals(PATH))) return new Plan(Work.NONE, null, null);
		if (!there.free() && !WILD_GRASS.contains(there.on())) return new Plan(Work.TAKEN, null, null);
		if (crop.isTilled() && !there.light()) return stays(TOO_DARK);
		return new Plan(ready ? Work.PLANT : Work.TILL, crop, null);
	}

	private static Plan stays(String why) {
		return new Plan(Work.STAYS, null, why);
	}

	/**
	 * Why the player does not do it with what they carry, or null.
	 *
	 * @param waiting in how many places the same will still be planted without tilling. More are tilled only for the seeds that are left after those, because
	 *                farmland without a crop turns back when it is dry
	 */
	static String lack(Plan plan, Supplies supplies, int waiting) {
		return switch (plan.work()) {
			case HARVEST -> supplies.hasRoom(plan.crop()) ? null : NO_ROOM;
			case TILL -> supplies.hoe() == Hoe.NONE ? NO_HOE : supplies.hoe() == Hoe.WEARS_OUT ? HOE_WEARS_OUT : seeds(plan.crop(), supplies, waiting);
			case PLANT -> seeds(plan.crop(), supplies, 0);
			default -> null;
		};
	}

	/**
	 * The answer to an area in which there is no field.
	 *
	 * @param y     the height of the ground that the AI has named
	 * @param other the height right above or below that where there is one, or null
	 */
	public static ToolResult noField(int y, Integer other, Wish wish) {
		String ground = wish.crop() == null ? "farmland" : wish.crop().isTilled() ? "farmland, dirt or grass_block" : wish.crop().soil();
		return ToolResult.error(ErrorCode.NOT_FARMED, "in that area there is no crop at y=" + ((long) y + 1) + " and no " + ground + " at y=" + y,
			other != null ? "call farm again with y=" + other + ", where the ground of the field is"
				: "call inspect_area to see which blocks are there: y is that of the ground, one below the crops"
					+ (wish.crop() == null ? "; to make a field of dirt or grass_block, name in plant what to plant" : ""));
	}

	private static String seeds(Crop crop, Supplies supplies, int needed) {
		return supplies.seeds(crop) > needed ? null : NO_SEEDS + crop.seed() + (supplies.hasInOffHand(crop) ? BUT_IN_OFF_HAND : "");
	}

	/**
	 * Why a place stays that the player does not get to.
	 *
	 * @param gate where a closed fence gate is through which a way leads to the place, or null
	 */
	public static String noWay(String gate) {
		return NO_WAY + (gate == null ? "" : GATE + gate);
	}

	/** The next step after one of these reasons, or null for the usual one, as after what went wrong with a block. */
	static String hint(String why) {
		if (why.equals(LevelRules.NOT_LOADED)) return "call goto to a place beside the field" + AGAIN;
		if (why.equals(TOO_DARK)) return "place torches beside it with place_block" + AGAIN;
		if (why.equals(NO_ROOM)) return "put things into a chest, or drop some toward a place outside the field" + AGAIN;
		if (why.equals(NO_HOE)) return "craft a hoe" + AGAIN;
		if (why.equals(HOE_WEARS_OUT)) return "repair a hoe, or craft another one" + AGAIN;
		if (why.endsWith(BUT_IN_OFF_HAND)) {
			return "call equip with item=" + why.substring(NO_SEEDS.length(), why.length() - BUT_IN_OFF_HAND.length()) + ", off_hand=true and take_off=true" + AGAIN;
		}
		if (why.startsWith(NO_SEEDS)) return "get more " + why.substring(NO_SEEDS.length()) + AGAIN;
		if (!why.startsWith(NO_WAY)) return null;
		int gate = why.indexOf(GATE);
		return gate < 0 ? "call goto to one of these places, which opens doors; when it finds no way, follow its hint until you are there" + AGAIN
			: "open the fence gate at " + why.substring(gate + GATE.length()) + " with switch_block, call goto to a place behind it, close it with switch_block" + AGAIN;
	}

	/** The next step when only the time was up. */
	static String again() {
		return "call farm again with the same arguments";
	}

	/** The next step when nothing is left but places with something on them. */
	static String takeAway() {
		return "to plant below what is listed under not_empty, take it away with break_block when nobody needs it" + AGAIN + "; otherwise leave it there";
	}
}
