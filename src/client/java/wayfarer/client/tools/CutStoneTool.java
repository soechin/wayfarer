package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.cutting.Stonecutter;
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
		props.add("result", Args.textSchema("id of what to make of it, such as stone_bricks or stone_brick_stairs; if left out you only hear what can "
			+ "be made of it"));
		props.add("count", Args.integerSchema("how many blocks to cut, 1 to " + MAX_COUNT + "; 1 if left out. Some results come out several at once"));
		registry.register("cut_stone",
			"Cut blocks of stone, bricks, copper, concrete, packed ice and the like that you carry into stairs, slabs, walls, bricks and more, at a "
				+ "stonecutter that you see within reach of where you stand. Stairs cost fewer blocks here than with craft, and nothing has to be made in "
				+ "between. Without result it only lists what can be made of the block, with n= how many come out of one, and carried= how many such blocks "
				+ "you carry. With result it cuts count blocks, all or none, and answers with n= how many were made, carry= how many of that you carry now, "
				+ "used= the blocks that were cut, and left= those you still carry. When you carry too few, or there is no room for everything, nothing is "
				+ "cut and the error has the numbers. When something stops you right after taking what comes out, such as a mob, the error says that it may "
				+ "be done already and how to tell. Never cuts blocks that have a name, or that you have in the off hand. Does not walk there or place a "
				+ "stonecutter.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "result", "count"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String item = Args.text(args, "item");
				String result = Args.optionalText(args, "result");
				Integer count = Args.optionalInteger(args, "count");
				if (count != null && result == null) return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count needs result, which says what to make");
				if (count != null && (count < 1 || count > MAX_COUNT)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count must be from 1 to " + MAX_COUNT);
				}
				return ActionCall.run("using a stonecutter", cancelled, stop -> cutter.start(pos, item, result, count == null ? 1 : count, stop));
			});
	}
}
