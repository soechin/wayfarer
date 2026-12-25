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
		props.add("item", Args.textSchema("id of what to put on or take off, such as iron_helmet or shield"));
		props.add("take_off", Args.flagSchema("true to take it off; leave it out to put it on"));
		registry.register("equip",
			"Puts on anything that you carry and that can be worn, or takes it off: armor for the head, chest, legs and feet, a shield, an elytra, a "
				+ "carved_pumpkin or a head such as zombie_head. Armor and a shield protect you only while you wear them. When you have crafted or found a "
				+ "piece, call equip with it if you wear nothing in its place, or if it protects better than what you wear there, for example an iron_helmet "
				+ "when you wear a leather_helmet. equip puts on the piece that you name, also over a better one. One call is for one piece; a full set of "
				+ "armor takes four. A shield goes into your off hand, and you raise it by yourself in every fight, so keep one there whenever you have one. "
				+ "For tools, weapons and blocks call the tool that uses them, for example break_block, attack or place_block: it takes them in hand by "
				+ "itself. What you wore in its place goes into the inventory. Of several pieces of the same item, equip takes the one with the most "
				+ "enchantments, then the one with the most uses left; one that is about to break comes last. A piece with the curse of binding stays in the "
				+ "inventory, because you could not take it off again. The reply has worn= what you wear there now, uses= how often it can still be used "
				+ "before it breaks, and took_off= what you took off. get_status marks what you wear with worn=true, and the shield with offhand=true. When a "
				+ "line wearing_out names something that you wear, call equip with that item again: it changes it for a better piece of the same item. When "
				+ "the reply has no took_off=, you carry no better one: put on another kind, or repair it with anvil.",
			ToolRegistry.Hints.MOVE, Args.schema(props, "take_off"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				boolean takeOff = Args.flag(args, "take_off");
				return ActionCall.run("changing what you wear", cancelled, stop -> equipping.start(item, takeOff, stop));
			});
	}
}
