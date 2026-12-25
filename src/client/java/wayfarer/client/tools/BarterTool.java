package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.using.Bartering;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.using.BarterProgress;
import wayfarer.core.using.BarterRules;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code barter}: give gold ingots to a piglin and answer what it threw for them. */
public final class BarterTool {
	private BarterTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Bartering bartering = new Bartering(control);
		JsonObject props = new JsonObject();
		props.add("count", Args.integerSchema("how many gold_ingot to give, 1 to " + BarterRules.MAX_COUNT + "; 1 when left out"));
		registry.register("barter",
			"Barters with a piglin, a mob of the nether: gives it a gold_ingot from your inventory, waits 6 seconds until it throws something for "
				+ "it, and goes on until it has got count of them. What it throws is chance, for example ender_pearl, obsidian, string, a potion of "
				+ "fire resistance, iron_nugget or gravel. Wear a piece of gold armor first, such as golden_boots: put it on with equip. Piglins "
				+ "attack a player who wears none. Stand within reach of a grown piglin: at most 3 blocks away and in sight of it. get_surroundings "
				+ "lists the piglins near you; call goto first when you are farther away. One call takes at most "
				+ BarterProgress.MAX_TICKS / WaitLimits.SECOND + " seconds. When the reply says stopped=time_up, call it again to go on. "
				+ "stopped=no_gold: you have no gold_ingot left. When you still need something from piglins, smelt raw_gold or craft gold_ingot out "
				+ "of 9 gold_nugget, then call barter again. The reply has given= how many ingots piglins took, left= how many you still carry, "
				+ "for_nothing= how many of the given ones brought nothing, and a line for each thing that you got. A line with pos= is something "
				+ "that lies there: go there with goto to pick it up. One with lost=true is gone. One with coming=true, in an error, was still on "
				+ "its way to you: call get_status to see whether you have it.",
			ToolRegistry.Hints.USE, Args.schema(props, "count"), (args, cancelled) -> {
				Integer count = Args.optionalInteger(args, "count");
				return ActionCall.run("bartering", cancelled, stop -> bartering.start(count, stop));
			});
	}
}
