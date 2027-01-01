package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import wayfarer.client.ClientThread;
import wayfarer.client.building.LeftHelpers;
import wayfarer.client.building.Tearing;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.world.WorldNotes;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.TearList;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.AreaReader;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;
import wayfarer.notes.BuildingMemory;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicReference;

/** {@code tear_down}: take away many blocks that somebody has placed, and answer when all of them are gone or a part of them. */
public final class TearDownTool {
	/**
	 * The world that the player is in when the call comes.
	 *
	 * @param refusal why there is none, or null
	 */
	private record Here(ToolResult refusal, String dimension, BuildingMemory memory) {
	}

	private TearDownTool() {
	}

	/** @param left the helper blocks that this tool and the others that dig have left */
	public static void register(ToolRegistry registry, PlayerControl control, LeftHelpers left) {
		Tearing tearing = new Tearing(control, left);
		JsonObject props = new JsonObject();
		props.add("blocks", Args.textSchema("the blocks to take down, one line for each kind, such as cobblestone at=10..12,64..66,-5 and in the next line "
			+ "oak_planks at=10..18,68,-5..3. All boxes together have at most " + AreaReader.MAX_PLACES + " places, and one that several lines name counts once. A position is x,y,z, each a number or a range from..to, and ; stands between positions. An n= as in the reply "
			+ "of inspect_area does no harm. A line that begins with open at= takes its places out of the lines before it, so that everything there stays"));
		props.add("natural", Args.flagSchema("true to take down also blocks in the list that the world itself makes, such as pillars of oak_log or walls of sandstone"));
		registry.register("tear_down",
			"Takes down blocks that somebody has placed: a house or a part of it, a wall in the wrong place, a bridge, or helper blocks. You say which kind "
				+ "of block is where, in the form in which inspect_area answers, so you can copy the lines of its reply that you want gone. A block goes only "
				+ "where that kind really stands, whichever way it is turned, so one box around a whole house for each of its kinds is enough. One call takes a list "
				+ "of which at most " + BuildRules.MAX_LEFT + " blocks still stand: for more, name a part with each call, such as one storey. It works from "
				+ "the top down, walks around by itself and picks up what drops. It opens no doors: those in the list go before the rest of their house, so that it gets inside. It "
				+ "leaves natural blocks, such as stone, dirt, sand and logs, unless you say natural=true, so the ground below a house stays. Cobblestone and "
				+ "planks count as placed by somebody and go without it, and so do the helper_blocks of build, over which it brings you down. It "
				+ "leaves chests, furnaces and everything else that can have something in it, and "
				+ "names them: before the call or after it, take out what is in them and break them with break_block. Glass drops nothing. Item "
				+ "frames and paintings that hang on a block come off with it, and what they drop is picked up, too. For a single block, call break_block. "
				+ "The reply comes when it is done, or after about " + WorkProgress.MAX_TICKS / WaitLimits.SECOND / 60 + " minutes, in which it takes down about 120 blocks with "
				+ "iron tools: broke= is how many blocks it has taken down, left= how many still stand, with a line under left for each kind that says where and why=. "
				+ "none_there=true means that none of them stands there any more. "
				+ "To reach what is high up, it stands on a pillar of blocks that you carry, such as "
				+ "dirt, as high as it has to be, and takes it away again; when you carry too few, why= says how many it takes. helper_blocks are those that it "
				+ "could not take away any more: remove them with break_block. When an error names them, the next call there takes them away and brings "
				+ "you down from them.",
			ToolRegistry.Hints.BREAK, Args.schema(props, "natural"), (args, cancelled) -> {
				TearList.Reading written = TearList.read(Args.text(args, "blocks"));
				if (written.refusal() != null) return written.refusal();
				boolean natural = Args.flag(args, "natural");
				return BuildingSite.alone("taking blocks down", () -> call(tearing, written.list(), natural, cancelled));
			});
	}

	private static ToolResult call(Tearing tearing, TearList list, boolean natural, CompletionStage<Void> cancelled) throws Exception {
		Here here = ClientThread.call(TearDownTool::here);
		if (here.refusal() != null) return here.refusal();
		AtomicReference<Set<Pos>> gone = new AtomicReference<>(Set.of());
		// The disk is read on the thread of the call.
		Map<Pos, String> helpers = here.memory().recall().helpers(here.dimension());
		ToolResult reply = ActionCall.runOnceDown("taking blocks down", cancelled, stop -> tearing.start(list, natural, helpers, gone::set, stop));
		return gone.get().isEmpty() ? reply : here.memory().recall().addTo(reply, here.dimension(), gone.get());
	}

	private static Here here() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return new Here(ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world"), null, null);
		return new Here(null, mc.level.dimension().identifier().toString(), new BuildingMemory(WorldNotes.folder(mc)));
	}
}
