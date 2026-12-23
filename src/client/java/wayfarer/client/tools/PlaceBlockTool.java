package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.placing.Placing;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code place_block}: place one block within reach and answer when the server has confirmed it. */
public final class PlaceBlockTool {
	private static final String VANILLA = "minecraft:";

	private PlaceBlockTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Placing placing = new Placing(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y; your feet are at the y of pos in status, and the block you stand on is one below"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		props.add("block", Args.textSchema("id of a block that you carry, such as dirt, cobblestone or torch"));
		registry.register("place_block",
			"Place one block that you carry at a position within reach of where you stand. You must see the side of another block "
				+ "next to that position, which it is placed against; the block you stand on hides its own sides, so you cannot build "
				+ "out over a gap from the middle of it. At the y of your feet where you stand, you jump and get the block below you, "
				+ "to build yourself up; you= is where you are then. Grass, water, lava and the like at the position are replaced. Does not walk "
				+ "there, and you cannot choose which way the block faces. Answers when the block is there, with left= how many you "
				+ "still carry, or why it cannot be placed, or when the player pauses you. If you do not carry that block, the error "
				+ "lists the blocks you do carry.",
			ToolRegistry.Hints.PLACE, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String id = Args.text(args, "block");
				String block = id.startsWith(VANILLA) ? id.substring(VANILLA.length()) : id;
				return ActionCall.run("placing a block", cancelled, stop -> placing.start(pos, block, stop));
			});
	}
}
