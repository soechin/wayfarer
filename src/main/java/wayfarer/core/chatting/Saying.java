package wayfarer.core.chatting;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * What the AI wants to say in the chat.
 *
 * @param text as the players read it, with {@link #MARK} before it
 */
public record Saying(String text) {
	/** Tells the others that the AI says it, because the message stands under the name of the user. */
	public static final String MARK = "[AI]";
	private static final String START = MARK + " ";
	/** Vanilla: the longest message that the server takes ({@code SharedConstants.MAX_CHAT_LENGTH}), without the mark. */
	public static final int MAX_LENGTH = 256 - START.length();
	/**
	 * Derived: vanilla adds 20 for each message, takes 1 away with each tick, and throws out who gets to 200 ({@code ServerGamePacketListenerImpl.chatSpamThrottler}
	 * with the 10 seconds that {@code server.properties} has at first). With 20 ticks between two messages it never adds up. Cost: a message waits up to a second.
	 */
	private static final long APART_MS = 1_000;
	/** Vanilla: what begins with it is a command when a player types it ({@code ChatScreen.handleChatInput}). */
	private static final String COMMAND = "/";
	private static final Pattern SPACES = Pattern.compile("\\s+");

	public Saying {
		String own = SPACES.matcher(text).replaceAll(" ").strip();
		// The AI can write it itself, because it reads it in the replies.
		text = START + (own.startsWith(MARK) ? own.substring(MARK.length()).strip() : own);
	}

	/** How many milliseconds this has to wait when the last message was sent so many ago. */
	public static long waitMs(long sinceLast) {
		return Math.max(0, APART_MS - sinceLast);
	}

	/**
	 * Why this cannot be said, or null.
	 *
	 * @param allowed leaves out the characters that the game does not take: the server throws out who sends one
	 */
	public ToolResult refusal(UnaryOperator<String> allowed) {
		if (text.startsWith(START + COMMAND)) return invalid("the text begins with / as a command does, and say only talks", "begin it with another character");
		int length = text.length() - START.length();
		if (length > MAX_LENGTH) {
			return invalid("the text has " + length + " characters, and a message has room for " + MAX_LENGTH, "shorten it, or say the rest with another call");
		}
		return text.equals(allowed.apply(text)) ? null : invalid("the text has a character that the game does not allow in one", "leave out \u00a7 and control characters");
	}

	/** Why nothing can be said here at all, or null. */
	public static ToolResult refusal(boolean inWorld, boolean canChat) {
		if (!inWorld) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		return canChat ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "the chat is turned off in the options of the game or for the account of the user",
			"tell the user that, and go on without it");
	}

	/** The reply once the server has shown it to the players. */
	public ToolResult said() {
		return ToolResult.ok(Kv.of("OK").quote("said", text).toString());
	}

	/** The reply when it has not for so many seconds. */
	public static ToolResult notShown(long seconds) {
		return ToolResult.error(ErrorCode.NOT_SAID, "the server has not shown the message in the chat for " + seconds + " seconds");
	}

	private static ToolResult invalid(String reason, String hint) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint);
	}
}
