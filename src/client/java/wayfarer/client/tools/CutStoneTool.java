package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.cutting.Stonecutter;
import wayfarer.core.result.Count;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code cut_stone}: cut blocks at a stonecutter into something else, or list what can be made of them. */
public final class CutStoneTool {
	/** Vanilla: a stonecutter holds one stack at a time, and all that it cuts stacks up to this. */
	private static final int MAX_COUNT = Item.DEFAULT_MAX_STACK_SIZE;

	private CutStoneTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Stonecutter cutter = new Stonecutter(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("stonecutter x"));
		props.add("y", Args.integerSchema("stonecutter y"));
		props.add("z", Args.integerSchema("stonecutter z"));
		props.add("item", Args.textSchema("id of the block to cut, such as stone, copper_block or white_concrete"));
		props.add("result", Args.textSchema("id of what to make of it, such as stone_bricks or stone_brick_stairs; leave it out to hear what can be made "
			+ "of it"));
		props.add("count", Args.integerSchema("how many blocks to cut, 1 to " + MAX_COUNT + "; 1 when left out. Some results come out several at "
			+ "once, such as two slabs of one block"));
		registry.register("cut_stone",
			"Cuts blocks into something else at a stonecutter, for example into stairs, slabs, walls or bricks. It takes blocks of stone, bricks, "
				+ "copper and concrete and many others, such as cobblestone, sandstone, deepslate, quartz_block and packed_ice. For wood call craft. "
				+ "One block gives one of the stairs here; with craft, six blocks give four. Stand within reach of the stonecutter: at most 4 blocks "
				+ "away and in sight of it. Call goto first when you are farther away. When there is none, place one with place_block. Without "
				+ "result it lists everything that can be made of the block, with n= how many come out of one, and carried= how many such blocks you "
				+ "carry; nothing is cut then, and it answers also for blocks that you do not carry. Call it that way first when you do not know the "
				+ "id of the result. With result it cuts all of count or nothing; the error then says what is missing. The reply has made= and n= "
				+ "what came out and how many, carry= how many of that you carry now, used= how many blocks were cut, and left= how many such blocks "
				+ "you still carry. Blocks with a name, and what get_status marks with offhand=true, do not count. When an error says that it may be "
				+ "done already, call get_status and compare the number of blocks with the one that the error names, before you do it again.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "result", "count"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String item = Args.text(args, "item");
				String result = Args.optionalText(args, "result");
				Integer count = Args.optionalInteger(args, "count");
				if (count != null && result == null) return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count needs result, which says what to make");
				ToolResult refused = Count.refusal("count", count, MAX_COUNT);
				if (refused != null) return refused;
				return ActionCall.run("using a stonecutter", cancelled, stop -> cutter.start(pos, item, result, count == null ? 1 : count, stop));
			});
	}
}
