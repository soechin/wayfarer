package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.building.LeftHelpers;
import wayfarer.client.building.Leveling;
import wayfarer.client.control.PlayerControl;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.LevelArea;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code level_ground}: make an area flat, or hollow out a room, and answer when all of it is done or a part of it. */
public final class LevelGroundTool {
	private LevelGroundTool() {
	}

	/** @param left the helper blocks that this tool and the others that dig have left */
	public static void register(ToolRegistry registry, PlayerControl control, LeftHelpers left) {
		Leveling leveling = new Leveling(control, left);
		JsonObject props = new JsonObject();
		props.add("x1", Args.integerSchema("x of one corner of the area, such as 10; east is +x. The area is at most " + LevelArea.MAX_SIDE + " by " + LevelArea.MAX_SIDE));
		props.add("z1", Args.integerSchema("z of that corner, such as -8; south is +z, north is -z"));
		props.add("x2", Args.integerSchema("x of the opposite corner, such as 18. Both corners belong to the area: from 10 to 18 are 9 blocks"));
		props.add("z2", Args.integerSchema("z of the opposite corner, such as 0"));
		props.add("floor_y", Args.integerSchema("y of the blocks that you will stand on, such as 63: one below the y of your feet in get_status when you stand on that floor"));
		props.add("height", Args.integerSchema("how many blocks above the floor are to be free, such as 3 for a room; the floor does not count. On open ground enough "
			+ "for the highest ground, hill or tree in the area, at most " + LevelArea.MAX_HEIGHT));
		registry.register("level_ground",
			"Makes the ground of an area flat, or hollows out a room inside a hill or underground: digs away everything natural above the floor up to the "
				+ "height that you name, and fills the holes in the floor, also those with water in them. One call takes an area in which at most "
				+ BuildRules.MAX_LEFT + " blocks are to be dug and placed: for more, such as a whole hill, call it once for each part. It walks "
				+ "around, picks the best tool and puts up torches that you carry where it is dark, and what it digs comes into your inventory, such as "
				+ "cobblestone and dirt. It works only inside the area and walks there over open ways: for a room in a hill, make the way in with make_path "
				+ "first. It digs only natural blocks, such as stone, dirt, sand, ores, trees and plants, also those that somebody has built with, such as a "
				+ "hut of dirt. It leaves blocks that the world does not make, such as planks, cobblestone and chests, with the ground below them, logs without "
				+ "leaves, stone and ores that would drop nothing because you carry no good enough pickaxe, water and lava above the floor, blocks that hold them "
				+ "back, and the last steps that lead out of a pit. It fills one block deep with blocks that you carry (" + String.join(", ", FloorBlocks.ALL)
				+ "), or in creative mode takes by itself, like those beside the hole if you have them. The reply comes when it is done, or after about "
				+ WorkProgress.MAX_TICKS / WaitLimits.SECOND / 60 + " minutes, in which it digs about 250 blocks of dirt with an iron shovel or 160 of stone with an "
				+ "iron pickaxe: dug= and placed= are how many blocks it has dug and placed, left= how many are still to do. "
				+ "The lines under left say where those are and why= they stay. above= is how many natural "
				+ "blocks lie right on top of the area: the ceiling of a room, or the rest of a hill for which height was too small. "
				+ "To reach higher, it stands on a pillar of "
				+ "blocks that you carry, such as dirt, as high as it has to be, and takes it away again; when you carry too few, why= says how many it takes. "
				+ "helper_blocks are those that it could not take away any more: remove them with break_block. When an error names them, the next call there "
				+ "takes them away and brings you down from them.",
			ToolRegistry.Hints.BREAK, Args.schema(props), (args, cancelled) -> {
				int x1 = Args.integer(args, "x1");
				int z1 = Args.integer(args, "z1");
				int x2 = Args.integer(args, "x2");
				int z2 = Args.integer(args, "z2");
				int height = Args.integer(args, "height");
				ToolResult refused = LevelArea.refusal(x1, z1, x2, z2, height);
				if (refused != null) return refused;
				LevelArea area = LevelArea.of(x1, z1, x2, z2, Args.integer(args, "floor_y"), height);
				return BuildingSite.alone("leveling the ground", () -> ActionCall.runOnceDown("leveling the ground", cancelled, stop -> leveling.start(area, stop)));
			});
	}
}
