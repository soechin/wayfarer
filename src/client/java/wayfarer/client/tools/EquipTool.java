package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.equipping.Equipping;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code equip}: put on or take off armor, put something into the off hand or take it back, and answer when the server has confirmed it. */
public final class EquipTool {
	private EquipTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Equipping equipping = new Equipping(control);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("id of what to put on or take off, such as iron_helmet, shield or totem_of_undying"));
		props.add("take_off", Args.flagSchema("true to take it off; leave it out to put it on"));
		props.add("off_hand", Args.flagSchema("true to put any item into your off hand, such as a totem_of_undying, or with take_off to take back only what is there; leave it out for "
			+ "what you wear"));
		registry.register("equip",
			"Puts on anything that you carry and that can be worn, or takes it off: armor for the head, chest, legs and feet, a shield, an elytra, a "
				+ "carved_pumpkin or a head such as zombie_head. With off_hand=true it puts anything else that you carry into your off hand, such as a totem_of_undying. Armor "
				+ "and a shield protect you only while you wear them. It puts on the piece that "
				+ "you name, also over a better one, and what you had there goes into the inventory, which works also when that is full. One call is for one piece; a full set of armor "
				+ "takes four. A shield goes into your off hand also without off_hand, and you raise it by yourself in every fight as long as it is there. Your off hand holds one kind of "
				+ "item at a time, up to a whole stack. While experience comes and no mob is after you, a damaged item with the enchantment mending from your inventory "
				+ "is in your off hand by itself for a moment, in place of the shield or of nothing, and gets repaired. For tools, weapons and blocks call the "
				+ "tool that uses them, for example break_block, attack or place_block: it takes them in hand by itself. Of several pieces of the "
				+ "same item, equip takes the one with the most enchantments, then the one with the most uses left; one that is about to break comes "
				+ "last. A piece with the curse of binding stays in the inventory, because you could not take it off again. take_off=true puts what you wear, or what is in your off hand, "
				+ "back into the inventory. The reply has head=, chest=, legs=, feet= or off_hand= with what you have there now, "
				+ "n= how many when there is more than one, uses= how often it can still be used before it breaks, and took_off= what went back into the "
				+ "inventory. get_status tells under equipment what is in each of these places. When you name an item that is "
				+ "there already, it changes it for a better piece of the same item. When the reply has no took_off= then, you carry no better one.",
			ToolRegistry.Hints.MOVE, Args.schema(props, "take_off", "off_hand"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				boolean takeOff = Args.flag(args, "take_off");
				boolean offHand = Args.flag(args, "off_hand");
				return ActionCall.run("changing what you wear", cancelled, stop -> equipping.start(item, takeOff, offHand, stop));
			});
	}
}
