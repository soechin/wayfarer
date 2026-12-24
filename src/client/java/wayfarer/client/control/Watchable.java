package wayfarer.client.control;

import wayfarer.core.nav.Way;

/** What there is to show of an {@link Action} to the player who watches it. Each is null when there is nothing of the kind. */
public interface Watchable {
	/** What the player is doing, for a call that has to wait, such as {@code walking to 1,2,3}. Never null. */
	String doing();

	/** Where the player is walking. */
	default Way way() {
		return null;
	}
}
