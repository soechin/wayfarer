package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.switching.Switching;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code switch_block}: open or close a door, work a lever or a button, or set a repeater or the like, and answer when the server has confirmed it. */
public final class SwitchBlockTool {
	private SwitchBlockTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Switching switching = new Switching(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y; your feet are at the y of pos in get_status"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		props.add("state", Args.textSchema("what it shall be: open or closed for a door, trapdoor or fence gate, on or off for a lever, 1 to 4 for the "
			+ "delay of a repeater, compare or subtract for a comparator, day or night for a daylight_detector. Leave it out for a button, and for a "
			+ "lever that shall change in any case"));
		registry.register("switch_block",
			"Open or close a door, trapdoor or fence gate, switch a lever, press a button, or set a repeater, comparator or "
				+ "daylight_detector, within reach of where you stand. Either half of a door will do. Does not walk there. When it is in that "
				+ "state already, nothing is clicked (changed=false), so another call with the same state does no harm. What you have in hand "
				+ "does not matter and is not used. iron_door and iron_trapdoor do not open by hand, but with a button, lever or pressure plate "
				+ "beside them. A button goes off by itself after about a second. What a lever or button does elsewhere is not told, so look "
				+ "there, such as with inspect_area. goto opens the doors on its way by itself, but walks through a "
				+ "fence gate only when it is open. What was attached to the block, such as a torch or lantern, can come off, and drops lists it "
				+ "then. Does not open a trapdoor under you when the fall would be dangerous; after a safe one, you= is where you are. Answers when "
				+ "the server has confirmed it, with state= what it is now, or why it cannot be done, or when the player pauses you.",
			ToolRegistry.Hints.SWITCH, Args.schema(props, "state"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String state = Args.optionalText(args, "state");
				return ActionCall.run("switching a block", cancelled, stop -> switching.start(pos, state, stop));
			});
	}
}
