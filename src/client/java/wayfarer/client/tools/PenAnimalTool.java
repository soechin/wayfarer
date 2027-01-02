package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.penning.Penning;
import wayfarer.client.road.PickingUp;
import wayfarer.core.penning.LeadRules;
import wayfarer.core.penning.PenRules;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code pen_animal}: lead an animal into a pen and answer when it is in there and the gate is closed. */
public final class PenAnimalTool {
	private PenAnimalTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Penning penning = new Penning(control, PickingUp::andStay);
		JsonObject props = new JsonObject();
		props.add("kind", Args.textSchema("kind of animal, such as cow, sheep, pig or chicken"));
		props.add("x", Args.integerSchema("block x of any place inside of the pen; east is +x"));
		props.add("y", Args.integerSchema("block y of that place, right above the ground"));
		props.add("z", Args.integerSchema("block z of that place; south is +z, north is -z"));
		registry.register("pen_animal",
			"Brings one animal into a pen on a lead: goes to the nearest grown one of the kind, puts it on the lead, leads it through a fence gate of the pen around "
				+ "x, y, z, closes the gate, takes the lead off and picks it up, goes out and closes the gate again. It takes one that is at most " + LeadRules.FARTHEST
				+ " blocks away from you, not tame, not on a lead and not in a pen. The pen can be farther away, as far as the world is loaded. For one more, call it again. You need one lead, which comes back to you. The pen is "
				+ "closed all around by something that is higher than a jump, such as a fence, goes " + PenRules.DEEP + " blocks or more straight in behind the gate, and has "
				+ "a place to stand on both sides of the gate at its height, a dirt path included. In front of the gate it takes " + PenRules.OPEN_GROUND + " blocks of open "
				+ "ground for the animal to come to it. What is wider than a gate, such as a horse, a donkey or a camel, does not fit through. "
				+ "A fence keeps in what walks; bees, parrots and goats get over it. "
				+ "The reply: penned= the kind; pos= where the animal is now; gate= the gate that you went through, which is closed; animals= how many are in the pen; "
				+ "you= where you are. lead_lies= where the lead lies when you have not got it back. escaped lists animals that were in the pen and got out "
				+ "meanwhile, with pos=: you do not go after them, and a call for their kind brings them back. An error says where the animal is, whether it is "
				+ "still on your lead, and whether the gate is open; the same call goes on from there. switch_block closes a gate that is still open. use feeds, shears "
				+ "and milks an animal in the first two blocks behind the fence from outside, over the fence; wool that comes off mostly falls into the pen.",
			ToolRegistry.Hints.LEAD, Args.schema(props), (args, cancelled) -> {
				String kind = Args.text(args, "kind");
				BlockPos inside = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.runOnceDown("bringing an animal into the pen", cancelled, stop -> penning.start(kind, inside, stop));
			});
	}
}
