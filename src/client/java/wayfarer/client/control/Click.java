package wayfarer.client.control;

import wayfarer.core.control.LateScreen;

/** One click with the use key on something that has a screen, see {@link Station}. One for each action. Client thread only. */
public interface Click {
	/** Looks at it and clicks on it in the coming tick, if nothing is in the way. */
	void click();

	/** Whether the server has been sent the click. */
	boolean clicked();

	/** What has kept the player from clicking on it. */
	String obstacle();

	/** How long its screen is still expected when the action is over before it has opened. */
	LateScreen lateScreen();
}
