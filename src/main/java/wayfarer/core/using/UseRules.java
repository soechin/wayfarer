package wayfarer.core.using;

import wayfarer.core.result.Count;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Which items {@code use} works with. */
public final class UseRules {
	/**
	 * Ids of those for a place, without {@code minecraft:}. What animals take and what makes another block of one, such as a hoe, vanilla
	 * marks itself.
	 */
	private static final Set<String> ON_PLACES = Set.of("bucket", "water_bucket", "lava_bucket", "glass_bottle", "flint_and_steel", "bone_meal",
		"ender_eye", "shears");

	/** The one that can also be used on nothing. */
	private static final String THROWN = "ender_eye";

	/** Design choice: how often one call uses an item at most, as often as there are items in a stack. Cost: more takes another call. */
	public static final int MAX_COUNT = 64;

	private UseRules() {
	}

	public static boolean isOnPlaces(String item) {
		return ON_PLACES.contains(item);
	}

	public static boolean isThrown(String item) {
		return item.equals(THROWN);
	}

	/**
	 * Why the item cannot be used that often, or null.
	 *
	 * @param count   what the AI has said, or null
	 * @param onPlace whether it is to be used on a position
	 */
	public static ToolResult count(Integer count, boolean onPlace) {
		if (count == null) return null;
		if (!onPlace) {
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count is only for a position",
				"leave count out; to feed two animals, call use twice");
		}
		return Count.refusal("count", count, MAX_COUNT);
	}

	/**
	 * The next step when an item is used up and the block is as it was, or null when that depends.
	 *
	 * @param block its id, without {@code minecraft:}
	 */
	public static String unchanged(String block) {
		return switch (block) {
			case "composter" -> "by chance it did not get any fuller: use another plant on it";
			case "grass_block" -> "that is always so with a grass_block: look for what has grown around it";
			default -> null;
		};
	}

	/** An error that comes after some uses that the server has confirmed. */
	public static ToolResult after(ToolResult error, int done) {
		return done == 0 ? error : error.adding("; before that, " + confirmed(done));
	}

	/** What a call has done with so many uses, or null when that is nothing. */
	public static String confirmed(int done) {
		return done == 0 ? null : "the server had confirmed " + uses(done);
	}

	private static String uses(int done) {
		return done == 1 ? "1 use" : done + " uses";
	}

	/**
	 * What the player was doing and how often it was done, for the error when it ends early.
	 *
	 * @param doing      such as {@code using bone_meal at 1,2,3}
	 * @param done       how often the server has confirmed it
	 * @param unanswered whether the server has been told of one more, which it may carry out or not
	 */
	public static String soFar(String doing, int done, boolean unanswered) {
		if (unanswered) return doing + ", after " + (done == 0 ? "one use" : uses(done) + " and one more") + " that the server had not confirmed yet";
		return done == 0 ? doing : doing + ", after " + uses(done);
	}

	/**
	 * Why the item cannot be used, whatever it is for, or null.
	 *
	 * @param carried ids of all that the player carries
	 * @param marked  ids of those, and of the item, that vanilla marks as something for animals or for blocks
	 * @param tool    the tool that the item is for instead, or null
	 */
	public static ToolResult refusal(String item, Collection<String> carried, Collection<String> marked, String tool) {
		List<String> usable = carried.stream().filter(one -> isOnPlaces(one) || marked.contains(one)).distinct().toList();
		String list = String.join(", ", usable);
		if (!isOnPlaces(item) && !marked.contains(item)) {
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "use does not work with " + item
				+ (usable.isEmpty() ? ", nor with anything else you carry" : "; of what you carry it works with: " + list),
				tool != null ? "call " + tool + " for it" : usable.isEmpty() ? "get an item that use works with first" : "name one of those");
		}
		if (carried.contains(item)) return null;
		return ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + item + (usable.isEmpty() ? ", nor anything else to use" : "; you carry to use: " + list),
			usable.isEmpty() ? "get it first" : "use one of those, or get it first");
	}
}
