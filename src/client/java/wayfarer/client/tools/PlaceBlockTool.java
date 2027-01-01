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
		props.add("x", Args.integerSchema("block x, such as 12; east is +x"));
		props.add("y", Args.integerSchema("block y, such as 64; your feet are at the y of pos in get_status, and the block you stand on is one below, "
			+ "or at that y if it is a partial one such as a slab"));
		props.add("z", Args.integerSchema("block z, such as -5; south is +z, north is -z"));
		props.add("block", Args.textSchema("id of a block that you carry, or in creative mode of any block, such as dirt, torch or wheat_seeds. The id under which it stands in the world "
			+ "works, too: oak_wall_sign is an oak_sign on a wall. "
			+ "To choose which way it stands, add that as in commands, such as oak_stairs[facing=east,half=top], oak_log[axis=x] or oak_slab[type=top]"));
		registry.register("place_block",
			"Places one block of any kind that you carry, for example a building block, a torch, a crafting_table, a bed, a sign, seeds or a sapling. "
				+ "In creative mode (mode=creative in get_status) you carry nothing for it: it takes any block that you name by itself. "
				+ "For a whole wall, floor, roof or house, call build, which places all of its blocks. To get over a gap, up a cliff "
				+ "or out of a pit, call goto first, and when it finds no way make_path, which places many blocks by itself. For water, lava and fire, call use with water_bucket, "
				+ "lava_bucket or flint_and_steel. " + ReachText.of("position")
				+ "The new block is placed against the side of a block next to the position. When you see no such side, you walk to where you do, in the same way. "
				+ "What gives way to a block, such as short_grass, "
				+ "water or lava, is replaced. What shows only from an edge of the floor you stand on, such as a place below the eaves of a roof, you place by "
				+ "leaning out over that edge. To build a bridge from blocks of your choice, place one beside the one you stand on, to the north, "
				+ "east, south or west: you lean out in the same way and end up on the new block, ready for the next one. To get higher on the spot, "
				+ "for example to a high log, place one at the y of your feet where you stand: you jump and get it below you, 1 block higher each "
				+ "time. wheat_seeds, beetroot_seeds, carrot, potato, melon_seeds and pumpkin_seeds go above farmland, which use makes with a hoe, "
				+ "nether_wart above soul_sand (for a whole field of crops, call farm), a sapling or sweet_berries above dirt or a grass_block, and cocoa_beans beside a jungle log. Which way a block faces depends on where you stand and what it is placed "
				+ "against: stairs go up away from you, a furnace or chest faces you. A chest becomes one large chest with a single one of the same kind to its left or right "
				+ "when both face the same way, and without facing= it faces as that one does; chest[type=single] stays apart. When it cannot stand as you ask from where you are, you "
				+ "walk to where it can; when no such place is near, the error lists the ways it can stand from where you are. "
				+ "The reply comes when the block is there: left= is how many of it you still carry, or unlimited in creative mode, "
				+ "other_half= where the other half is when it has become half of a large chest, "
				+ "you= where you are when you have moved. falls=true means that it has come down from there, as sand does with nothing below it: call inspect_area to see where it "
				+ "lies. To write on a sign, call write_text next.",
			ToolRegistry.Hints.PLACE, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				WantedBlock block = WantedBlock.parse(Args.text(args, "block"));
				if (block == null) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "block must be an id such as dirt, or with properties such as oak_stairs[facing=east]");
				}
				return ActionCall.runInReach(control, "placing a block", cancelled, stop -> placing.start(pos, block, stop));
			});
	}
}
