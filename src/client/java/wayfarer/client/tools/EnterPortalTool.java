package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.portal.Entering;
import wayfarer.core.nav.PathFinder;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code enter_portal}: walk into an open portal and answer on the other side. */
public final class EnterPortalTool {
	private EnterPortalTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Entering entering = new Entering(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x of the portal, not of its frame; east is +x"));
		props.add("y", Args.integerSchema("block y of the portal"));
		props.add("z", Args.integerSchema("block z of the portal; south is +z, north is -z"));
		// Design choice: 50 blocks are less than find_blocks looks far, so nothing in between is left out. Cost: a stronghold deep down can take
		// three searches.
		registry.register("enter_portal",
			"Takes you through an open portal to the other dimension: walks into the nether_portal or end_portal at x, y, z and waits until you are on "
				+ "the other side. get_surroundings lists the portals near you, and any block of the portal will do. To open one first, call use: with "
				+ "flint_and_steel in an obsidian frame, or with an ender_eye on each end_portal_frame. Stand at most " + PathFinder.MAX_DISTANCE + " blocks "
				+ "away, with an open way to walk. When you are farther away, or a door or a gap is in between, come near with goto or make_path first. After "
				+ "a nether_portal you stand in the portal of the other side: leave it with goto, and save its position with write_note for the way back. "
				+ "The way to the end is an end_portal in a stronghold. Call use with ender_eye alone to find the stronghold, and go to its stronghold=x,z. "
				+ "There call find_blocks for end_portal_frame,stone_bricks. When it finds neither, go 50 blocks down with make_path and call it again. When "
				+ "it finds only stone_bricks, go there, break a way in with break_block, walk on through the rooms with goto, and call it again every 50 "
				+ "blocks. When it finds end_portal_frame, go there with make_path. It stops at stone_bricks: break a way through them with break_block. "
				+ "The end_portal in the end, which takes you back to your spawn, opens only when the ender_dragon is dead, and none of your tools can hit "
				+ "the ender_dragon. Until somebody else has killed it, you get out only by dying, and what you carry then stays there. So before you go "
				+ "in, make a bed your spawn with sleep, and put what you want to keep into a chest beside it. Take food, blocks and a weapon that "
				+ "you can do without. The reply says where you are now: dim= and pos=.",
			ToolRegistry.Hints.MOVE, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.runOnceDown("going into a portal", cancelled, stop -> entering.start(pos, stop));
			});
	}
}
