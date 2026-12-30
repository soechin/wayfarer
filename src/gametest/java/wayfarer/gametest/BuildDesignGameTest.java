package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkFinished;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.BuildScene.digAsUsual;
import static wayfarer.gametest.BuildScene.digAtOnce;
import static wayfarer.gametest.BuildScene.flag;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;

/**
 * {@code read_design} and {@code build_design}: a design comes out of a file, to another place than that of its own positions. {@code write_design} makes such a
 * file.
 */
public class BuildDesignGameTest implements FabricClientGameTest {
	private static final String HUT = """
		# A hut. Its door is in the north.
		# build 1: the walls and the roof
		cobblestone at=100..104,0..3,50..54
		open at=101..103,0..2,51..53;102,0..1,50
		# build 2: the door
		oak_door[facing=south] at=102,0,50
		""";
	private static final String NAME = "village/hut.txt";
	/** The same where the scenes build it. */
	private static final int X = -102;
	private static final int Z = -48;
	private static final String WALLS = "cobblestone at=-2..2,251..254,2..6 open at=-1..1,251..253,3..5;0,251..252,2";
	private static final String DOOR = "oak_door[facing=south] at=0,251,2";
	private static final int WALL_BLOCKS = 71;
	private static final String NEXT = "\ndesign file=\"village/hut.txt\" part=1 parts=2 hint=\"this part is finished; for the next one, call build_design with part=2 and the same"
		+ " design, x, y and z\"";

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		Path folder = ctx.computeOnClient(mc -> mc.gameDirectory.toPath().resolve("wayfarer").resolve("designs"));
		if (!Files.isDirectory(folder)) throw new AssertionError("the mod should have made " + folder);
		check("OK designs=0 hint=\"ask the user to put files with designs into wayfarer/designs in the folder of the game; the name of each must end in .txt."
			+ " write_design saves one of your own\"",
			mcp.call(ctx, "read_design"), "without a design");
		write(folder, NAME, HUT);
		write(folder, "wrong.txt", "# build 1\nfoo at=0,0,0\n# build 2\nstone at=0;0;0");
		reads(ctx, mcp);
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", mcp.call(ctx, "build_design", design(NAME, 1)), "without a world");
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty peaceful");
			refuses(ctx, server, mcp);
			buildsPartAfterPart(ctx, server, mcp);
			goesOnWithAPart(ctx, server, mcp);
			buildsRedstoneMechanisms(ctx, server, mcp, folder);
			buildsWhatTheAiHasSaved(ctx, server, mcp, folder);
		}
	}

	/** A wall that is saved is built twice, although the user has a design with the same name. */
	private static void buildsWhatTheAiHasSaved(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Path folder) {
		String name = "wall.txt";
		write(folder, name, "glass at=100,0,50");
		build(ctx, server, 0, 6);
		String hint = " hint=\"to build it, call build_design with this design; its x, y and z are added to each position\"";
		check("OK design=\"wall.txt\" parts=1 blocks=3 at=100..102,0,50" + hint, save(ctx, mcp, name, "# A low wall\nfoo at=100..102,0,50", false), "saving a design");
		check("ERR INVALID_ARGUMENT | part 1 in lines 1 to 2 of \"wall.txt\": there is no block foo | hint=call write_design with the corrected design and replace=true:"
			+ " write the id of the block, as inspect_area and get_status tell it", mcp.call(ctx, "build_design", design(name, null)), "an unknown block in a saved design");
		String wall = "# A low wall\ncobblestone at=100..102,0,50";
		check("ERR INVALID_ARGUMENT | there is a saved design \"wall.txt\" already | hint=give another name; or, when that one is not needed any more, give"
			+ " replace=true to write this one in its place",
			save(ctx, mcp, name, wall, false), "the same name again");
		check("OK design=\"wall.txt\" parts=1 blocks=3 at=100..102,0,50 replaced=true" + hint, save(ctx, mcp, name, wall, true), "saving it again");
		if (!Files.isRegularFile(folder.resolveSibling("saved_designs").resolve(name))) throw new AssertionError("the design should be in wayfarer/saved_designs");
		String all = mcp.call(ctx, "read_design");
		String line = "\n- file design=\"wall.txt\" saved=true parts=1 blocks=3 at=100..102,0,50 about=\"A low wall\"";
		if (!all.contains(line)) throw new AssertionError("expected <..." + line + "...> but was <" + all + ">");
		carry(ctx, server, 0, List.of("cobblestone 6"));
		String end = "\ndesign file=\"wall.txt\" part=1 parts=1";
		checkPart(3, end, mcp.call(ctx, "build_design", design(name, null)), "a saved wall");
		JsonObject beside = design(name, null);
		beside.addProperty("z", Z + 1);
		checkPart(3, end, mcp.call(ctx, "build_design", beside), "the same wall in another place");
		checkThere(server, "two walls out of a saved design", "cobblestone at=-2..0,251,2..3");
		JsonObject removing = new JsonObject();
		removing.addProperty("design", name);
		check("ERR INVALID_ARGUMENT | missing blocks | hint=give the whole design as blocks, or remove=true to delete the saved design", mcp.call(ctx, "write_design", removing),
			"without blocks");
		removing.addProperty("remove", true);
		check("OK design=\"wall.txt\" removed=true", mcp.call(ctx, "write_design", removing), "deleting the saved design");
		all = mcp.call(ctx, "read_design");
		if (!all.contains("\n- file design=\"wall.txt\" parts=1 blocks=1 at=100,0,50")) throw new AssertionError("the design of the user should count again: <" + all + ">");
	}

	private static String save(ClientGameTestContext ctx, McpTestClient mcp, String name, String blocks, boolean replace) {
		JsonObject args = new JsonObject();
		args.addProperty("design", name);
		args.addProperty("blocks", blocks);
		args.addProperty("replace", replace);
		return mcp.call(ctx, "write_design", args);
	}

	/** A lever controls a redstone lamp and a stone pressure plate on each side opens an iron door. */
	private static void buildsRedstoneMechanisms(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Path folder) {
		String name = "redstone.txt";
		write(folder, name, """
			# build 1
			dark_prismarine at=98..106,0..3,50
			open at=102,0..1,50
			waxed_cut_copper at=101,0..2,50;103,0..2,50
			sea_lantern at=99,1,50
			redstone_lamp at=105,1,50
			gold_block at=102,2,50
			# build 2
			open at=102,0..1,50
			stone_pressure_plate at=102,0,49;102,0,51
			lever[facing=south] at=105,1,51
			# build 3
			iron_door[facing=north] at=102,0,50
			""");
		build(ctx, server, 0, 6);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("dark_prismarine 25", "waxed_cut_copper 6", "sea_lantern", "redstone_lamp", "gold_block", "dirt 16",
			"stone_pressure_plate 2", "lever", "iron_door"));
		int part = 0;
		for (int count : List.of(34, 3, 1)) {
			String reply = mcp.call(ctx, "build_design", design(name, ++part));
			checkFinished(count, reply.split("\\n")[0], "redstone design part " + part);
		}
		BlockPos lamp = new BlockPos(3, FEET + 1, 2);
		GotoDriver.teleport(ctx, server, 3, FEET, 5);
		for (boolean lit : List.of(true, false)) {
			JsonObject args = BlockScene.target(lamp.south());
			args.addProperty("state", lit ? "on" : "off");
			checkStart("OK block=lever ", mcp.call(ctx, "switch_block", args), "switching the lever on the redstone lamp");
			ctx.waitFor(mc -> mc.level.getBlockState(lamp).getValue(BlockStateProperties.LIT) == lit);
			if (server.computeOnServer(s -> s.overworld().getBlockState(lamp).getValue(BlockStateProperties.LIT)) != lit) {
				throw new AssertionError("redstone lamp should be lit=" + lit);
			}
		}
		BlockPos door = new BlockPos(0, FEET, 2);
		for (int side : List.of(1, -1)) {
			GotoDriver.teleport(ctx, server, 0, FEET, door.getZ() + side);
			ctx.waitFor(mc -> mc.level.getBlockState(door).getValue(BlockStateProperties.OPEN));
			GotoDriver.teleport(ctx, server, 0, FEET, door.getZ() + 3 * side);
			ctx.waitFor(mc -> !mc.level.getBlockState(door).getValue(BlockStateProperties.OPEN));
		}
		digAsUsual(ctx, server);
	}

	/** Also without a world. */
	private static void reads(ClientGameTestContext ctx, McpTestClient mcp) {
		check("OK designs=2\n- folder design=\"village\" files=1\n- file design=\"wrong.txt\" unreadable=\"line 4: 0 is no position\"", mcp.call(ctx, "read_design"), "all designs");
		JsonObject args = new JsonObject();
		args.addProperty("design", "village");
		check("OK design=\"village\" files=1 blocks=72 at=100..104,0..3,50..54 hint=\"give build_design the same x, y and z for all of these files, so that they fit together\""
			+ "\n- file design=\"village/hut.txt\" parts=2 blocks=72 at=100..104,0..3,50..54 about=\"A hut. Its door is in the north.\"", mcp.call(ctx, "read_design", args), "a folder");
		args.addProperty("design", NAME);
		args.addProperty("part", 2);
		check("OK design=\"village/hut.txt\" part=2 parts=2 blocks=1 at=102,0..1,50 about=\"the door\"\nblocks"
			+ "\n- oak_door[facing=south] at=102,0,50", mcp.call(ctx, "read_design", args), "a part");
	}

	private static void refuses(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -6);
		checkStart("ERR INVALID_ARGUMENT | there is no design \"hut.txt\" | hint=give one of these names: \"village/hut.txt\", \"wrong.txt\"",
			mcp.call(ctx, "build_design", design("hut.txt", 1)), "an unknown name");
		checkStart("ERR INVALID_ARGUMENT | \"village/hut.txt\" has 2 parts, and part is missing | hint=begin with part=1", mcp.call(ctx, "build_design", design(NAME, null)), "without a part");
		JsonObject nowhere = design(NAME, 1);
		nowhere.remove("y");
		check("ERR INVALID_ARGUMENT | missing y", mcp.call(ctx, "build_design", nowhere), "without a place");
		String outside = "ERR INVALID_ARGUMENT | the design reaches outside the world | hint=give other x, y and z: they are where the point 0,0,0 of the file comes";
		for (int y : new int[] {318, Integer.MAX_VALUE}) {
			JsonObject high = design(NAME, 1);
			high.addProperty("y", y);
			check(outside, mcp.call(ctx, "build_design", high), "above the world");
		}
		JsonObject far = design(NAME, 1);
		far.addProperty("x", X + 80);
		check("ERR INVALID_ARGUMENT | 78,251,2 is 79 blocks away; goto goes at most 64 | hint=call goto to a place on the way there first, then call it again",
			mcp.call(ctx, "build_design", far), "too far away");
		check("ERR INVALID_ARGUMENT | part 1 in lines 1 to 2 of \"wrong.txt\": there is no block foo"
			+ " | hint=tell the user, who can change the file: write the id of the block, as inspect_area and get_status tell it", mcp.call(ctx, "build_design", design("wrong.txt", 1)),
			"an unknown block");
		check("ERR NOT_READ | the design \"wrong.txt\" cannot be read: line 4: 0 is no position | hint=tell the user, who can change the file: write x,y,z without spaces, each a whole"
			+ " number or a range from..to, and ; between positions, such as at=10..18,64,-5;12,70,0", mcp.call(ctx, "build_design", design("wrong.txt", 2)), "a mistake in the file");
		checkThere(server, "after the refusals", "open at=0,0,0 stone at=0,250,0");
	}

	private static void buildsPartAfterPart(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -6);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("cobblestone 64", "cobblestone 30", "dirt 16", "oak_door"));
		JsonObject counting = design(NAME, 1);
		counting.addProperty("only_count", true);
		check("OK blocks=71 left=71\nneeded\n- cobblestone n=71 left=71 carried=94\ndesign file=\"village/hut.txt\" part=1 parts=2", mcp.call(ctx, "build_design", counting), "counting the walls");
		checkPart(WALL_BLOCKS, NEXT, mcp.call(ctx, "build_design", design(NAME, 1)), "the walls");
		checkThere(server, "the walls", WALLS);
		checkPart(1, "\ndesign file=\"village/hut.txt\" part=2 parts=2", mcp.call(ctx, "build_design", design(NAME, 2)), "the door");
		checkThere(server, "the hut", WALLS, DOOR);
		check("OK blocks=71\nneeded\n- cobblestone n=71 left=0 carried=23" + NEXT, mcp.call(ctx, "build_design", counting), "counting the walls that are there");
		checkKeyboard(ctx, "after a hut from a file");
		digAsUsual(ctx, server);
	}

	private static void goesOnWithAPart(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -6);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("cobblestone 20"));
		String reply = mcp.call(ctx, "build_design", design(NAME, 1));
		checkStart("OK built=20 left=51 stopped=no_blocks pos=", reply, "too few blocks");
		if (!reply.contains(" hint=\"get what is missing, then call build_design again with the same arguments\"\n") || !reply.endsWith("\ndesign file=\"village/hut.txt\" part=1 parts=2")) {
			throw new AssertionError("too few blocks: the reply should lead back to build_design, but was <" + reply + ">");
		}
		String status = mcp.call(ctx, "get_status");
		if (!status.contains("unfinished_build at=-2..2,251..254,2..6 dim=minecraft:overworld missing=cobblestone:51")) throw new AssertionError("not remembered: <" + status + ">");
		carry(ctx, server, 0, List.of("cobblestone 31", "dirt 16"));
		checkStart("OK built=31 left=20 stopped=no_blocks pos=", mcp.call(ctx, "build_design", design(NAME, 1)), "some more blocks");
		carry(ctx, server, 0, List.of("cobblestone 20", "dirt 16"));
		checkFinished(20, mcp.call(ctx, "build"), "build without arguments");
		checkThere(server, "the walls in three calls", WALLS);
		check("ERR INVALID_ARGUMENT | no unfinished building is remembered in this world | hint=to begin one, call build with blocks", mcp.call(ctx, "build", flag("only_count")), "nothing is left");
		digAsUsual(ctx, server);
	}

	/** @param part null to leave it out */
	private static JsonObject design(String name, Integer part) {
		JsonObject o = new JsonObject();
		o.addProperty("design", name);
		if (part != null) o.addProperty("part", part);
		o.addProperty("x", X);
		o.addProperty("y", FEET);
		o.addProperty("z", Z);
		return o;
	}

	private static void checkPart(int built, String line, String reply, String when) {
		if (!reply.endsWith(line)) throw new AssertionError(when + ": expected <..." + line + "> but was <" + reply + ">");
		checkFinished(built, reply.substring(0, reply.length() - line.length()), when);
	}

	private static void write(Path folder, String name, String text) {
		try {
			Files.createDirectories(folder.resolve(name).getParent());
			Files.writeString(folder.resolve(name), text);
		} catch (IOException e) {
			throw new AssertionError("cannot write " + name, e);
		}
	}
}
