package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.road.PickingUp;
import wayfarer.client.using.Using;
import wayfarer.core.using.EyeFlight;
import wayfarer.core.using.UseRules;
import wayfarer.core.using.UseTarget;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code use}: use an item on the world and answer when the server has confirmed what it did. */
public final class UseTool {

	private UseTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Using using = new Using(control, PickingUp::andBack);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("id of an item that you carry: bucket, water_bucket, lava_bucket, glass_bottle, flint_and_steel, bone_meal, "
			+ "ender_eye, honeycomb, shears, a hoe, axe or shovel such as stone_hoe, what an animal eats, such as wheat, what tames one, such as bone, "
			+ "raw food for a campfire, or a plant for a composter"));
		props.add("x", Args.integerSchema("block x of the position; east is +x. Leave out x, y and z for an animal and to throw an ender_eye"));
		props.add("y", Args.integerSchema("block y; your feet are at the y of pos in get_status, and the block you stand on is one below, "
			+ "or at that y if it is a partial one such as a slab or farmland"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		props.add("count", Args.integerSchema("how often to use it on the position, 1 to " + UseRules.MAX_COUNT + "; once when left out. It ends earlier when "
			+ "it does nothing more there: when a crop is ripe, a tree has grown, a composter or a campfire is full or you have none left"));
		props.add("entity", Args.textSchema("kind of animal to use it on, such as sheep, in place of x, y and z. With cod or salmon for "
			+ "cat, one of yours that is hurt is healed before a wild one is tamed"));
		// Derived: a sapling grows into a tree with the second use that works, each by a chance of 0.45 (vanilla SaplingBlock.isBonemealSuccess and
		// advanceTree), so of 1000 with room for the tree one is still a sapling after 16.
		registry.register("use",
			"Uses an item that you carry on a block position (x, y, z) or on an animal (entity), or throws an ender_eye (item alone). "
				+ ReachText.when("the position is more than " + ReachText.TO_BLOCKS + " blocks away, or the animal more than " + ReachText.TO_MOBS) + "To place "
				+ "a block, seeds or a sapling, call place_block; to open a door or switch a lever or button, switch_block; to wear armor, equip; to "
				+ "eat or drink, eat.\n"
				+ "On a position:\n"
				+ "- bucket: takes the water or lava there, which must be a source.\n"
				+ "- water_bucket: pours water there; you must see the side of a block next to the position, as for place_block.\n"
				+ "- lava_bucket: pours lava only where water is right above the position or on one of its four sides, which turns it into obsidian.\n"
				+ "- glass_bottle: fills it at the water source there, which stays. carry=potion is a bottle of water.\n"
				+ "- glass_bottle or shears on a beehive or bee_nest at honey_level=5: takes a honey_bottle or 3 honeycomb, only with a campfire burning at "
				+ "most 5 blocks below it.\n"
				+ "- flint_and_steel: lights the campfire or candle there, also one on a cake, but no tnt. In an empty place it lights a fire, only "
				+ "where that cannot spread. In a complete and empty obsidian frame it opens the nether portal: name an empty place right on top of its "
				+ "bottom row. now=nether_portal: it is open. now=fire: the frame has a gap or something in it.\n"
				+ "- ender_eye: goes into the end_portal_frame there. The twelfth opens the portal (opened=end_portal). Stand outside of the ring: "
				+ "inside you fall into the end at once.\n"
				+ "- bone_meal: makes the crop or sapling there grow, or grass and flowers around a grass_block. A sapling grows only by chance: "
				+ "count=16 is nearly always enough for one with room above and beside it.\n"
				+ "- hoe: makes farmland of dirt, grass_block or dirt_path with only air above it, and dirt of coarse_dirt. For a whole field, call farm.\n"
				+ "- axe: strips a log, or takes wax or one step of rust off copper. shovel: makes a dirt_path, or puts out a campfire. honeycomb: "
				+ "waxes copper. shears: carve a pumpkin.\n"
				+ "- a plant, such as wheat_seeds or a sapling, on a composter: fills it by chance, so give count. At level=7 or 8 it is full: use "
				+ "any item on it once more, and you get bone_meal.\n"
				+ "- raw food, such as beef, on a campfire that burns: puts one piece on it, with count up to 4 in all. cooking= is how many lie on it. After "
				+ "done_in= all lie done in or beside it: go beside it with goto to pick them up.\n"
				+ "On an animal, the nearest one that the item does something to:\n"
				+ "- shears on a sheep: takes its wool.\n"
				+ "- bucket on a cow, mooshroom or goat: milks it.\n"
				+ "- what it eats, such as wheat for cow and sheep, carrot for pig and wheat_seeds for chicken: feeds one. Two grown ones fed "
				+ "near each other have a young one. baby=true: a young one ate, and only grows faster.\n"
				+ "- bone on a wolf, cod or salmon on a cat, seeds on a parrot: tames it by chance, so it goes on until it is tame "
				+ "(tamed=true) or none is left. For a wild cat you stand still 8 blocks away until it comes.\n"
				+ "- meat or fish on your hurt wolf, cod or salmon on your hurt cat: heals it until it is whole (health=40/40) or none is left.\n"
				+ "ender_eye alone, only in the overworld: throws it to find the nearest stronghold. dir= is the way there, and "
				+ "toward= a point " + EyeFlight.AHEAD + " blocks that way; the stronghold can be nearer or farther. When the ways of eyes that "
				+ "you threw at two places cross, stronghold=x,z in place of toward= is where it is. near=true: the stronghold begins at most "
				+ (int) EyeFlight.FAR_OUT + " blocks from you. eye= is where the eye lies: go there to pick it up. eye=broken: one in five breaks.\n"
				+ "The reply: now= what is at the position, carry= what the bucket or bottle has become, left= how many you still have, "
				+ "n= how many were used. When something dropped, such as wool, you pick it up and go back: got lists that, and drops what is left, with "
				+ "pos= where it lies and why=. changed=false: the item is used up, but the block is as it was. On a composter, use it again. On a "
				+ "grass_block it is always so: look for what has grown around it.",
			ToolRegistry.Hints.USE, Args.schema(props, "x", "y", "z", "count", "entity"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				UseTarget target = new UseTarget(Args.optionalInteger(args, "x"), Args.optionalInteger(args, "y"), Args.optionalInteger(args, "z"),
					Args.optionalText(args, "entity"));
				Integer count = Args.optionalInteger(args, "count");
				return ActionCall.runInReach(control, "using an item", cancelled, using.call(item, target, count));
			});
	}
}
