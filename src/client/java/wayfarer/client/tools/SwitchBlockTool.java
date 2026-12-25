package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.switching.Switching;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code switch_block}: open or close a door, work a lever or a button, or set a repeater or the like, and answer when the server has confirmed it. */
public final class SwitchBlockTool {
	private static final int REACH = (int) Player.DEFAULT_BLOCK_INTERACTION_RANGE;

	private SwitchBlockTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Switching switching = new Switching(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y; your feet are at the y of pos in get_status"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		props.add("state", Args.textSchema("what it is to be: open or closed for a door, trapdoor or fence gate, on or off for a lever, 1 to 4 for the "
			+ "delay of a repeater, compare or subtract for a comparator, day or night for a daylight_detector. Leave it out for a button, and for a "
			+ "lever that is to change whatever it is now"));
		registry.register("switch_block",
			"Opens or closes a door, trapdoor or fence gate, switches a lever, presses a button, or sets a repeater, comparator or "
				+ "daylight_detector. Stand within reach of the block: at most " + REACH + " blocks away and in sight of it. Call goto first when you are "
				+ "farther away. Either half of a door will do. For a door of wood or copper on your way, call goto alone: it opens and closes it by itself. "
				+ "Open a fence gate or trapdoor here before you go through it with goto. For an iron_door with a pressure plate of wood or stone right in "
				+ "front of it, call goto alone, too. For any other iron_door and for an iron_trapdoor, switch the lever beside it; when there is none, place "
				+ "one right beside it with place_block first. A button goes off by itself after about a second, so a door that it opens is closed again "
				+ "before your next call. "
				+ "The reply: state= what it is now. changed=false: it was in that state already and stays so, so a call with the same state is safe to "
				+ "repeat. What a lever or button does elsewhere you see there, for example with inspect_area. drops lists what came off the block, such as "
				+ "a torch or lantern that was on it, with pos= where it lies. you= is where you "
				+ "are now, when a trapdoor has opened under you.",
			ToolRegistry.Hints.SWITCH, Args.schema(props, "state"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String state = Args.optionalText(args, "state");
				return ActionCall.run("switching a block", cancelled, stop -> switching.start(pos, state, stop));
			});
	}
}
