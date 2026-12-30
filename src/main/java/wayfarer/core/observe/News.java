package wayfarer.core.observe;

import java.util.List;

/** Something the AI learns about without asking, from the end of whatever it is told next. */
public interface News {
	/** A line for each thing that is new since the last call. Called on any thread. */
	List<String> take();

	/** A call of the AI begins, whatever it is. Called on any thread, as is {@link #callEnds}. */
	default void callBegins() {
	}

	/** It is answered, with or without the news. */
	default void callEnds() {
	}

	/** An AI has connected, which knows nothing of what the one before it was told. Most news is only of what happens from now on. */
	default void connected() {
	}
}
