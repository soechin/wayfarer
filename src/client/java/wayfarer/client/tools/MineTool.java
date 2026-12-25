package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.mining.Mining;
import wayfarer.core.mining.MineRules;
import wayfarer.core.road.FloorBlocks;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code mine}: take a whole vein of ore or a whole tree, and answer when all of it is done or a part of it. */
public final class MineTool {
	private MineTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Mining mining = new Mining(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("x of one block of the vein or of one log of the tree; east is +x"));
		props.add("y", Args.integerSchema("block y"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		registry.register("mine",
			"Mine a whole vein of ore or fell a whole tree: name one ore block or log, as find_blocks tells you, up to 64 blocks away. Digs it and all "
				+ "blocks of the same kind that touch it or each other, also at a corner, with iron_ore and deepslate_iron_ore as one kind; walks to "
				+ "what is out of reach, digs a way through natural blocks to ore, and picks up what drops. For the upper logs of a tree it "
				+ "stands on up to " + MineRules.MAX_PILLAR + " blocks that you carry (" + String.join(", ", FloorBlocks.ALL) + " or its logs) and takes them away "
				+ "again; what is higher is left. Refuses before it digs when nothing you carry would make the ore drop anything, and names the "
				+ "pickaxe you need; also logs without grown leaves, which may be a building. Leaves blocks alone that hold back water or lava, or whose "
				+ "drop would fall into lava. Puts up torches that you carry where it is dark on the way to ore, about one every 14 blocks, so that no "
				+ "monsters appear there: craft some before you go underground. "
				+ "Answers within a minute: n= is how many are mined, left= how many are not, with where they are and why, torches= how many it put up. If "
				+ "stopped=time_up, call it again with one of the blocks under left. Also stops when the inventory is full, the tool breaks, a mob attacks "
				+ "or the player pauses you.",
			ToolRegistry.Hints.BREAK, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.runOnceDown("mining", cancelled, stop -> mining.start(pos, stop));
			});
	}
}
