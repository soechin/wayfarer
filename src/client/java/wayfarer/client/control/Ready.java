package wayfarer.client.control;

import wayfarer.core.result.ToolResult;

/**
 * What came of looking whether the player can do something: the action to do it with, or the reply when there is nothing to start.
 *
 * @param action does it once it is started; otherwise null
 * @param answer the reply when there is no action, such as why the player may not do that; otherwise null
 */
public record Ready(Action action, ToolResult answer) {
	public static Ready to(Action action) {
		return new Ready(action, null);
	}

	public static Ready answered(ToolResult answer) {
		return new Ready(null, answer);
	}
}
