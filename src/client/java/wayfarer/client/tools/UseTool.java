package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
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
		Using using = new Using(control);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("id of an item that you carry: bucket, water_bucket, lava_bucket, glass_bottle, flint_and_steel, bone_meal, "
			+ "ender_eye, honeycomb, shears, a hoe, axe or shovel such as stone_hoe, what animals eat, such as wheat, or a plant for a composter"));
		props.add("x", Args.integerSchema("block x of the position; east is +x"));
		props.add("y", Args.integerSchema("block y; your feet are at the y of pos in get_status, and the block you stand on is one below, "
			+ "or at that y if it is a partial one such as a slab or farmland"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		props.add("count", Args.integerSchema("how often to use it on the position, at most " + UseRules.MAX_COUNT + "; once if left out. Ends earlier when it "
			+ "does nothing more there: when a crop is ripe, a composter is full or you have none left"));
		props.add("entity", Args.textSchema("kind of animal to use it on, such as sheep, instead of x, y and z"));
		registry.register("use",
			"Use an item that you carry on a position (x, y and z) or an animal (entity) within reach, or throw an ender_eye. Does not walk there. "
				+ "On a position: "
				+ "bucket: takes the water or lava there, which must be a source. "
				+ "water_bucket: pours water there; you must see the side of a block next to it, as for place_block. It spreads, so take it "
				+ "back afterwards. Beside or above a lava source it turns that into obsidian at once. "
				+ "lava_bucket: pours lava there, only where water above it or on one of its four sides turns it into obsidian at once. "
				+ "glass_bottle: fills it at the water there, which must be a source and stays (carry=potion, a bottle of water). "
				+ "flint_and_steel: lights a fire there, against such a side, too, but not where it would spread; no campfire, candle or tnt. "
				+ "In a complete and empty obsidian frame it opens the nether portal (now=nether_portal; now=fire: the frame is wrong). Then "
				+ "call enter_portal. "
				+ "bone_meal: makes the crop or sapling there grow, or grass and flowers around a grass_block. changed=false means that the "
				+ "block is as it was: a sapling grows only by chance, so use it again (count), but never without room for the tree. "
				+ "ender_eye: goes into the end_portal_frame there. The twelfth opens the portal (opened=end_portal) and takes you to the end "
				+ "at once if you stand inside the ring; otherwise call enter_portal when you are ready. "
				+ "A hoe: makes farmland of the dirt, grass_block or dirt_path there, with only air above it, or dirt of coarse_dirt. "
				+ "Then plant seeds on top of it with place_block. It stays only with a plant on it or water at most 4 blocks beside it. "
				+ "An axe: strips the log there, or takes wax or one step of rust off copper. A shovel: makes a dirt_path, or puts out a campfire. honeycomb: waxes copper. "
				+ "shears: carve a pumpkin, which gives 4 pumpkin_seeds. "
				+ "A plant such as wheat_seeds or a sapling, on a composter: fills it, by chance (changed=false: not this time), so give a count. At level=7 it is full: "
				+ "use any item once more and it drops bone_meal. "
				+ "Without a position and an animal: "
				+ "ender_eye: throws one to find the nearest stronghold, only in the overworld. dir= is the way there, and toward= a point " + EyeFlight.AHEAD
				+ " blocks that way, for make_path. Then throw a second one some 200 blocks to the side of that way: where the two ways cross is the "
				+ "stronghold, which the reply has as stronghold=x,z. Or go a part of the way, some hundred blocks, and throw again there. "
				+ "near=true: it begins at most 12 blocks away, somewhere below stronghold=x,z, so dig down there and look for end_portal_frame with "
				+ "find_blocks. eye= is where the eye lies, so go and pick it up, or broken when it is gone: one in five breaks, and one that falls "
				+ "into lava burns. "
				+ "On an animal, the nearest within 3 blocks that the item does something to: "
				+ "shears: on a sheep; drops= is the wool, on the ground at pos, so go there for it. "
				+ "bucket: milks a cow, mooshroom or goat. "
				+ "What it eats, such as wheat for cow and sheep, carrot for pig and wheat_seeds for chicken: feeds one that eats now. Call it "
				+ "twice, and the two have a young one if they are near each other. baby=true: a young one ate, and only grows faster. "
				+ "Answers when done, with now= what is there, carry= what the bucket or bottle is now and left= how many you still have, or "
				+ "why it cannot be used, or when the player pauses you. For blocks call place_block, "
				+ "for doors, levers and buttons switch_block, for armor equip, for food and drink eat.",
			ToolRegistry.Hints.USE, Args.schema(props, "x", "y", "z", "count", "entity"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				UseTarget target = new UseTarget(Args.optionalInteger(args, "x"), Args.optionalInteger(args, "y"), Args.optionalInteger(args, "z"),
					Args.optionalText(args, "entity"));
				Integer count = Args.optionalInteger(args, "count");
				return ActionCall.run("using an item", cancelled, stop -> using.start(item, target, count, stop));
			});
	}
}
