package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.eating.Eating;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code eat}: eat or drink something and answer when the server has confirmed it. */
public final class EatTool {
	private EatTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Eating eating = new Eating(control);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("id of something to eat or drink that you carry, such as bread, milk_bucket or potion; when you carry "
			+ "several kinds of potion, with its kind= from get_status, such as potion[healing]"));
		registry.register("eat",
			"Eat or drink one thing that you carry: food, milk_bucket or a potion. You stand still for about 2 seconds, and it does not matter "
				+ "what you look at. While food in get_status is 18 or more you slowly heal, and at 0 you lose health. Most food can only be eaten "
				+ "when food is below 20; golden_apple, honey_bottle, milk_bucket and potions any time. Milk ends all effects on you, good and "
				+ "bad ones. rotten_flesh and chicken, which is raw, can give you hunger, which costs less than they give. Refuses what can harm you: "
				+ "spider_eye, pufferfish, poisonous_potato, suspicious_stew, ominous_bottle, harmful potions, and chorus_fruit, which teleports "
				+ "you. Answers when it is eaten, with food= your food points now, effects= what it gave you and for how long, left= how many of "
				+ "it you still carry, and carry= what remains of it, such as a bowl; or why you cannot eat it, or when the player pauses you. "
				+ "To feed an animal call use.",
			ToolRegistry.Hints.USE, Args.schema(props), (args, cancelled) -> {
				String item = Args.text(args, "item");
				return ActionCall.run("eating", cancelled, stop -> eating.start(item, stop));
			});
	}
}
