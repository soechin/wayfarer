package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.world.food.FoodConstants;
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
			"Eats or drinks one thing that you carry: food, milk_bucket or a potion. That takes about 2 seconds. When food in get_status is below "
				+ FoodConstants.HEAL_LEVEL + ", call eat until it is " + FoodConstants.HEAL_LEVEL + " or more: from there on you slowly heal, and at "
				+ FoodConstants.STARVE_LEVEL + " you lose health. Most food can be eaten only when food is below " + FoodConstants.MAX_FOOD + "; "
				+ "golden_apple, enchanted_golden_apple, honey_bottle, milk_bucket and potions at any time. Milk ends all effects on you, good and bad ones. "
				+ "rotten_flesh and chicken, which is raw, are worth it: they can give you hunger, but that costs less than they give. It refuses only what "
				+ "can harm you: spider_eye, pufferfish, poisonous_potato, suspicious_stew, ominous_bottle, harmful potions, and chorus_fruit, which "
				+ "teleports you. Eat something else then. To feed an animal, call use. "
				+ "The reply: food= your food points now, effects= what it gave you and for how long, left= how many of it you still carry, carry= what "
				+ "remains of it, such as a bowl.",
			ToolRegistry.Hints.USE, Args.schema(props), (args, cancelled) -> {
				String item = Args.text(args, "item");
				return ActionCall.run("eating", cancelled, stop -> eating.start(item, stop));
			});
	}
}
