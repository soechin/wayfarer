package wayfarer.core.building;

import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

/**
 * Whether an unfinished building is remembered at the end of a call.
 *
 * @param why       why it is not, or null
 * @param damaged   the name under which a damaged file with the one before was kept, or null
 * @param forgotten the line about another building whose place it has taken, see {@link Unfinished#forgottenLine}, or null
 */
public record Kept(String why, String damaged, String forgotten) {
	/** The reply with what there is to say about it; the same reply when there is nothing. */
	public ToolResult addTo(ToolResult reply) {
		if (forgotten != null) return reply.ok() ? ToolResult.ok(reply.text() + "\n" + forgotten) : reply.adding("; " + forgotten);
		if (why == null && damaged == null) return reply;
		if (reply.ok()) {
			return ToolResult.ok(reply.text() + "\n" + Kv.of("building").put("remembered", why == null ? null : false).put("damaged", damaged).quote("why", why));
		}
		return reply.adding((why == null ? "" : "; the building is not remembered: " + why) + (damaged == null ? "" : "; the damaged file with the one before is now " + damaged));
	}
}
