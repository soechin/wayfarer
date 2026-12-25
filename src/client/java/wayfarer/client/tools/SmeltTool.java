package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.smelting.Smelting;
import wayfarer.client.world.BlockPlaces;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.Count;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.smelting.BurnTimes;
import wayfarer.core.smelting.FurnaceKind;
import wayfarer.core.smelting.FurnaceNews;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code smelt}: take out of a furnace what is done, put in what is to be smelted, and answer while it burns. */
public final class SmeltTool {
	/** Vanilla: a slot of a furnace holds one stack. */
	private static final int MAX_COUNT = Item.DEFAULT_MAX_STACK_SIZE;
	/**
	 * Up to how many items the AI is told to keep in one furnace. Derived: as many as one coal smelts, because in several furnaces they would take
	 * several. Cost: that many are done after 80 seconds, and not after 10.
	 */
	private static final int ONE_FURNACE = BurnTimes.ticks("minecraft:cooking/time_coal", FurnaceKind.FURNACE) / FurnaceKind.FURNACE.itemTicks();

	private SmeltTool() {
	}

	private static int seconds(FurnaceKind kind) {
		return kind.itemTicks() / WaitLimits.SECOND;
	}

	public static void register(ToolRegistry registry, PlayerControl control, FurnaceNews news) {
		Smelting smelting = new Smelting(control, news);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("furnace x"));
		props.add("y", Args.integerSchema("furnace y"));
		props.add("z", Args.integerSchema("furnace z"));
		props.add("item", Args.textSchema("id of the item to put in, such as raw_iron, beef or oak_log; leave it out to take out what is done, or to add fuel"));
		props.add("count", Args.integerSchema("how many of item to put in, 1 to " + MAX_COUNT + "; 1 when left out"));
		props.add("fuel", Args.textSchema("id of the item to burn, such as coal or oak_planks. The tool puts in as many as everything in the furnace "
			+ "needs. Leave it out when the furnace has enough fuel"));
		registry.register("smelt",
			"Smelts or cooks items in a furnace, blast_furnace or smoker. Each call takes out what is done, puts in item and fuel, and answers at "
				+ "once while it burns. Stand within reach of the furnace: at most 4 blocks away and in sight of it. Call goto first when you are "
				+ "farther away. When there is none, place one with place_block. A furnace takes everything that can be smelted and needs "
				+ seconds(FurnaceKind.FURNACE) + " seconds for each item. A blast_furnace takes only ores, raw metal, and tools and armor of metal, "
				+ "and a smoker only food; they need " + seconds(FurnaceKind.SMOKER) + " seconds for each item. Put everything else into a furnace. "
				+ "To get more than " + ONE_FURNACE + " items done sooner, split them over several furnaces, with one call for each; each furnace "
				+ "needs fuel of its own. Go on with something else until everything is done. The next successful reply of any tool then ends with "
				+ "the line smelt_done. Call smelt again then: with only the position it takes out what is done; with item it also starts the next "
				+ "ones. The line smelt_stopped says that the furnace went out too early (reason=went_out: call smelt with fuel), or that it is gone "
				+ "(reason=gone). A furnace goes on while you are at most " + BlockPlaces.WORKS_WITHIN + " blocks away. Farther away or in another "
				+ "dimension it can stand still; then smelt_done comes only after you are back. The tool puts in all of count and enough fuel, or "
				+ "nothing; the error then says what is missing, which fuels you carry, and for how many items each is enough. Damaged, enchanted "
				+ "and renamed items, and what get_status marks with offhand=true, do not count. The reply has took= what was done and is in your "
				+ "inventory now, with n= how many and carry= how many of it you carry; fuel_added= how many of fuel were put in; fuel_back= what "
				+ "came out of the place for the fuel, such as another fuel; smelting= what is being smelted, or none, with left= how many; "
				+ "fuel_for= for how many of them there is fuel, when it is too little for all: call smelt with fuel; and done= how many are done "
				+ "and still in the furnace: the next call takes them out.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "item", "count", "fuel"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String item = Args.optionalText(args, "item");
				Integer count = Args.optionalInteger(args, "count");
				String fuel = Args.optionalText(args, "fuel");
				if (count != null && item == null) return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count needs item, which says what to put in");
				ToolResult refused = Count.refusal("count", count, MAX_COUNT);
				if (refused != null) return refused;
				int inputs = item == null ? 0 : count == null ? 1 : count;
				return ActionCall.run("using a furnace", cancelled, stop -> smelting.start(pos, item, inputs, fuel, stop));
			});
	}
}
