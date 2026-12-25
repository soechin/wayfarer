package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.fishing.Fishing;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.fishing.Bobber;
import wayfarer.core.fishing.FishProgress;
import wayfarer.core.fishing.FishRules;
import wayfarer.core.observe.Durability;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code fish}: catch fish with a rod and answer what the server has confirmed as caught. */
public final class FishTool {
	private FishTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Fishing fishing = new Fishing(control);
		JsonObject props = new JsonObject();
		props.add("count", Args.integerSchema("how many catches you want, 1 to " + FishRules.MAX_COUNT + "; 1 when left out"));
		registry.register("fish",
			"Fishes with a fishing_rod from your inventory: casts into the water, waits for a bite, reels in, and goes on until there are count "
				+ "catches. A catch is a fish such as cod, to eat or to cook with smelt, or something else such as leather or string. Stand on the "
				+ "shore, best right at the edge of still water. The tool casts only into water that is at most " + Bobber.REACH + " blocks away and "
				+ "at most as high as your eyes, with nothing in between. To find water, call find_blocks with water, then go to its shore with "
				+ "goto. A bite takes 6 to 34 seconds, and one call at most " + FishProgress.MAX_TICKS / WaitLimits.SECOND + " seconds. When the "
				+ "reply says stopped=time_up, call it again to go on. stopped=inventory_full: no slot is empty; put something into a chest with "
				+ "chest, or call drop when none is near, then call fish again. stopped=no_rod: the rods that you still carry are worn out, and one "
				+ "with enchantments keeps its last " + Durability.LAST_USES + " uses for a repair; craft a new one from 3 stick and 2 string, or "
				+ "repair one with anvil. Treasure, such as enchanted_book, bow or name_tag, comes only from water at least 5 blocks wide and long "
				+ "and 3 deep, with open air above it. treasure=false says that this water has none: for treasure go to a lake, a wide river or the "
				+ "sea. The reply has caught= how many catches, uses= how often the rod can still be used, and a line for each kind that you got. A "
				+ "line with pos= is a catch that lies there: go there with goto to pick it up. One with lost=true is gone. One with coming=true, in "
				+ "an error, was still on its way to you: call get_status to see whether you have it.",
			ToolRegistry.Hints.USE, Args.schema(props, "count"), (args, cancelled) -> {
				Integer count = Args.optionalInteger(args, "count");
				return ActionCall.run("fishing", cancelled, stop -> fishing.start(count, stop));
			});
	}
}
