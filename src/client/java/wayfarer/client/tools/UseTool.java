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
		props.add("y", Args.integerSchema("block y; your feet are at the y of pos in get_status, and the block you stand on is one below"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		props.add("entity", Args.textSchema("kind of animal to use it on, such as sheep, instead of x, y and z"));
		registry.register("use",
			"Use an item that you carry on a position or on an animal within reach of where you stand. Does not walk there. Give either x, y and "
				+ "z, or entity. On a position: "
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
				+ "bone_meal: the position is what is to grow, such as a crop or a sapling, or a grass_block to get grass and flowers on and "
				+ "around it. One is used up each time. changed=false means that the block is as it was: a sapling grows only by chance, so use "
				+ "it again; on a grass_block things grow around it instead. "
				+ "ender_eye: the position is the end_portal_frame. The twelfth eye opens the portal, with opened=end_portal; whoever steps into "
				+ "it is taken to the end at once. "
				+ "On an animal, of which it picks the nearest one within 3 blocks that the item does something to: "
				+ "shears: on a sheep; drops= is the wool, which lies on the ground at pos, so go there to pick it up. "
				+ "bucket: milk of a cow, mooshroom or goat. "
				+ "What the animal eats, such as wheat for cow and sheep, carrot for pig and wheat_seeds for chicken: feeds one. It goes on to "
				+ "the next one when the first does not eat now, so call it twice, and the two have a young one if they are near each other. "
				+ "baby=true means that it fed a young one, which only grows faster. "
				+ "Answers when it is done, with now= what is at the position, carry= what a bucket has become and left= how many you still "
				+ "have, or why it cannot be used, or when the player pauses you. To place blocks call place_block, to wear armor call "
				+ "equip, and to eat or drink call eat.",
			ToolRegistry.Hints.USE, Args.schema(props, "x", "y", "z", "entity"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				UseTarget target = new UseTarget(Args.optionalInteger(args, "x"), Args.optionalInteger(args, "y"), Args.optionalInteger(args, "z"),
					Args.optionalText(args, "entity"));
				return ActionCall.run("using an item", cancelled, stop -> using.start(item, target, stop));
			});
	}
}
