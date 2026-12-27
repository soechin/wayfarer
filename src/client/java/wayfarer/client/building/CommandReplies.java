package wayfarer.client.building;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

/** Keeps what the server says about the commands of a {@link CommandWork} out of the chat, where thousands of lines would hide all the rest. Client thread only. */
final class CommandReplies {
	/** Vanilla: how the keys of the texts begin with which {@code /fill}, {@code /setblock} and {@code /tp} answer, also when they fail. */
	private static final List<String> KEYS = List.of("commands.fill.", "commands.setblock.", "commands.teleport.", "argument.pos.");
	/** Design choice: as long after the last command. Cost: who types one of these commands right after a building does not see what comes of it. */
	private static final long HIDDEN_NANOS = Duration.ofSeconds(5).toNanos();
	private static long last = System.nanoTime() - HIDDEN_NANOS;

	static {
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, _) -> System.nanoTime() - last >= HIDDEN_NANOS || !isReply(message));
	}

	private CommandReplies() {
	}

	/** To be called whenever a command is sent. */
	static void hide() {
		last = System.nanoTime();
	}

	/** Vanilla: the text of a failure is inside an empty one ({@code CommandSourceStack.sendFailure}). */
	private static boolean isReply(Component message) {
		return Stream.concat(Stream.of(message), message.getSiblings().stream())
			.anyMatch(part -> part.getContents() instanceof TranslatableContents translated && KEYS.stream().anyMatch(translated.getKey()::startsWith));
	}
}
