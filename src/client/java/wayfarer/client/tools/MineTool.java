package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.mining.Mining;
import wayfarer.client.road.Torches;
import wayfarer.core.breaking.ToolWish;
import wayfarer.core.mining.Amount;
import wayfarer.core.mining.GatherRules;
import wayfarer.core.mining.Tunnel;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.HelperBlocks;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

import java.util.stream.Stream;

/** {@code mine}: take a vein of ore, a tree, or ground and rock by digging a tunnel, and answer when there is as much of it as the AI wants. */
public final class MineTool {
	private MineTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Mining mining = new Mining(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("for a vein or a tree: x of one block of the vein, or of one log or stem, such as 12; east is +x"));
		props.add("y", Args.integerSchema("y of that block, such as 58"));
		props.add("z", Args.integerSchema("z of that block, such as -5; south is +z, north is -z"));
		props.add("block", Args.textSchema("for ground or rock, in place of x, y and z: the id of the kind of block to get, such as stone"));
		props.add("count", Args.integerSchema("how many blocks you want, 1 to " + Amount.MOST));
		ToolArgs.addTo(props);
		registry.register("mine",
			"Mines ore, fells trees and digs ground or rock until it has count blocks, and picks up what drops. With the right tool it rounds count up to a "
				+ "whole: the whole vein, the whole tree, or whole rows of a tunnel and all of the stairs down to it. Without it, such as logs without an axe or "
				+ "dirt without a shovel, it takes exactly count. Ore and rock need a pickaxe that is good enough: without one nothing is dug, and the error names the one to craft.\n"
				+ "It uses the best tool that you carry, and one with silk touch last. To choose another one, such as a pickaxe with fortune for diamond_ore, give tool or enchantment. "
				+ "Only such a tool is used then for the blocks that count, and the best one for what is in the way. You have to carry it, and the block has to drop something with "
				+ "it; the error lists the tools that you carry.\n"
				+ "For a vein or a tree, give x, y and z of one ore block, one log of a tree with leaves, or one "
				+ "crimson_stem or warped_stem of a huge fungus, as find_blocks and get_surroundings list them, up to " + PathFinder.MAX_DISTANCE + " "
				+ "blocks away. It goes there by itself and takes that block and those of the same kind that touch it or each other, also at a corner; "
				+ "iron_ore and deepslate_iron_ore are one kind. To ore it digs its own way through natural blocks, from the cave, tunnel or ground from which it is "
				+ "there soonest; to a tree it walks. When something else lies in between, such as a gap, water, lava or a building, call goto to a place beside it first, and make_path when goto finds no way. "
				+ "For the upper logs of a tree it stands on up to " + HelperBlocks.MAX_PILLAR + " "
				+ "blocks that you carry (" + String.join(", ", FloorBlocks.ALL) + ") and takes them away again. The logs that it does not reach in this way stay. "
				+ "Where it digs a hole into a floor to get at ore, it puts such a block back.\n"
				+ "For ground or rock, give block, such as stone, dirt, sand, gravel or clay; stone drops cobblestone, and dirt includes grass_block. packed_ice, blue_ice and sculk take enchantment=silk_touch. It digs a "
				+ "tunnel " + Tunnel.SIDE + " wide and " + Tunnel.SIDE + " high, row after row in one direction. It begins at a wall within " + GatherRules.NEAR
				+ " blocks, or digs stairs down to where it can begin. The next call for that block goes on from the end of the tunnel, from up to " + PathFinder.MAX_DISTANCE
				+ " blocks away. Other natural blocks in a row are dug as well and do not count. Where water, lava or something that may be built is beside the next "
				+ "row, the tunnel ends, and another one begins. For any other block, such as a melon, call break_block.\n"
				+ "On its way and in the tunnel it puts up a torch that you carry about every " + Torches.LIGHT + " blocks where it is dark, so that no monsters appear there.\n"
				+ "The reply comes within a minute: n= is how many it has mined, left= how many of the vein or tree are still there, torches= how many torches it "
				+ "has put up. The lines under got are what has come into your "
				+ "inventory, those under left where the other blocks are and why= they stay, such as lava beside them, and those under drops what "
				+ "still lies there: go to it with goto. When it has ended early, stopped= says why. For time_up, call it again to go on, for a vein or tree with "
				+ "one of the blocks under left. For no_more, call it for another vein or tree, or, when why= says that you carry too few blocks to stand on, get "
				+ "some and call it again. For none_near, call goto with nearest=, then call it again. For inventory_full, make room with drop or chest first, and for no_tool or tool_wears_out, "
				+ "craft or choose another tool first. For stuck, choose another vein, tree or place.",
			ToolRegistry.Hints.BREAK, Args.schema(props, "x", "y", "z", "block", ToolArgs.TOOL, ToolArgs.ENCHANTMENT), (args, cancelled) -> {
				int count = Args.integer(args, "count");
				ToolResult refused = Amount.refusal(count);
				if (refused != null) return refused;
				ToolWish wish = ToolArgs.read(args);
				String block = Args.optionalText(args, "block");
				if (block == null) {
					BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
					return ActionCall.runOnceDown("mining", cancelled, stop -> mining.start(pos, count, wish, stop));
				}
				if (Stream.of("x", "y", "z").anyMatch(args::has)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "block and x, y and z exclude each other",
						"give x, y and z for a vein of ore or a tree, or block for ground or rock");
				}
				return ActionCall.runOnceDown("mining", cancelled, stop -> mining.gather(block, count, wish, stop));
			});
	}
}
