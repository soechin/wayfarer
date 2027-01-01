package wayfarer.core.hud;

import wayfarer.core.result.ErrorCode;

import java.util.List;
import java.util.Locale;

/**
 * The texts of the HUD line, and of the one below it. Each language file has all of them, and in the same file a phrase for each tool and for each error that the line
 * shows, see {@link wayfarer.core.control.Notice}.
 */
public enum HudText {
	/** The AI cannot connect. */
	OFF,
	/** With the key to resume. */
	PAUSED,
	/** With what the player does by themselves, and the key to stop. */
	REACTING,
	/** With anything else, such as what the player does for the AI. */
	LINE,
	/** With what the player does, and how far they have come, such as {@code 4/9}. */
	PROGRESS,
	/** With the tool and the error. */
	FAILED,
	/** With the item and how many uses are left. */
	WEARS_OUT,
	/** With two things. */
	AND,
	/** With the item and how many. */
	COUNTED,
	/** With the items. */
	PICKED_UP,
	/** With the last of the items, and how many kinds there are in all. */
	PICKED_UP_KINDS,

	/** What takes only a moment, as all up to {@link #DODGING_DRAGON}, see {@link wayfarer.core.control.LastMove}. */
	STEPPING_ASIDE,
	RAISING_SHIELD,
	GETTING_BEHIND_COVER,
	GETTING_AWAY,
	SWIMMING_ASHORE,
	/** With the item. */
	MENDING,
	/** With what flies at the player. */
	HITTING_BACK,
	DODGING_DRAGON,

	/** With the mob. */
	ATTACKING,
	BARTERING,
	/** With the block. */
	BREAKING,
	BUILDING,
	/** With the item. */
	CRAFTING,
	/** With the item. */
	DROPPING,
	/** With the item. */
	EATING,
	ENTERING_PORTAL,
	FARMING,
	/** With the kinds of mobs. */
	FIGHTING_OFF,
	FISHING,
	FOLLOWING_EYE,
	LEAVING_LAVA,
	LEAVING_BREATH,
	LEVELING_GROUND,
	/** With the position. */
	MAKING_PATH,
	/** With the block. */
	MINING,
	/** With the animal. */
	PENNING,
	/** With the item, such as a block or seeds. */
	PLACING,
	/** With the item. */
	PUTTING_IN_OFF_HAND,
	/** With the item. */
	PUTTING_ON,
	READING_BOOK,
	RESPAWNING,
	/** With the position. */
	SAILING,
	/** With the thing, such as a block. */
	SHOOTING,
	SLEEPING,
	/** With the block. */
	SWITCHING,
	/** With the item. */
	TAKING_FROM_OFF_HAND,
	/** With the item. */
	TAKING_OFF,
	TEARING_DOWN,
	/** With the animal. */
	TELLING_TO_SIT,
	/** With the animal. */
	TELLING_TO_STAND,
	THROWING_EYE,
	/** With the mob. */
	TRADING,
	/** With the item or the block. */
	USING,
	/** With the item and the mob. */
	USING_ON,
	/** With the position. */
	WALKING,
	WRITING_BOOK,
	WRITING_SIGN;

	/** @param args what stands in its places, as for {@link Phrase} */
	public Phrase of(Object... args) {
		return new Phrase("hud.wayfarer." + lowerCase(this), args);
	}

	/** What the AI does with this tool. */
	public static Phrase tool(String name) {
		return new Phrase("tool.wayfarer." + name);
	}

	/** What went wrong, without the details. */
	public static Phrase error(ErrorCode code) {
		return new Phrase("error.wayfarer." + lowerCase(code));
	}

	/** All of these, of which there is at least one. */
	public static Phrase all(List<Phrase> phrases) {
		return phrases.stream().reduce((before, last) -> AND.of(before, last)).orElseThrow();
	}

	private static String lowerCase(Enum<?> name) {
		return name.name().toLowerCase(Locale.ROOT);
	}
}
