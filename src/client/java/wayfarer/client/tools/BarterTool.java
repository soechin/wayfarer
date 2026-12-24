package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.using.Bartering;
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
		props.add("count", Args.integerSchema("how many gold_ingot to give, at most " + BarterRules.MAX_COUNT + "; one if left out"));
		registry.register("barter",
			"Barter with a piglin, which live in the nether: gives it a gold_ingot that you carry, waits 6 seconds until it throws something for it, and goes on "
				+ "until it has got count of them. What it throws is chance: ender_pearl, obsidian, string, fire resistance potions, iron_nugget, gravel and more. "
				+ "Does not walk there: a grown piglin must be within 3 blocks. "
				+ "Wear a piece of gold armor first, such as golden_boots (equip), or piglins attack you. "
				+ "A call ends after about 2 minutes, some 19 ingots (stopped=time_up); call it again for more. stopped=no_gold: you have no ingot left. "
				+ "Answers with given= how many ingots it took, left= how many you still have, and a line for each thing that you got. With pos= it lies there, so go and "
				+ "pick it up; lost=true: it is gone. for_nothing= how many ingots brought nothing. Otherwise says why there is no bartering, or what "
				+ "stopped it, with what was given and thrown so far, also when the player pauses you. There coming=true means that a thing was still on its way "
				+ "to you: get_status tells whether you have it.",
			ToolRegistry.Hints.USE, Args.schema(props, "count"), (args, cancelled) -> {
				Integer count = Args.optionalInteger(args, "count");
				return ActionCall.run("bartering", cancelled, stop -> bartering.start(count, stop));
			});
	}
}
