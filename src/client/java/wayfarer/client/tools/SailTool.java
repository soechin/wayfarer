package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.sailing.Sailing;
import wayfarer.core.nav.Goal;
import wayfarer.core.sailing.Voyage;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

import java.util.function.Predicate;

/** {@code sail}: go over water in a boat, and answer on the shore or after a part of a long way. */
public final class SailTool {
	private SailTool() {
	}

	/** @param underFire whether something hurts the player where they are that they do not get to */
	public static void register(ToolRegistry registry, PlayerControl control, Predicate<LocalPlayer> underFire) {
		Sailing sailing = new Sailing(control, underFire);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x of where you want to get to, on land or on the water; east is +x"));
		props.add("z", Args.integerSchema("block z of where you want to get to; south is +z, north is -z"));
		registry.register("sail",
			"Takes you over water, such as a river, a lake or a sea, in a boat that you carry: any boat, chest boat or raft. In one call it walks to the water when an open "
				+ "way leads there, puts the boat onto it, gets in, rows around islands to the shore from which x, z is the nearest, gets out there, breaks the boat and picks it "
				+ "up again. When you sit in a boat already, it goes on from there. "
				+ "A far target takes several calls, each of about " + Voyage.FARTHEST + " blocks, or more while mobs shoot at you that you cannot hit. Between two calls you sit in the boat on the water: a reply with riding= says so. "
				+ "It takes only a boat that you carry, that you sit in, that it has put onto the water for you before, or of which a reply says that it stays on the water until "
				+ "you call sail again. "
				+ "It rows on still water that is at least 2 blocks wide and has 2 blocks of room above it, and it gets out where the ground is at most 1 block higher "
				+ "than the water. From ground that is 1 block higher than the water no boat can be picked up, so it stays on the water there. "
				+ "It keeps away from currents, falls, bubble columns and geysers. "
				+ "In the reply, pos= is where you are and left= about how many blocks it still is to the target; hint= says which tool goes on from there. "
				+ "got: lists the boat when you have it again. left_boat= is a boat that you have left behind, and why= the reason. "
				+ "When x, z is on the water, you stay in the boat there. To get out of a boat, call sail with x and z of a place on land.",
			ToolRegistry.Hints.MOVE, Args.schema(props), (args, cancelled) -> {
				Goal goal = new Goal(Args.integer(args, "x"), null, Args.integer(args, "z"));
				return ActionCall.runOnceDown("sailing", cancelled, stop -> sailing.start(goal, stop));
			});
	}
}
