package wayfarer.core.respawning;

import wayfarer.core.observe.News;
import wayfarer.core.result.Kv;

import java.util.List;

/**
 * That the player has died, for an AI that does not hear it from {@code respawn}, because they came back by hand or the world brought them
 * back at once. The client thread says what happens, and the MCP threads take the news when they answer.
 *
 * <p>Design choice: only the last death is kept, because the player can die many times before an AI plays. Cost: the AI does not hear where
 * the things of an earlier one lie.
 */
public final class DeathNews implements News {
	private String line;

	/** @param pos where the player died, such as {@code 1,2,3} */
	public synchronized void died(DeathCause cause, String dim, String pos) {
		line = Kv.of("died").put("of", cause.of()).put("killer", cause.killer()).put("dim", dim).put("pos", pos).quote("hint", "when health=0, call respawn first; " + cause.next("pos", "dim")).toString();
	}

	/** The AI is told in another way, or the player has left the world. */
	public synchronized void forget() {
		line = null;
	}

	@Override
	public synchronized List<String> take() {
		List<String> told = line == null ? List.of() : List.of(line);
		line = null;
		return told;
	}
}
