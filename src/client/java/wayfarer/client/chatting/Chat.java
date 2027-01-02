package wayfarer.client.chatting;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.util.StringUtil;
import wayfarer.client.ClientThread;
import wayfarer.core.chatting.ChatNews;
import wayfarer.core.chatting.Saying;
import wayfarer.core.control.Handoff;
import wayfarer.core.result.ForeignText;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** The chat of the game: what the others say there goes to the news, and the AI can say something itself. It needs no keys, so it works beside any action. */
public final class Chat {
	/** Design choice: as long as other tools wait for the server to confirm something. Cost: on a server that hides the message the AI waits that long. */
	private static final long SHOWN_SECONDS = 5;

	/**
	 * What the AI has said.
	 *
	 * @param reply completes when the server shows it, or at once when it was refused
	 */
	private record Sent(Saying saying, CompletableFuture<ToolResult> reply) {
	}

	private final ChatNews news;
	/** What was said last, or null. Client thread only. */
	private Sent sent;
	/** When that was, in nanoseconds. A call reads it only after the client thread has answered the one before. */
	private long sentAt = System.nanoTime() - TimeUnit.MINUTES.toNanos(1);

	private Chat(ChatNews news) {
		this.news = news;
	}

	/** Keeps {@code news} up to date. */
	public static Chat register(ChatNews news) {
		Chat chat = new Chat(news);
		ClientReceiveMessageEvents.CHAT.register((_, message, sender, type, _) -> chat.hear(message, sender, type));
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.player == null) news.forget();
		});
		return chat;
	}

	/** Says it, and answers when the server has shown it to the players. Not on the client thread. One at a time, so that the server does not take it for spam. */
	public synchronized ToolResult say(Saying saying) throws Exception {
		Thread.sleep(Saying.waitMs(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - sentAt)));
		CompletableFuture<ToolResult> reply = ClientThread.call(() -> send(saying));
		try {
			return Handoff.await(reply, TimeUnit.SECONDS.toMillis(SHOWN_SECONDS));
		} catch (TimeoutException _) {
			return Saying.notShown(SHOWN_SECONDS);
		}
	}

	private CompletableFuture<ToolResult> send(Saying saying) {
		Minecraft mc = Minecraft.getInstance();
		ToolResult refused = Saying.refusal(mc.player != null, mc.computeChatAbilities().canSendMessages());
		if (refused == null) refused = saying.refusal(StringUtil::filterText);
		if (refused != null) return CompletableFuture.completedFuture(refused);
		sent = new Sent(saying, new CompletableFuture<>());
		sentAt = System.nanoTime();
		mc.player.connection.sendChat(saying.text());
		return sent.reply();
	}

	/** @param sender null for what no player says, such as the console of the server; {@code message} is null then as well */
	private void hear(PlayerChatMessage message, GameProfile sender, ChatType.Bound type) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || sender == null) return;
		if (!sender.id().equals(player.getUUID())) {
			news.says(ForeignText.word(sender.name()), message.decoratedContent().getString(), type.chatType().is(ChatType.MSG_COMMAND_INCOMING));
		} else if (sent != null && message.signedContent().equals(sent.saying().text())) {
			sent.reply().complete(sent.saying().said());
		}
	}
}
