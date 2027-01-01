package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import wayfarer.client.ClientThread;
import wayfarer.client.building.Building;
import wayfarer.client.world.WorldNotes;
import wayfarer.core.building.Blueprint;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.Remembered;
import wayfarer.core.building.Unfinished;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.AreaReader;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;
import wayfarer.notes.BuildingMemory;

import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

/** {@code build}: place all blocks of a design, and answer when it is finished or a part of it, which is remembered. */
public final class BuildTool {
	/**
	 * The buildings of the world that the player is in.
	 *
	 * @param refusal why there are none here, or null
	 */
	private record Here(ToolResult refusal, BuildingMemory memory, String dimension) {
	}

	/**
	 * How a call has ended.
	 *
	 * @param finished whether each block of the design is there now
	 */
	record Ended(ToolResult reply, boolean finished) {
	}

	private BuildTool() {
	}

	public static void register(ToolRegistry registry, Building building) {
		JsonObject props = new JsonObject();
		props.add("blocks", Args.textSchema("what goes where, one line for each kind of block, in the form in which inspect_area answers, such as "
			+ "cobblestone at=10..18,64..69,-5..3. A position is x,y,z, each a number or a range from..to, and ; stands between positions. Where two "
			+ "lines name the same place, the later one counts. So a house is one box and then what is different in it: "
			+ "open at=11..17,65..68,-4..2;14,65..66,3 leaves its inside and a doorway as they are, glass at=14,66,-5 puts a window into the wall, "
			+ "torch at=12,65,-3 a torch into the room. All boxes of all lines together have at most " + AreaReader.MAX_PLACES + " places, those of open "
			+ "included. To choose which way a block stands, add that as in commands, such as oak_stairs[facing=east] or "
			+ "oak_door[facing=north]. Blocks such as stairs, doors, beds, chests, furnaces, gates and trapdoors need facing=: for stairs it is the way up, "
			+ "for a door the way you look when you walk in from outside, for a bed the way from its foot to its head, for a chest or a furnace the side on "
			+ "which its front is. Two chests of the same kind side by side that face the same way become one large chest, also with one that is there already; "
			+ "type=single keeps a chest apart. Without brackets a torch, a ladder and the like take the block that holds them there, a log stands upright, and a slab "
			+ "is the lower one. A door or a bed takes two places: name only its lower half or its foot. Leave blocks out to go on with the building that "
			+ "is remembered"));
		props.add("only_count", Args.flagSchema("true to place nothing and only be told how many blocks it takes"));
		props.add("forget", Args.flagSchema("true, without blocks, to no longer remember the unfinished building"));
		registry.register("build",
			"Builds what you have designed: you say which block goes where, and it places all of them, for example the floor, walls and roof of a "
				+ "house, a wall with a doorway, stairs, furniture or the frame of a nether portal. It walks there and around the place by itself, opens "
				+ "closed doors on its way as goto does and closes them again, finds the order, and stands on helper blocks where it has to, which it takes away again: for these, carry " + BuildRules.HELPERS + " "
				+ "besides what the design takes. In creative mode (mode=creative in get_status) you carry nothing for it: it takes "
				+ "every block that it needs by itself, also the helper blocks. When you may use commands as well, as an operator, it builds with commands instead of "
				+ "by hand: thousands of blocks in a few seconds, anywhere in this dimension, also in the air, and you end where you were. By hand, it takes a design of which at most "
				+ BuildRules.MAX_LEFT + " blocks are still to be placed: build more in parts, such as one storey after the other. It walks up stairs, but climbs no ladders: name what belongs into a room to "
				+ "which only a ladder leads in the same design as the room, so that it gets there before the room is closed, or call goto to climb up there and then build. It only places blocks, also into "
				+ "water, and digs nothing but wild plants and the leaves of trees, where a block goes: to make the ground flat, or a room inside a hill, "
				+ "call level_ground. To only get across a gap or up a cliff where goto finds no way, call make_path. For one or two blocks, call "
				+ "place_block. A block that is already there as you want it counts as done, so the same call again goes on where the last one has stopped. When you carry too few blocks, it places what you have, beginning at the bottom, and "
				+ "says what is missing. A building that is not finished is remembered, also after a restart, and get_status shows it as unfinished_build: "
				+ "call build without blocks to go on with it. One building is remembered at a time: when another one gives way to this design, the line "
				+ "forgotten_build says which. To know beforehand how many blocks a design takes, call it with only_count=true: it places nothing, says how "
				+ "many of each kind are needed and missing, and remembers the design. The reply comes "
				+ "when it is finished, or after about " + WorkProgress.MAX_TICKS / WaitLimits.SECOND / 60 + " minutes, in which it places 200 to 400 blocks: "
				+ "built= is how many blocks it has placed, left= how many are still to be placed, left out when none are. already_there= is how many "
				+ "there were when none was left to place. stopped= says why it ended before it had tried all of them, and hint= what to do about those "
				+ "that are left. The lines under left say where those are, and why= what keeps a block out. Those under missing say how many more of each "
				+ "kind you need. helper_blocks are blocks to stand on that are still there. When the time is up with more to place, "
				+ "you stay where you are, also high up, and the next call of build goes on from there; to come down instead, call tear_down with these "
				+ "lines as blocks. left_open= is where a door is that it could not close again. closed_in=true means that no way on foot leads away from "
				+ "the building.",
			ToolRegistry.Hints.PLACE, Args.schema(props, "blocks", "only_count", "forget"), (args, cancelled) -> call(building, args, cancelled));
	}

