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
		props.add("x1", Args.integerSchema("x of one corner; east is +x"));
		props.add("y1", Args.integerSchema("y of that corner; your feet are at the y of pos in get_status, and the block you stand on is one below, "
			+ "or at that y if it is a partial one such as a slab or farmland; crops are one above their farmland"));
		props.add("z1", Args.integerSchema("z of that corner; south is +z, north is -z"));
		props.add("x2", Args.integerSchema("x of the opposite corner"));
		props.add("y2", Args.integerSchema("y of the opposite corner"));
		props.add("z2", Args.integerSchema("z of the opposite corner"));
		registry.register("inspect_area",
			"Which block is where in a box between two corners, even those hidden behind other blocks. Call it before you build, dig or place "
				+ "something somewhere, to see how high the ground is, what is in the way, which part is missing, or whether crops are ripe. "
				+ "Both corners belong to the box, and it has at most " + Box.MAX_BLOCKS + " blocks, such as 10 by 10 by 10. One line per kind "
				+ "of block: n= is how many there are, and at= has their positions x,y,z, separated by ; and with a range where the same block "
				+ "goes on, so 1..5,64,-3 is a row of five blocks. Every place that is not listed is air, and air= is how many those are. In "
				+ "brackets is the state of a block where it differs from its default, such as wheat[age=7], which is ripe, oak_door[open=true] "
				+ "or water[level=2], which flows. So a door, chest or stairs without facing= face north, a door without open= is closed, a crop "
				+ "without age= is just planted, and water or lava without level= is a source. A line not_loaded has the places that the game "
				+ "does not know from here: go closer and call this again. A line outside_world has those above or below the world, where no "
				+ "block can be.",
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
