package wayfarer.client.attacking;

import wayfarer.client.attacking.Bow.Mark;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.shooting.ShotProgress.Sign;

/** What is no mob, and the AI wants to be shot at. */
interface Target {
	/** What it is and where, such as {@code end_crystal at 1,2,3}. */
	String name();

	/** What it is called on the screen. */
	Phrase title();

	/** Why the player must not shoot at it as things are now, or null. */
	ToolResult refusal();

	Mark mark();

	/** To be called when an arrow has been shot at it. */
	void shot();

	/** What shows by now that an arrow has hit it since then. */
	Sign sign();

	/** The reply for that. */
	Kv hit(int shots);
}
