package wayfarer.client.control;

import wayfarer.core.control.LateScreen;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** One click with the use key on something that has a screen, see {@link Station}. One for each action. Client thread only. */
public interface Click {
	/** Looks at it and clicks on it in the coming tick, if nothing is in the way. */
	void click();

	/** Whether the server has been sent the click. */
	boolean clicked();

	/** The error when something has kept the player from clicking on it: what that was, and what to do about it. */
	ToolResult blocked(ErrorCode code);

	/** For how long its screen is still expected when the action is over before it has opened. */
	LateScreen lateScreen();

	/** The number of the last such click that the client sent to the server, also of one that the player made. */
	int lastSent();

	/** The number of the last such click that the server has answered; without a meaning when it answers none. */
	int acknowledged();
}
