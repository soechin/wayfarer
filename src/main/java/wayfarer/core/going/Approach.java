package wayfarer.core.going;

import wayfarer.core.observe.NearbyList;
import wayfarer.core.result.NextStep;
import wayfarer.core.result.ToolResult;

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * How one call brings the player to where they reach something, when they do not from where they stand: how far it goes, and what the reply says of it. One for
 * each call.
 */
public final class Approach {
	/**
	 * Design choice: how many blocks a call walks at most for that, all its walks together. That is twice as far as get_surroundings looks around, so there
	 * is room for a detour to all that the AI is told of near it. Measured in 4,495 calls of an AI that played: 33 were for something too far away, which was at
	 * most 19 blocks away in 30 of them, and at most 31 in the others. Derived: such a walk takes 7 seconds (4.63 ticks a block), for which there is time also before
	 * the longest of these actions, that of barter, which gives nothing more after 116 seconds. Cost: for what is farther away the AI has to call goto first.
	 */
	public static final int MOST_BLOCKS = 2 * NearbyList.RADIUS;
	/**
	 * Design choice: how often a call sets out until the player has {@link #arrived}, because a mob can go on while they come closer. Cost: after one that keeps
	 * running away the AI has to call again.
	 */
	private static final int MOST_WALKS = 3;
	/** What stands between quotes in a reply can be anything. */
	private static final Pattern QUOTED = Pattern.compile("\"[^\"]*\"");

	/** How often they have set out since they arrived last. */
	private int walks;
	private boolean went;
	private int walked;
	/** What the walks have left behind, such as {@code left_open=1,2,3}, each with a space before it. */
	private final StringBuilder left = new StringBuilder();

	/** Whether the player has set out as often as they may. */
	public boolean isOver() {
		return walks == MOST_WALKS;
	}

	/** Takes note that they do now what they have come for. When a mob walks away from them meanwhile, they may set out as often again. */
	public void arrived() {
		walks = 0;
	}

	/** Whether they may walk so many blocks more in it. */
	public boolean allows(int blocks) {
		return blocks <= MOST_BLOCKS - walked;
	}

	/**
	 * Takes note that they have done so.
	 *
	 * @param blocks 0 when they have only come down to the ground
	 * @param reply  that of the walk, such as {@code OK pos=1,2,3 left_open=4,5,6}
	 */
	public void walked(int blocks, ToolResult reply) {
		walks++;
		went = true;
		walked += blocks;
		Arrays.stream(reply.text().split(" ")).skip(2).forEach(word -> left.append(' ').append(word));
	}

	/** The answer when that is more than the call {@link #allows}. */
	public static ToolResult tooFar(ToolResult refused, int blocks) {
		return refused.adding("; the way there is at least " + blocks + " blocks long, and one call walks at most " + MOST_BLOCKS + " to get closer");
	}

	/**
	 * The answer when the way to the nearest place where nothing keeps the player from it is longer than that.
	 *
	 * @param place such as {@code 1,2,3}
	 */
	public static ToolResult tooFar(ToolResult refused, int blocks, String place) {
		return instead(refused, "it works from " + place + ", but the way there is " + blocks + " blocks long, and one call walks at most " + MOST_BLOCKS + " for this",
			"call goto to " + place + ", then call it again");
	}

	/** The answer when no way leads to a place from which the player would reach it. */
	public static ToolResult noWay(ToolResult refused) {
		return instead(refused, "no way was found to a safe place from which you reach it", NextStep.from("a place beside it"));
	}

	/** The same when it is not too far away, but where the player stands keeps them from it in another way, such as with something in front of it. */
	public static ToolResult nowhere(ToolResult refused) {
		return instead(refused, "no way was found to a safe place from which it works", refused.hint());
	}

	/** The answer when ways lead that near, but something else keeps the player from it there, as {@code there} says. */
	public static ToolResult noUse(ToolResult refused, ToolResult there) {
		return instead(refused, "from the nearest place that you can walk to, " + there.reason(), there.hint());
	}

	/** The answer to a player who cannot walk at all now. */
	public static ToolResult unable(ToolResult refused, ToolResult why) {
		return instead(refused, "you cannot walk to another place: " + why.reason(), why.hint());
	}

	private static ToolResult instead(ToolResult refused, String why, String hint) {
		return ToolResult.error(refused.code(), refused.reason() + "; " + why, hint);
	}

	/**
	 * The error of a walk that ended before the player was there.
	 *
	 * @param before what the call has done before that walk, such as {@code the server had confirmed 2 uses}, or null
	 */
	public static ToolResult stopped(ToolResult walk, String before) {
		return walk.adding("; you were on the way to it" + (before == null ? ", and this call has done nothing else yet" : "; before that, " + before));
	}

	/**
	 * The reply at the end of the call, with where the player is now if they have walked and it does not say so already.
	 *
	 * @param you such as {@code 1,2,3}, or null when that is of no use any more
	 */
	public ToolResult ended(ToolResult reply, String you) {
		if (!went || you == null) return reply;
		if (!reply.ok()) return reply.adding("; you walked for this call and are at " + you + " now" + (left.isEmpty() ? "" : " (" + left.substring(1) + ")"));
		String[] parts = reply.text().split("\n", 2);
		boolean told = QUOTED.matcher(parts[0]).replaceAll("").contains(" you=");
		return ToolResult.ok(parts[0] + (told ? "" : " you=" + you) + left + (parts.length == 1 ? "" : "\n" + parts[1]));
	}
}
