package wayfarer.core.shooting;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/**
 * What the AI has named to shoot at: a kind of entity or the block at a position. What it has left out is null.
 *
 * @param entity its kind, such as {@code end_crystal}
 */
public record ShotTarget(String entity, Integer x, Integer y, Integer z) {
	/** Vanilla: the id of the one entity that is no mob and is worth an arrow. */
	private static final String CRYSTAL = "end_crystal";
	private static final String GIVE = "give entity=" + CRYSTAL + ", or x, y and z of a block";

	public ShotTarget {
		entity = entity == null ? null : entity.replaceFirst("^minecraft:", "");
	}

	public boolean isCrystal() {
		return entity != null;
	}

	/** Why the player cannot shoot at that, or null. */
	public ToolResult refusal() {
		boolean whole = x != null && y != null && z != null;
		boolean none = x == null && y == null && z == null;
		if (entity != null && !none) return invalid("both an entity and a position are named", GIVE);
		if (entity == null) return whole ? null : invalid(none ? "nothing is named to shoot at" : "the position is incomplete", GIVE);
		return entity.equals(CRYSTAL) ? null : invalid("shoot is for " + CRYSTAL + " and for blocks, and not for " + entity,
			"call attack with entity=" + entity + ": it goes to the mob, and shoots with your bow when there is no way to it");
	}

	private static ToolResult invalid(String reason, String hint) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint);
	}
}
