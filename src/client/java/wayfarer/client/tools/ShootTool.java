package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.attacking.Shooting;
import wayfarer.client.control.PlayerControl;
import wayfarer.core.shooting.Aim;
import wayfarer.core.shooting.Misses;
import wayfarer.core.shooting.ShotRules;
import wayfarer.core.shooting.ShotTarget;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code shoot}: shoot with the bow at an end crystal or a block and answer when an arrow has hit it. */
public final class ShootTool {
	private ShootTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Shooting shooting = new Shooting(control);
		JsonObject props = new JsonObject();
		props.add("entity", Args.textSchema("end_crystal, in place of x, y and z: the nearest one that an arrow gets to from where you stand"));
		props.add("x", Args.integerSchema("block x of the block to hit; east is +x. Leave out x, y and z for an end_crystal"));
		props.add("y", Args.integerSchema("block y"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		registry.register("shoot",
			"Shoots with your bow at an end_crystal (entity) or at a block (x, y, z), up to " + (int) Aim.FARTHEST + " blocks away, until an arrow hits it, with at "
				+ "most " + Misses.MOST + " arrows. For a mob, call attack: it goes to the mob, and shoots with your bow when there is no way to it. You need a "
				+ "bow and an arrow in your inventory. You stand still, so go first to where nothing is between you and the target: the arrow flies in "
				+ "a low curve, and an error says what is in its way.\n"
				+ "- end_crystal: it explodes. That hurts you up to " + ShotRules.BLAST + " blocks away, so it shoots only from farther away. It leaves out those that a "
				+ "player has put somewhere. left= how many others you still know of on their pillars.\n"
				+ "- a block, such as a target, a wooden button or a chorus_flower: now= what it is after the hit. A wooden button stays pressed "
				+ "(powered=true) as long as the arrow sticks in it. For a button or lever that you can walk to, call switch_block.\n"
				+ "The reply: hit= what was hit, pos= where, shots= how many arrows it took, arrows= how many you still have. The arrows stay where they are.",
			ToolRegistry.Hints.USE, Args.schema(props, "entity", "x", "y", "z"), (args, cancelled) -> {
				ShotTarget target = new ShotTarget(Args.optionalText(args, "entity"), Args.optionalInteger(args, "x"), Args.optionalInteger(args, "y"),
					Args.optionalInteger(args, "z"));
				return ActionCall.run("shooting", cancelled, stop -> shooting.start(target, stop));
			});
	}
}
