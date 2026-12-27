package wayfarer.core.observe;

import wayfarer.core.result.Kv;

import java.util.List;

/**
 * When somebody stops the world with the command {@code /tick freeze}, and when it goes on, so that the AI waits for nothing that cannot happen. The client
 * thread says whether it stands still, and the MCP threads take the news when they answer.
 */
public final class FreezeNews implements News {
	private boolean frozen;
	/** Whether it stood still as far as the AI knows. */
	private boolean told;

	/** @param frozen whether nothing but players moves now */
	public synchronized void see(boolean frozen) {
		this.frozen = frozen;
	}

	/** The player has left the world; the next one has a time of its own. */
	public synchronized void forget() {
		frozen = false;
		told = false;
	}

	/** {@inheritDoc} It says how it is now, so nothing when it has gone on by then. */
	@Override
	public synchronized List<String> take() {
		if (frozen == told) return List.of();
		told = frozen;
		return List.of((frozen ? Kv.of("world_frozen").quote("stopped", "water, crops, redstone, furnaces, mobs, dropped items, weather and the time of day")
			.quote("hint", "go on with what only you do, such as walking, placing and breaking blocks; for the rest, ask the user to end it with /tick unfreeze")
			: Kv.of("world_goes_on")).toString());
	}

	@Override
	public synchronized void connected() {
		told = false;
	}
}
