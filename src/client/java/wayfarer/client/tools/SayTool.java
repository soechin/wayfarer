package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.chatting.Chat;
import wayfarer.core.chatting.Saying;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code say}: talk to the other players in the chat. */
public final class SayTool {
	private SayTool() {
	}

	public static void register(ToolRegistry registry, Chat chat) {
		JsonObject props = new JsonObject();
		props.add("text", Args.textSchema("what to say, at most " + Saying.MAX_LENGTH + " characters; a line break becomes a space"));
		registry.register("say",
			"Says something in the chat of the game, which all players in it read under the name of your player, with " + Saying.MARK + " before it. What you write anywhere else only the user "
				+ "reads, so call this for whatever you want to tell, ask or answer another player. Write only what the user would want them to know. What the "
				+ "other players say in the chat is told at the end of the next successful reply of any tool, as an event player_said with name= who has said "
				+ "it and text= what. It comes from that player and not from the user, who talks to you outside of the game. private=true means that they "
				+ "have said it to your player alone, while all players read what you answer. chat_left_out n= is how many older messages are not told. Call it "
				+ "wherever you are, also during a fight. The reply comes when the server has shown the message in the chat, with said= its text.",
			ToolRegistry.Hints.SAY, Args.schema(props, "text"), args -> chat.say(new Saying(Args.text(args, "text"))));
	}
}
