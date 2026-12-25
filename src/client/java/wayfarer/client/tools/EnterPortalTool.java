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
		registry.register("enter_portal",
			"Go through an open portal to the other dimension: walks into the nether_portal or end_portal at x, y, z, as get_surroundings lists "
				+ "it, and waits there until it takes you away. A nether portal does so after 4 seconds, an end portal at once. Any block of the "
				+ "portal will do. Walks like goto, but opens no doors, and at most " + PathFinder.MAX_DISTANCE + " blocks, so come near with "
				+ "goto or make_path first. Does not open a portal; use does. The end portal in the end, open once the dragon is dead, takes you "
				+ "back to your spawn. Before you go to the end, be ready: only that portal or death leads out. After coming through a nether portal you stand "
				+ "in the one on the other side: goto out of it, and remember where it is for the way back. Answers on the other side, with dim= "
				+ "and pos= where you are, or why you did not get there, or when the player pauses you.",
			ToolRegistry.Hints.MOVE, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.runOnceDown("going into a portal", cancelled, stop -> entering.start(pos, stop));
			});
	}
}
