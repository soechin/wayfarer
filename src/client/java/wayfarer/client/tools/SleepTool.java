package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.sleeping.Sleeping;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.sleeping.SleepProgress;
import wayfarer.core.sleeping.SleepRules;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code sleep}: sleep in a bed until the morning, or make it the spawn by day. */
public final class SleepTool {
	/** In minutes, rounded down. */
	private static final int WAITS_FOR_OTHERS = SleepProgress.OTHERS / (60 * WaitLimits.SECOND);

	private SleepTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Sleeping sleeping = new Sleeping(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x of either half of the bed; east is +x"));
		props.add("y", Args.integerSchema("block y of the bed"));
		props.add("z", Args.integerSchema("block z of either half of the bed; south is +z, north is -z"));
		registry.register("sleep",
			"Sleeps in a bed until the morning and makes the bed your spawn, where you come back to life after you died. When time in "
				+ "get_surroundings is dusk, night or dawn, this skips the night. With other players in the world, the night passes only when "
				+ "enough of them sleep: you wait in bed for them for up to " + WAITS_FOR_OTHERS + " minutes, and when it has not passed by then, the error "
				+ "NOT_SLEPT says how many slept and how many it takes. In a thunderstorm it works by day too, and ends the storm. When "
				+ "time is day, it sets only the spawn (slept=false). " + ReachText.of("bed", SleepRules.LIES_DOWN_ASIDE) + "It works only in "
				+ "the overworld, because a bed explodes in the nether and the end. When monsters are too near, within " + SleepRules.MONSTERS_ASIDE
				+ " blocks to a side and " + SleepRules.MONSTERS_ABOVE + " up or down, the error names them. A straw_bed is only for one night: your "
				+ "spawn stays where it was (spawn=unchanged), and the bed is gone afterwards (bed=gone).",
			ToolRegistry.Hints.USE, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.runInReach(control, "sleeping", cancelled, stop -> sleeping.start(pos, stop));
			});
	}
}