	/** At its end a call writes what is left of the building. What another one has forgotten or remembered meanwhile would be gone without a word. */
	private static ToolResult call(Building building, JsonObject args, CompletionStage<Void> cancelled) throws Exception {
		return BuildingSite.alone("building", () -> callAlone(building, args, cancelled));
	}

	private static ToolResult callAlone(Building building, JsonObject args, CompletionStage<Void> cancelled) throws Exception {
		String blocks = Args.optionalText(args, "blocks");
		boolean onlyCount = Args.flag(args, "only_count");
		boolean forget = Args.flag(args, "forget");
		ToolResult refused = BuildRules.arguments(blocks != null, onlyCount, forget);
		if (refused != null) return refused;
		Blueprint.Reading written = blocks == null ? null : Blueprint.read(blocks);
		if (written != null) return written.refusal() != null ? written.refusal() : begin(building, written.design(), onlyCount, cancelled).reply();
		Here here = ClientThread.call(BuildTool::here);
		if (here.refusal() != null) return here.refusal();
		if (forget) return here.memory().forget();
		Remembered remembered = here.memory().recall();
		if (remembered.refusal() != null) return remembered.refusal();
		return build(building, remembered.building().design(), remembered.building(), remembered.building().helpers(), onlyCount, here, cancelled).reply();
	}

	/** Builds a design that is not the one that is remembered, for a call that is {@link BuildingSite#alone}. */
	static Ended begin(Building building, Blueprint design, boolean onlyCount, CompletionStage<Void> cancelled) throws Exception {
		Here here = ClientThread.call(BuildTool::here);
		if (here.refusal() != null) return new Ended(here.refusal(), false);
		Unfinished other = here.memory().recall().building();
		if (other != null) here.memory().recounted(ClientThread.call(() -> building.recount(other)));
		Map<Pos, String> helpers = other == null ? Map.of() : other.helpersFor(here.dimension(), design);
		return build(building, design, null, helpers, onlyCount, here, cancelled);
	}

	/** The disk is read and written on the thread of the call, before and after what the client thread does. */
	private static Here here() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return new Here(ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world"), null, null);
		return new Here(null, new BuildingMemory(WorldNotes.folder(mc)), mc.level.dimension().identifier().toString());
	}

	/**
	 * @param before  the building to go on with, or null for a new one
	 * @param helpers the helper blocks that an earlier call has left there, each with its id
	 */
	private static Ended build(Building building, Blueprint design, Unfinished before, Map<Pos, String> helpers, boolean onlyCount, Here here,
			CompletionStage<Void> cancelled) throws Exception {
		boolean goesOn = here.memory().takes(here.dimension(), design);
		AtomicReference<Unfinished> now = new AtomicReference<>();
		ToolResult reply;
		try {
			reply = onlyCount ? ClientThread.call(() -> building.count(design, before, helpers, now::set))
				: ActionCall.runOnceDown("building", cancelled, stop -> building.start(design, before, helpers, goesOn, now::set, stop));
		} catch (TimeoutException e) {
			// The game stands still, but what it has said before that can be remembered.
			reply = ToolResult.error(ErrorCode.TIMEOUT, e.getMessage());
		}
		return now.get() == null ? new Ended(reply, false) : new Ended(here.memory().ended(now.get(), reply), now.get().isFinished());
	}
}
