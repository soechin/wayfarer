package com.wayfarer.core.result;

/**
 * What a tool returns to the AI.
 * Success: text written by the tool. Failure: one line {@code ERR <CODE> | <reason> | hint=<next>}.
 */
public record ToolResult(boolean ok, String text, ErrorCode code) {
	public static ToolResult ok(String text) {
		return new ToolResult(true, text, null);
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
		StringBuilder sb = new StringBuilder("ERR ").append(code.name()).append(" | ").append(oneLine(reason));
		if (h != null) sb.append(" | hint=").append(oneLine(h));
		return new ToolResult(false, sb.toString(), code);
	}

	private static String oneLine(String s) {
		return s.strip().replace("\r", " ").replace("\n", " ");
	}
}
