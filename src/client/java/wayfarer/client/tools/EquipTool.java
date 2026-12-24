package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.equipping.Equipping;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code equip}: put on or take off armor and answer when the server has confirmed it. */
public final class EquipTool {
	private EquipTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Equipping equipping = new Equipping(control);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("id of what to put on or take off, such as iron_helmet, iron_boots, shield, elytra or carved_pumpkin"));
		props.add("take_off", Args.flagSchema("true to take it off; it is put on if left out"));
		registry.register("equip",
			"Put on armor or something else to wear that you carry, or take it off. Armor protects you only while you wear it, and crafting it "
				+ "does not put it on. One piece for each call, so a full set takes four. What you wore in its place goes into the inventory. Of "
				+ "several pieces of the same item it puts on the one with the most enchantments, then the one with the most uses left; a good "
				+ "one that is about to break only when there is no other. Never puts on what has the curse of binding, because you could not "
				+ "take it off again. A shield goes into the off hand, where you raise it by yourself in every fight, "
				+ "so always hold one when you have it. Not for tools and weapons: break_block and place_block take things in hand "
				+ "by themselves. get_status marks what you wear with worn=true. Answers when it is done, with worn= what you put on, uses= how "
				+ "often it can still be used before it breaks, and took_off= what you took off. When a line wearing_out says that armor is about to "
				+ "break, call this again to change it for a better piece of the same item, if you carry one.",
			ToolRegistry.Hints.MOVE, Args.schema(props, "take_off"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				boolean takeOff = Args.flag(args, "take_off");
				return ActionCall.run("changing what you wear", cancelled, stop -> equipping.start(item, takeOff, stop));
			});
	}
}
