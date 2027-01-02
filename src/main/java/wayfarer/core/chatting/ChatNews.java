package wayfarer.core.chatting;

import wayfarer.core.observe.News;
import wayfarer.core.result.Kv;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** What the other players say in the chat. The client thread says what it hears, and the MCP threads take the news when they answer. */
public final class ChatNews implements News {
	/**
	 * Design choice: a reply stays short when others have talked for long while the AI did something else. Cost: of more the AI hears only the last ones, and how
	 * many there were before.
	 */
	static final int MOST = 20;

	private final Deque<String> said = new ArrayDeque<>();
	private int leftOut;

	/**
	 * Somebody else has said something.
	 *
	 * @param name      as {@code ForeignText.word} writes it
	 * @param isPrivate whether they have said it to the player alone
	 */
	public synchronized void says(String name, String text, boolean isPrivate) {
		said.add(Kv.of("player_said").put("name", name).put("private", isPrivate ? true : null).quote("text", text).toString());
		if (said.size() <= MOST) return;
		said.remove();
		leftOut++;
	}

	/** {@inheritDoc} What was said before that is over. */
	@Override
	public synchronized void connected() {
		forget();
	}

	/** The player has left the world. */
	public synchronized void forget() {
		said.clear();
		leftOut = 0;
	}

	@Override
	public synchronized List<String> take() {
		List<String> news = new ArrayList<>();
		if (leftOut > 0) news.add(Kv.of("chat_left_out").put("n", leftOut).toString());
		news.addAll(said);
		forget();
		return news;
	}
}
