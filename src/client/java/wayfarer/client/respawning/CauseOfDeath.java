package wayfarer.client.respawning;

import wayfarer.core.respawning.DeathCause;

/** What the server has said about the death of the player. Mixed into {@code LocalPlayer}, of which there is a new one after respawning. */
public interface CauseOfDeath {
	/** Null while the server has not told of a death, also when the player came into the world dead. */
	DeathCause wayfarer$causeOfDeath();

	void wayfarer$diedOf(DeathCause cause);
}
