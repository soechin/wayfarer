package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.placing.Placing;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code place_block}: place one block within reach and answer when the server has confirmed it. */
public final class PlaceBlockTool {
	private PlaceBlockTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Placing placing = new Placing(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y; your feet are at the y of pos in get_status, and the block you stand on is one below, "
			+ "or at that y if it is a partial one such as a slab"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		props.add("block", Args.textSchema("id of a block that you carry, such as dirt, cobblestone, torch or wheat_seeds; if it matters which way it "
			+ "faces, with that as in commands, such as oak_stairs[facing=east,half=top], oak_log[axis=x] or oak_slab[type=top]"));
		registry.register("place_block",
			"Place one block that you carry at a position within reach of where you stand. You must see the side of another block "
				+ "next to that position, which it is placed against. To build a bridge, place a block beside the one you stand on, north, "
				+ "east, south or west and not diagonal: you lean out over the edge and end up on the new block, ready for the next one. "
				+ "To build yourself up, place one at the y of your feet where you stand: you jump and get it below you. you= is where you "
				+ "are after that. Grass, water, lava and the like at the position are replaced. Does not walk "
				+ "there otherwise. To plant, till the ground with a hoe (call use), and place wheat_seeds, beetroot_seeds, carrot, potato, melon_seeds "
				+ "or pumpkin_seeds at the position above the farmland; nether_wart goes above soul_sand, a sapling or sweet_berries above dirt or a "
				+ "grass_block, and cocoa_beans beside a jungle log. Which way a block faces depends on where you stand and what it is placed against: stairs go up away "
				+ "from you, a furnace or chest faces you. When the block cannot stand the way you ask for from here, the error lists the "
				+ "ways it can. Answers when the block is there, with left= how many you "
				+ "still carry, or why it cannot be placed, or when the player pauses you. If you do not carry that block, the error "
				+ "lists the blocks you do carry.",
			ToolRegistry.Hints.PLACE, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				WantedBlock block = WantedBlock.parse(Args.text(args, "block"));
				if (block == null) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "block must be an id such as dirt, or with properties such as oak_stairs[facing=east]");
				}
				return ActionCall.run("placing a block", cancelled, stop -> placing.start(pos, block, stop));
			});
	}
}
