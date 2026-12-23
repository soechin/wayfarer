package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.using.Using;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code use}: use an item on the world and answer when the server has confirmed what it did. */
public final class UseTool {
	private UseTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Using using = new Using(control);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("id of an item that you carry: bucket, water_bucket, lava_bucket or flint_and_steel"));
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y; your feet are at the y of pos in get_status, and the block you stand on is one below"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		registry.register("use",
			"Use an item that you carry on a position within reach of where you stand. Does not walk there. "
				+ "bucket: the position is the water or lava to take, which must be a source and not flow; when it flows, the error names the "
				+ "sources you see. "
				+ "water_bucket: the position is where the water is to be, and you must see the side of a block next to it, like for "
				+ "place_block. The water spreads from there; take it back with the bucket when you no longer need it. Water beside or above "
				+ "a source of lava turns the lava into obsidian at once. "
				+ "lava_bucket: the position is where the lava is to be, and it is poured only where water above it or on one of its four sides "
				+ "turns it into obsidian at once, which is how to get obsidian into a certain place. "
				+ "flint_and_steel: the position is where the fire is to be, and you must see the side of a block next to it, too. It lights "
				+ "nothing where the fire would spread to what burns. On an empty place in a complete and empty frame of obsidian it opens the "
				+ "nether portal, with now=nether_portal; now=fire there means that something is wrong with the frame. goto does not walk into "
				+ "a portal: to go through, stand in the frame when you light it, and after 4 seconds you are taken. "
				+ "Answers when it is done, with now= what is at the position and carry= what a bucket has become, or why it cannot be used, or "
				+ "when the player pauses you. To place blocks call place_block, and to wear armor call equip.",
			ToolRegistry.Hints.USE, Args.schema(props), (args, cancelled) -> {
				String item = Args.text(args, "item");
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.run("using an item", cancelled, stop -> using.start(item, pos, stop));
			});
	}
}
