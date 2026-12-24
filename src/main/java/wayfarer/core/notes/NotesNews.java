package wayfarer.core.notes;

import wayfarer.core.observe.News;
import wayfarer.core.result.Kv;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * That there are notes in the world that the player has entered, so that an AI that remembers nothing reads them. The client thread says
 * where the player is, and the MCP threads take the news when they answer.
 */
public final class NotesNews implements News {
	/** Null outside a world. */
	private Supplier<OptionalInt> counter;
	/** Whether the AI knows of the notes in this world. */
	private boolean told;

	/**
	 * The player has entered a world.
	 *
	 * @param counter tells how many notes there are in it, and nothing when they cannot be read. It is asked when the AI is told, on the
	 *                thread of its call, because it waits for the disk
	 */
	public synchronized void enter(Supplier<OptionalInt> counter) {
		this.counter = counter;
		told = false;
	}

	public synchronized boolean inWorld() {
		return counter != null;
	}

	/** The player has left the world. */
	public synchronized void forget() {
		counter = null;
	}

	/** {@code read_notes} has told the AI what there is. */
	public synchronized void told() {
		told = true;
	}

	/** {@inheritDoc} It has to hear of the notes, too, although the player has not entered the world anew. */
	@Override
	public synchronized void connected() {
		told = false;
	}

	/** {@inheritDoc} There is none in a world without notes. */
	@Override
	public List<String> take() {
		Supplier<OptionalInt> untold = untold();
		if (untold == null) return List.of();
		OptionalInt count = untold.get();
		if (count.isEmpty()) return List.of(Kv.of("notes").put("unreadable", true).toString());
		return count.getAsInt() == 0 ? List.of() : List.of(Kv.of("notes").put("n", count.getAsInt()).toString());
	}

	/** Apart from the counting, so that the client thread, which comes here every tick, never waits for the disk. */
	private synchronized Supplier<OptionalInt> untold() {
		if (told) return null;
		told = true;
		return counter;
	}
}
