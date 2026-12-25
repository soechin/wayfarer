package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.sleeping.Sleeping;
import wayfarer.core.sleeping.SleepRules;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code sleep}: sleep in a bed until the morning, or make it the spawn by day. */
public final class SleepTool {
	private SleepTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Sleeping sleeping = new Sleeping(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x of either half of the bed; east is +x"));
		props.add("y", Args.integerSchema("block y of the bed"));
		props.add("z", Args.integerSchema("block z of either half of the bed; south is +z, north is -z"));
		// Vanilla: 3 blocks to each side of either half, and 2 up or down (ServerPlayer.isReachableBedBlock).
		registry.register("sleep",
			"Sleeps in a bed until the morning and makes the bed your spawn, where you come back to life after you died. When time in get_surroundings "
				+ "is dusk, night or dawn, this skips the dangerous night. In a thunderstorm it works by day too, and ends the storm. When time is day, it "
				+ "sets only the spawn (slept=false): do that before you go somewhere dangerous, such as the nether. "
				+ "Stand at most 3 blocks away from the bed and in sight of it. Call goto first when you are farther away. When there is none, place one with "
				+ "place_block. It works only in the overworld, because a bed explodes in the nether and the end. When a solid block is "
				+ "right above the bed, break it first. Then call sleep, also when monsters are around: when some are too near, within "
				+ SleepRules.MONSTERS_ASIDE + " blocks to a side and " + SleepRules.MONSTERS_ABOVE + " up or down, the error names them. Attack those, then "
				+ "call sleep again. A straw_bed is only for one night: your spawn stays where it was (spawn=unchanged), and the bed is gone afterwards "
				+ "(bed=gone).",
			ToolRegistry.Hints.USE, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.run("sleeping", cancelled, stop -> sleeping.start(pos, stop));
			});
	}
}
