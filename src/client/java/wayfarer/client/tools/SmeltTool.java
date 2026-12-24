package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.smelting.Smelting;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.smelting.FurnaceNews;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code smelt}: take out of a furnace what is done, put in what is to be smelted, and answer while it burns. */
public final class SmeltTool {
	/** Vanilla: a slot of a furnace holds one stack. */
	private static final int MAX_COUNT = Item.DEFAULT_MAX_STACK_SIZE;

	private SmeltTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control, FurnaceNews news) {
		Smelting smelting = new Smelting(control, news);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("furnace x"));
		props.add("y", Args.integerSchema("furnace y"));
		props.add("z", Args.integerSchema("furnace z"));
		props.add("item", Args.textSchema("id of the item to put in, such as raw_iron, beef or oak_log; leave it out to only take out what is done, or to only add fuel"));
		props.add("count", Args.integerSchema("how many of item to put in, 1 to " + MAX_COUNT + "; 1 if left out"));
		props.add("fuel", Args.textSchema("id of the item to burn, such as coal or oak_planks. Only as many are put in as it takes. Leave it out "
			+ "if the furnace has enough"));
		registry.register("smelt",
			"Smelt or cook items in a furnace that you see within reach of where you stand. First takes out what is done, then puts in item and "
				+ "fuel, and answers at once: smelting takes 10 seconds for each item, so do something else meanwhile. A blast furnace takes only "
				+ "ores, raw metal, and tools and armor of metal, and a smoker only food, and both take 5 seconds for each item. A large load is done "
				+ "sooner when you split it over several furnaces, with one call for each. Call it again "
				+ "with only the position to take out what is done, or with only fuel to add what is missing for the items in there. When "
				+ "everything is done, the next reply of any tool ends with the event smelt_done, or with smelt_stopped if the furnace goes out "
				+ "too early or is gone. A furnace stands still while you are far away. "
				+ "Does not walk there or place a furnace. Puts in all or nothing: if you carry too "
				+ "little fuel, the error lists the fuels you carry and for how many items each is enough. Damaged, enchanted and renamed "
				+ "items are not put in. The reply has took= what was done, with n= how many and carry= how many you carry now; fuel_added=; "
				+ "fuel_back= the fuel that was taken out for another one; and smelting= what is being smelted, with left= how many, "
				+ "and fuel_for= for how many of them there is fuel if not for all. done= is how many got done in the meantime and are still "
				+ "in there.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "item", "count", "fuel"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String item = Args.optionalText(args, "item");
				Integer count = Args.optionalInteger(args, "count");
				String fuel = Args.optionalText(args, "fuel");
				if (count != null && item == null) return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count needs item");
				if (count != null && (count < 1 || count > MAX_COUNT)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count must be from 1 to " + MAX_COUNT);
				}
				int inputs = item == null ? 0 : count == null ? 1 : count;
				return ActionCall.run("using a furnace", cancelled, stop -> smelting.start(pos, item, inputs, fuel, stop));
			});
	}
}
