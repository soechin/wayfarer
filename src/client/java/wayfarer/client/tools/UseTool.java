package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.world.entity.player.Player;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.using.Using;
import wayfarer.core.using.EyeFlight;
import wayfarer.core.using.UseRules;
import wayfarer.core.using.UseTarget;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code use}: use an item on the world and answer when the server has confirmed what it did. */
public final class UseTool {
	private static final int TO_BLOCKS = (int) Player.DEFAULT_BLOCK_INTERACTION_RANGE;
	private static final int TO_ANIMALS = (int) Player.DEFAULT_ENTITY_INTERACTION_RANGE;

	private UseTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Using using = new Using(control);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("id of an item that you carry: bucket, water_bucket, lava_bucket, glass_bottle, flint_and_steel, bone_meal, "
			+ "ender_eye, honeycomb, shears, a hoe, axe or shovel such as stone_hoe, what an animal eats, such as wheat, or a plant for a composter"));
		props.add("x", Args.integerSchema("block x of the position; east is +x. Leave out x, y and z for an animal and to throw an ender_eye"));
		props.add("y", Args.integerSchema("block y; your feet are at the y of pos in get_status, and the block you stand on is one below, "
			+ "or at that y if it is a partial one such as a slab or farmland"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		props.add("count", Args.integerSchema("how often to use it on the position, 1 to " + UseRules.MAX_COUNT + "; once when left out. It ends earlier when "
			+ "it does nothing more there: when a crop is ripe, a tree has grown, a composter is full or you have none left"));
		props.add("entity", Args.textSchema("kind of animal to use it on, such as sheep, in place of x, y and z"));
		// Derived: a sapling grows into a tree with the second use that works, each by a chance of 0.45 (vanilla SaplingBlock.isBonemealSuccess and
		// advanceTree), so of 1000 with room for the tree one is still a sapling after 16.
		registry.register("use",
			"Uses an item that you carry on a block position (x, y, z) or on an animal (entity), or throws an ender_eye (item alone). Stand within "
				+ "reach: at most " + TO_BLOCKS + " blocks away from the position and in sight of it, or at most " + TO_ANIMALS + " blocks away from the "
				+ "animal. Call goto first when you are farther away. To place a block, seeds or a sapling, call place_block; to open a door or switch a "
				+ "lever or button, switch_block; to wear armor, equip; to eat or drink, eat.\n"
				+ "On a position:\n"
				+ "- bucket: takes the water or lava there, which must be a source.\n"
				+ "- water_bucket: pours water there; you must see the side of a block next to the position, as for place_block. It spreads, so take it back "
				+ "with the bucket afterwards. Beside or above a lava source, it turns the lava into obsidian.\n"
				+ "- lava_bucket: pours lava only where water is right above the position or on one of its four sides, which turns it into obsidian.\n"
				+ "- glass_bottle: fills it at the water source there, which stays. carry=potion is a bottle of water.\n"
				+ "- flint_and_steel: lights a fire (no campfire, candle or tnt) in the empty place there, only where it cannot spread. "
				+ "In a complete and empty obsidian frame it opens the nether portal: name an empty place right on top of its bottom row. now=nether_portal: "
				+ "call enter_portal. now=fire: the frame has a gap or something in it, so look at it with inspect_area.\n"
				+ "- ender_eye: goes into the end_portal_frame there. The twelfth opens the portal (opened=end_portal): stand outside of the ring for it, "
				+ "because inside you fall into the end at once. The portal stays open: first prepare as the text of enter_portal says, then call it.\n"
				+ "- bone_meal: makes the crop or sapling there grow, or grass and flowers around a grass_block. A sapling grows only by chance: give "
				+ "count=16, which is nearly always enough. When it is still a sapling after 16 uses, it has no room: break what is above and beside it "
				+ "first, or use it on another sapling.\n"
				+ "- hoe, such as stone_hoe: makes farmland of dirt, grass_block or dirt_path with only air above it, and dirt of coarse_dirt. Then plant on "
				+ "top of the farmland with place_block: it lasts only with a plant on it or water at most 4 blocks beside it.\n"
				+ "- axe: strips a log, or takes wax or one step of rust off copper. shovel: makes a dirt_path, or puts out a campfire. honeycomb: waxes "
				+ "copper. shears: carve a pumpkin, which gives 4 pumpkin_seeds.\n"
				+ "- a plant, such as wheat_seeds or a sapling, on a composter: fills it by chance, so give count. At level=7 or 8 it is full: use any item "
				+ "on it once more, and it drops bone_meal.\n"
				+ "On an animal, the nearest one within reach that the item does something to:\n"
				+ "- shears on a sheep: its wool falls to the ground.\n"
				+ "- bucket on a cow, mooshroom or goat: milks it.\n"
				+ "- what it eats, such as wheat for cow and sheep, carrot for pig and wheat_seeds for chicken: feeds one. Call it twice near two grown ones, "
				+ "and they have a young one. baby=true: a young one ate, and only grows faster.\n"
				+ "ender_eye alone, only in the overworld: throws it to find the nearest stronghold. dir= is the way there, and toward= a point "
				+ EyeFlight.AHEAD + " blocks that way. After the first throw, go 200 blocks to the side of that way with make_path and throw a second one: "
				+ "the reply has stronghold=x,z, where the two ways cross. When it has toward= instead, go 300 blocks toward that point and throw the next "
				+ "one, until a reply has stronghold=. near=true: it begins at most " + (int) EyeFlight.FAR_OUT + " blocks from you. eye= is where the eye "
				+ "lies: go and pick it up first. eye=broken: one in five breaks.\n"
				+ "Then go to x,z of the stronghold with make_path, at the y where you are now. The text of enter_portal says how to get to the portal "
				+ "from there.\n"
				+ "The reply: now= what is at the position, carry= what the bucket or bottle has become, left= how many of the item you still have, drops= "
				+ "what fell to the ground near pos=: get_surroundings lists where, so go there with goto to pick it up. changed=false: the item is used up, "
				+ "but the block is as it was. On a composter, use it again. On a grass_block it is always so: look for what has grown around it.",
			ToolRegistry.Hints.USE, Args.schema(props, "x", "y", "z", "count", "entity"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				UseTarget target = new UseTarget(Args.optionalInteger(args, "x"), Args.optionalInteger(args, "y"), Args.optionalInteger(args, "z"),
					Args.optionalText(args, "entity"));
				Integer count = Args.optionalInteger(args, "count");
				return ActionCall.run("using an item", cancelled, stop -> using.start(item, target, count, stop));
			});
	}
}
