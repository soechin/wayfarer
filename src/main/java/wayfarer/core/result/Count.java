package wayfarer.core.result;

/** How many of something the AI may ask for, or which one of several. */
public final class Count {
	private Count() {
	}

	/**
	 * Why it cannot be this number, or null.
	 *
	 * @param name  the argument, such as {@code count}
	 * @param value what the AI has said, or null
	 */
	public static ToolResult refusal(String name, Integer value, int most) {
		return value == null || value >= 1 && value <= most ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, name + " must be from 1 to " + most);
	}

	/** The same where any number from 1 on will do, because what there is limits it. */
	public static ToolResult refusal(String name, Integer value) {
		return value == null || value >= 1 ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, name + " must be at least 1");
	}
}
