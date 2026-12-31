package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.using.Ordering;
import wayfarer.client.world.Nearby;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code order_pet}: have a pet of the player sit down or get up, and answer when the server has shown it. */
public final class OrderPetTool {
	private OrderPetTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Ordering ordering = new Ordering(control);
		JsonObject props = new JsonObject();
		props.add("entity", Args.textSchema("kind of pet: wolf, cat or parrot"));
		props.add("state", Args.textSchema("what it is to do: sit or stand"));
		registry.register("order_pet",
			"Tells a pet of yours to sit down or to get up, and answers when it has done so. A pet that sits stays where it is; one that stands follows you. "
				+ "It takes the nearest wolf, cat or parrot of your own, up to " + Nearby.ANIMAL_RADIUS + " blocks away, that is not in that state yet: get_surroundings and find_mobs "
				+ "list yours as wolf[yours], and wolf[yours,sitting] when it sits. " + ReachText.of("pet", ReachText.TO_MOBS) + "The click takes an empty hand or a "
				+ "tool, such as a pickaxe. A pet does not sit down in water, in the air or in a boat. The reply: pos= where the pet is, state= what it does now, "
				+ "more= how many more of yours of that kind near you are not in that state: call it again for the next one. changed=false: all of yours near you were in that "
				+ "state already, so a call with the same arguments is safe to repeat. A cat also sits down by itself, on a chest for example, and gets up again when it likes.",
			ToolRegistry.Hints.MOVE, Args.schema(props), (args, cancelled) -> {
				String entity = Args.text(args, "entity");
				String state = Args.text(args, "state");
				return ActionCall.runInReach(control, "telling a pet what to do", cancelled, stop -> ordering.start(entity, state, stop));
			});
	}
}
