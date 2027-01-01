package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.world.food.FoodConstants;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.going.Going;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.going.Lift;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code goto}: walk to a block position, through doors on the way, and answer there or after a part of a long way. */
public final class GotoTool {
	private GotoTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Going going = new Going(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x where your feet are to be, such as 12; east is +x"));
		props.add("y", Args.integerSchema("block y where your feet are to be, such as 64. Give it when the height matters; leave it out to go to the place at x,z "
			+ "that is reached soonest, whatever its height, which can also be a cave below"));
		props.add("z", Args.integerSchema("block z where your feet are to be, such as -5; south is +z, north is -z"));
		props.add("anyway", Args.flagSchema("true to stop also right beside something that hurts, such as lava, or a drop that kills. Leave it out at first: "
			+ "the walk then ends at the last safer place on the way there, and the reply says why"));
		registry.register("goto",
			"Walks to a block position at any distance and any height, on ways that are open: around obstacles, "
				+ "up steps of " + Body.CLIMB + " block, down drops of up to " + Body.MAX_DROP + " blocks or, in creative mode, of any height, up and down ladders, vines "
				+ "and scaffolding, through doors of wood or copper, which it opens and "
				+ "closes again by itself, and through fire, which it puts out first. "
				+ "A far target takes several calls, each of about " + PathFinder.MAX_DISTANCE + " blocks: a reply with left= comes from on the way there, and left= is about how many "
				+ "steps are still to go. Do what its hint says until a reply comes without left=. "
				+ "It climbs walls of up to " + (Lift.MOST + Body.CLIMB) + " blocks when you carry blocks such as dirt or cobblestone: it places up to " + Lift.MOST
				+ " of them under your feet and digs them away again from the top. The wall and the ground stay as they are, and the blocks are used up. "
				+ "On open, level ground it sprints while food in get_status is above " + FoodConstants.HEAL_LEVEL + ", which uses up food; otherwise it walks. "
				+ "To get somewhere, call goto first. When the way leads through rock or earth, up a cliff of " + (Lift.MOST + Body.CLIMB + 1) + " blocks "
				+ "or more, or over lava or a gap, call make_path with the same target: it digs and places blocks. "
				+ "When a wall that somebody has built is in the way, such as one of planks or cobblestone, goto finds the door in it by itself; "
				+ "when there is none, make an opening 2 blocks high with break_block. To go into a portal, call enter_portal. "
				+ "Choose a place where you can stand: on stairs or on a block with a flat top, with 2 blocks of room for your body. For something such as a chest, "
				+ "a bed or an animal, choose the place beside it. "
				+ "When you are in water, it swims to the shore first and walks on from there. "
				+ "It opens and closes a trapdoor right above a ladder by itself as well. A closed fence gate, or a closed trapdoor anywhere else on the way: open it "
				+ "with switch_block first. An iron door opens by itself when a pressure plate of wood or stone is "
				+ "right in front of it. For any other iron door, switch the lever beside it with switch_block first; when there is none, place one right beside it "
				+ "with place_block. A button lets the door close again before your next call, so place a lever there, too. "
				+ "The reply comes when you are there or have gone a part of a long way, after " + WaitLimits.LONGEST_CALL / WaitLimits.SECOND + " seconds at the latest: pos= is where you are. left_open= is a "
				+ "door or trapdoor that is still open behind you: close it with switch_block. left_blocks= are blocks from a climb that are still there. "
				+ "one_way= is an iron door behind you that does not open from your side: take another way back.",
			ToolRegistry.Hints.MOVE, Args.schema(props, "y", "anyway"), (args, cancelled) -> {
				Goal goal = new Goal(Args.integer(args, "x"), Args.optionalInteger(args, "y"), Args.integer(args, "z"));
				boolean anyway = Args.flag(args, "anyway");
				return ActionCall.runOnceDown("walking", cancelled, stop -> going.start(goal, anyway, stop));
			});
	}
}
