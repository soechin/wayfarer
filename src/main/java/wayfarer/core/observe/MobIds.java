package wayfarer.core.observe;

import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Collectors;

/** Which kinds of mobs the AI can look for. */
public final class MobIds {
	/**
	 * What the game knows of an id.
	 *
	 * @param isMob whether there is a kind of mob with it, which a player or a boat is not
	 */
	public record Asked(String id, boolean isMob) {
	}

	private MobIds() {
	}

	/** Why the AI cannot look for these, or null if it can. One wrong id is enough, so that it is not taken for a mob that is not there. */
	public static ToolResult refusal(List<Asked> asked) {
		ToolResult wrongNumber = KindIds.refusal(asked.size(), "mob", "slime,enderman");
		if (wrongNumber != null) return wrongNumber;
		String unknown = asked.stream().filter(mob -> !mob.isMob()).map(Asked::id).collect(Collectors.joining(", "));
		return unknown.isEmpty() ? null
			: KindIds.refused("there is no mob " + unknown, "write the id of a mob, such as zombie or villager; for another player, call get_surroundings, which lists them under players");
	}
}
