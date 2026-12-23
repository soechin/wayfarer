package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.using.Using;
import wayfarer.core.using.UseTarget;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code use}: use an item on the world and answer when the server has confirmed what it did. */
public final class UseTool {
	private UseTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Using using = new Using(control);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("id of an item that you carry: bucket, water_bucket, lava_bucket, flint_and_steel, bone_meal, ender_eye, "
			+ "shears, or what animals eat, such as wheat"));
		props.add("x", Args.integerSchema("block x of the position; east is +x"));
		props.add("y", Args.integerSchema("block y; your feet are at the y of pos in get_status, and the block you stand on is one below, "
			+ "or at that y if it is a partial one such as a slab or farmland"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		props.add("entity", Args.textSchema("kind of animal to use it on, such as sheep, instead of x, y and z"));
		registry.register("use",
			"Use an item that you carry on a position (x, y and z) or an animal (entity) within reach. Does not walk there. "
				+ "On a position: "
				+ "bucket: takes the water or lava there, which must be a source. "
				+ "water_bucket: pours water there; you must see the side of a block next to it, as for place_block. It spreads, so take it "
				+ "back afterwards. Beside or above a lava source it turns that into obsidian at once. "
				+ "lava_bucket: pours lava there, only where water above it or on one of its four sides turns it into obsidian at once. "
				+ "flint_and_steel: lights a fire there, against such a side, too, but not where it would spread; no campfire, candle or tnt. "
				+ "In a complete and empty obsidian frame it opens the nether portal (now=nether_portal; now=fire: the frame is wrong). goto "
				+ "walks into no lit portal, so goto the empty frame, light it from inside, and after 4 seconds you are in the nether. To use "
				+ "one that is lit, break a frame block beside the portal, put it back, and do the same. "
				+ "bone_meal: makes the crop or sapling there grow, or grass and flowers around a grass_block. changed=false means that the "
				+ "block is as it was: a sapling grows only by chance, so use it again, but never without room for the tree. "
				+ "ender_eye: goes into the end_portal_frame there. The twelfth opens the portal (opened=end_portal) and takes you to the end "
				+ "if you stand inside the ring; goto does not walk in later. "
				+ "On an animal, the nearest within 3 blocks that the item does something to: "
				+ "shears: on a sheep; drops= is the wool, on the ground at pos, so go there for it. "
				+ "bucket: milks a cow, mooshroom or goat. "
				+ "What it eats, such as wheat for cow and sheep, carrot for pig and wheat_seeds for chicken: feeds one that eats now. Call it "
				+ "twice, and the two have a young one if they are near each other. baby=true: a young one ate, and only grows faster. "
				+ "Answers when done, with now= what is there, carry= what the bucket is now and left= how many you still have, or "
				+ "why it cannot be used, or when the player pauses you. For blocks call place_block, for armor equip, for food and drink eat.",
			ToolRegistry.Hints.USE, Args.schema(props, "x", "y", "z", "entity"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				UseTarget target = new UseTarget(Args.optionalInteger(args, "x"), Args.optionalInteger(args, "y"), Args.optionalInteger(args, "z"),
					Args.optionalText(args, "entity"));
				return ActionCall.run("using an item", cancelled, stop -> using.start(item, target, stop));
			});
	}
}
