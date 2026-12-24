package wayfarer.core.result;

/**
 * What a tool returns to the AI.
 * Success: text written by the tool. Failure: one line {@code ERR <CODE> | <reason> | hint=<next>}.
 *
 * @param reason of an error, for an action that has to say it in other words because this was only a part of it; otherwise null
 */
public record ToolResult(boolean ok, String text, ErrorCode code, String reason) {
	public static ToolResult ok(String text) {
		return new ToolResult(true, text, null, null);
	}

	public static ToolResult ok(Kv kv) {
		return ok(kv.toString());
	}

	/** Uses the error code's default hint. */
	public static ToolResult error(ErrorCode code, String reason) {
		return error(code, reason, null);
	}

	/**
	 * @param reason one short English sentence
	 * @param hint   the next step; null uses {@link ErrorCode#hint()}, blank gives none
	 */
	public static ToolResult error(ErrorCode code, String reason, String hint) {
		if (reason == null || reason.isBlank()) throw new IllegalArgumentException("reason must not be blank");
		String h = hint == null ? code.hint() : hint.isBlank() ? null : hint;
		String why = oneLine(reason);
		StringBuilder sb = new StringBuilder("ERR ").append(code.name()).append(" | ").append(why);
		if (h != null) sb.append(" | hint=").append(oneLine(h));
		return new ToolResult(false, sb.toString(), code, why);
	}

	private static String oneLine(String s) {
		return s.strip().replace("\r", " ").replace("\n", " ");
	}
}
