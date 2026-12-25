package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.sleeping.Sleeping;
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
		registry.register("sleep",
			"Sleep in a bed within reach of where you stand, until the morning. That takes about 5 seconds, skips the dangerous night and ends a "
				+ "thunderstorm. It also makes the bed your spawn, where you come back to life after you died. By day, when time in "
				+ "get_surroundings is day, you do not sleep, and only the spawn is set: worth it before you go somewhere dangerous, such as "
				+ "the nether. Not possible in the nether and the end, where a bed explodes and a straw_bed breaks, with a monster "
				+ "within 8 blocks of the bed, with a block above it, or while somebody sleeps in it. A straw_bed does not set your spawn, and is gone after you slept in it. Does "
				+ "not walk there. Answers when you are awake, with slept= whether you slept and spawn=set or unchanged; or why you cannot "
				+ "sleep, or when the night does not pass within 10 seconds because others are awake, or when the player pauses you. Then you "
				+ "are out of the bed.",
			ToolRegistry.Hints.USE, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.run("sleeping", cancelled, stop -> sleeping.start(pos, stop));
			});
	}
}
