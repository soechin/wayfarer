package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.fishing.Fishing;
import wayfarer.core.fishing.Bobber;
import wayfarer.core.fishing.FishRules;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code fish}: catch fish with a rod and answer what the server has confirmed as caught. */
public final class FishTool {
	private FishTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Fishing fishing = new Fishing(control);
		JsonObject props = new JsonObject();
		props.add("count", Args.integerSchema("how many catches you want, at most " + FishRules.MAX_COUNT + "; one if left out"));
		registry.register("fish",
			"Fish with a fishing_rod that you carry: casts into water, waits for a bite, reels in, and goes on until there are count catches. Does not "
				+ "walk there: stand on the shore, with still water at most " + Bobber.REACH + " blocks away, no higher than your eyes, and nothing in "
				+ "between. A bite takes 6 to 35 seconds, so a call can take long. It ends after about 2 minutes (stopped=time_up); call it again for "
				+ "more. It also ends when no inventory slot is empty (stopped=inventory_full) or no rod is left to use (stopped=no_rod): none is "
				+ "used until it breaks, and one with enchantments keeps its last 10 uses for a repair. A catch is a fish such as cod, which you can eat or "
				+ "cook, or now and then something else such as leather or string. "
				+ "Treasure, such as enchanted_book or name_tag, is only in water at least 5 blocks wide and long and 3 deep; treasure=false: there is none here. "
				+ "Answers with caught= how many, a line for each kind, and uses= how often the rod can still be used. With pos= a catch did not get to "
				+ "you and is there, so go and pick it up; lost=true: it is gone. Otherwise says why you cannot fish, such as without water in reach, or "
				+ "what stopped it and what was caught so far, also when the player pauses you. There coming=true means that a catch was still on its "
				+ "way to you: get_status tells whether you have it.",
			ToolRegistry.Hints.USE, Args.schema(props, "count"), (args, cancelled) -> {
				Integer count = Args.optionalInteger(args, "count");
				return ActionCall.run("fishing", cancelled, stop -> fishing.start(count, stop));
			});
	}
}
