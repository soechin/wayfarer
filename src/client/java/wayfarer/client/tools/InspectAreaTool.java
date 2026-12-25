package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import wayfarer.client.ClientThread;
import wayfarer.client.world.AreaBlocks;
import wayfarer.core.observe.AreaList;
import wayfarer.core.observe.Box;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code inspect_area}: which block is where in a small box. */
public final class InspectAreaTool {
	private InspectAreaTool() {
	}

	public static void register(ToolRegistry registry) {
		JsonObject props = new JsonObject();
		props.add("x1", Args.integerSchema("x of one corner, such as 10; east is +x"));
		props.add("y1", Args.integerSchema("y of that corner, such as 63; your feet are at the y of pos in get_status, and the block you stand on is one below, "
			+ "or at that y if it is a partial one such as a slab or farmland; crops are one above their farmland"));
		props.add("z1", Args.integerSchema("z of that corner, such as -8; south is +z, north is -z"));
		props.add("x2", Args.integerSchema("x of the opposite corner, such as 19"));
		props.add("y2", Args.integerSchema("y of the opposite corner, such as 68"));
		props.add("z2", Args.integerSchema("z of the opposite corner, such as 1"));
		registry.register("inspect_area",
			"Shows which block is where in a box between two corners, also those hidden behind other blocks. Both corners belong to the box, and it has at most "
				+ Box.MAX_BLOCKS + " blocks, such as 10 by 10 by 10; for a larger place, call it once for each part. "
				+ "Call it before you build, dig or place blocks by hand: it shows how high the ground is, what is in the way, which part is missing, and whether "
				+ "crops are ripe. To look for a kind of block farther around, call find_blocks. "
				+ "The reply has one line per kind of block: n= is how many there are, and at= their positions x,y,z, separated by ; and with a range where the "
				+ "same block goes on, so 1..5,64,-3 is a row of five blocks. Every place that no line names is air, and air= is how many those are. In brackets is the "
				+ "state of a block where it differs from its default, such as wheat[age=7], which is ripe, oak_door[open=true] or water[level=2], which flows. "
				+ "So a door, chest or stairs that show no facing= face north, a door that shows no open= is closed, a crop that shows no age= has just been "
				+ "planted, and water or lava that shows no level= is a source. "
				+ "A line not_loaded names the places that the game does not know from here: go closer with goto and call it again. A line outside_world names "
				+ "those above or below the world, where nothing can be built.",
			ToolRegistry.Hints.READ, Args.schema(props), args -> {
				Box area = Box.between(Args.integer(args, "x1"), Args.integer(args, "y1"), Args.integer(args, "z1"),
					Args.integer(args, "x2"), Args.integer(args, "y2"), Args.integer(args, "z2"));
				return ClientThread.call(() -> inspect(area));
			});
	}

	private static ToolResult inspect(Box area) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		ToolResult refused = area.refusal();
		return refused != null ? refused : ToolResult.ok(AreaList.describe(area, new AreaBlocks(mc.level)));
	}
}
