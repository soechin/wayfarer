package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.PauseControls;
import wayfarer.core.building.WorkProgress;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BuildScene.blocks;
import static wayfarer.gametest.BuildScene.digAsUsual;
import static wayfarer.gametest.BuildScene.digAtOnce;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkEnd;
import static wayfarer.gametest.BuildScene.checkFinished;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.BuildScene.flag;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.RockScene.fill;

/** {@code build} places what a click turns, what takes two places and what hangs on something, and furnishes a house with it. */
public class BuildFurnishedGameTest implements FabricClientGameTest {
	/** Two storeys with stairs between them. */
	private static final String HOUSE = """
		cobblestone at=-3..3,251,-3..2;-2..2,254,-2..1
		open at=-2..0,254,-2
		oak_planks at=-3..3,252..256,-3;-3..3,252..256,2;-3,252..256,-2..1;3,252..256,-2..1;-3..3,257,-3..2
		oak_door[facing=north] at=0,252,2
		glass at=-2,253,2;2,253,2;-1..1,256,2;3,256,-1
		oak_stairs[facing=east] at=-1,252,-2;0,253,-2;1,254,-2
		chest[facing=west] at=2,252,0
		furnace[facing=west] at=2,252,-1
		crafting_table at=2,252,1
		red_bed[facing=north] at=2,255,1
		wall_torch[facing=east] at=-2,253,0
		wall_torch[facing=south] at=2,256,-2
		torch at=-2,252,1;-2,255,1
		lantern[hanging=true] at=1,253,1;-2,256,-1""";
	private static final int HOUSE_BLOCKS = 222;
	/** A room of three by three, with its door in the south. */
	private static final String HUT = "oak_planks at=-2..2,251..254,-2..2\nopen at=-1..1,251..253,-1..1\noak_door[facing=north] at=0,251,2";
	private static final int HUT_BLOCKS = 72;
	private static final String FURNITURE = "chest[facing=south] at=-1,251,-1\ntorch at=1,251,-1\ncrafting_table at=1,251,1";
	private static final String FURNISHED = HUT + "\n" + FURNITURE;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty peaceful");
			turns(ctx, server, mcp);
			joinsChests(ctx, server, mcp);
			hangsOnWhatIsNew(ctx, server, mcp);
			saysWhatCannotStandThere(ctx, server, mcp);
			saysWhatNoClickMakesOfIt(ctx, server, mcp);
			growsVines(ctx, server, mcp);
			plantsBamboo(ctx, server, mcp);
			laysRails(ctx, server, mcp);
			furnishesBehindADoor(ctx, server, mcp);
			goesOnWithTheFurniture(ctx, server, mcp);
			bringsInLaterWhatWasMissing(ctx, server, mcp);
			house(ctx, server, mcp);
		}
	}

	/** Stairs, slabs and logs in every way in which they can stand, and a large chest. */
	private static void turns(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		digAtOnce(ctx, server);
		String wall = "stone at=-5..5,251..252,3";
		fill(server, new BlockPos(-5, FEET, 3), new BlockPos(5, FEET + 1, 3), "stone");
		carry(ctx, server, 0, List.of("oak_stairs 8", "oak_slab 4", "oak_log 6", "chest 2", "dirt 8"));
		String design = """
			oak_stairs[facing=north] at=-5,251,0
			oak_stairs[facing=east] at=-3,251,0
			oak_stairs[facing=south] at=-1,251,0
			oak_stairs[facing=west] at=1,251,0
			oak_stairs[facing=north,half=top] at=-5,252,2
			oak_stairs[facing=east,half=top] at=-3,252,2
			oak_stairs[facing=south,half=top] at=-1,252,2
			oak_stairs[facing=west,half=top] at=1,252,2
			oak_slab at=3,251,0
			oak_slab[type=top] at=3,252,2
			oak_slab[type=double] at=5,251,0
			oak_log at=5,251..252,-3
			oak_log[axis=x] at=2..3,251,-3
			oak_log[axis=z] at=-3,251,-5..-4""";
		// Whether they become one large chest is for the clicks to decide.
		String chests = "\nchest[facing=south,type=right] at=-1,251,-5\nchest[facing=south,type=left] at=0,251,-5";
		checkFinished(20, mcp.call(ctx, "build", blocks(design + chests)), "blocks that stand in different ways");
		checkThere(server, "blocks that stand in different ways", wall, design, chests);
		// The way up is where the high half is.
		checkHigh(server, new Vec3(-2.25, 251.75, 0.5), new Vec3(-2.75, 251.75, 0.5), "stairs to the east");
		digAsUsual(ctx, server);
	}

	/**
	 * Of what the design says nothing about: two side by side become one, of three the first two, one goes with a single one that is there already, and the one that is there
	 * beside them stays what it is, as do those that are to be single ones.
	 */
	private static void joinsChests(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("chest 9", "dirt 8"));
		place(ctx, server, new BlockPos(3, FEET, 3), "chest[facing=north]");
		place(ctx, server, new BlockPos(-5, FEET, 0), "chest[facing=north]");
		String design = "chest[facing=north] at=-4..-3,251,0;-1..1,251,0;4,251,3 chest[facing=north,type=single] at=3..4,251,0";
		checkFinished(8, mcp.call(ctx, "build", blocks(design)), "chests side by side");
		checkThere(server, "chests side by side", "chest[facing=north,type=right] at=-3,251,0;0,251,0;4,251,3", "chest[facing=north,type=left] at=-4,251,0;-1,251,0;3,251,3",
			"chest[facing=north,type=single] at=-5,251,0;1,251,0;3..4,251,0");
	}

	/** That there is something to bump into at one point, and not at the other. */
	private static void checkHigh(TestServerContext server, Vec3 full, Vec3 empty, String what) {
		for (Vec3 point : List.of(full, empty)) {
			boolean there = server.computeOnServer(s -> !s.overworld().noCollision(AABB.ofSize(point, 0.1, 0.1, 0.1)));
			if (there != point.equals(full)) throw new AssertionError(what + (there ? " fill " : " leave free ") + point);
		}
	}

	/** What is to hold something comes first, although it is named later. */
	private static void hangsOnWhatIsNew(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("torch 4", "ladder 3", "lantern 2", "white_carpet 2", "stone_button 1", "poppy 1", "dirt 9", "oak_planks 22"));
		String design = """
			wall_torch[facing=north] at=-2,252,1
			torch at=0,252,1
			ladder at=2,251..253,1
			lantern at=5,251,0
			white_carpet at=-4..-3,252,0
			poppy at=-6,252,0
			stone_button at=1,253,1
			dirt at=-6,251,0
			oak_planks at=-2..4,251..253,2;0,251,1;-4..-3,251,0
			open at=4,251..252,2
			lantern[hanging=true] at=4,252,2""";
		String reply = mcp.call(ctx, "build", blocks(design));
		checkFinished(34, reply, "what hangs on new blocks");
		checkThere(server, "what hangs on new blocks", design);
	}

	private static void saysWhatCannotStandThere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("torch 1", "ladder 1", "oak_door 1", "red_bed 1", "dirt 8", "oak_planks 1"));
		String there = "stone at=3,251,0;-3,252,0;-6,251,-1";
		for (BlockPos pos : List.of(new BlockPos(3, FEET, 0), new BlockPos(-3, FEET + 1, 0), new BlockPos(-6, FEET, -1))) place(ctx, server, pos, "stone");
		String reply = mcp.call(ctx, "build", blocks("ladder[facing=north] at=2,251,0\noak_door[facing=north] at=-3,251,0\nred_bed[facing=north] at=-6,251,0\ntorch at=0,253,0\n"
			+ "oak_planks at=0,251,3"));
		checkStart("OK built=1 left=4 pos=", reply, "what cannot stand there");
		checkEnd("\nleft\n- red_bed[facing=north] at=-6,251,0 why=\"stone at -6,251,-1 is there, and build does not dig that\""
			+ "\n- oak_door[facing=north] at=-3,251,0 why=\"stone at -3,252,0 is there, and build does not dig that\""
			+ "\n- ladder[facing=north] at=2,251,0 why=\"it can only become ladder[facing=west] and not ladder[facing=north] with the blocks that are there now\""
			+ "\n- torch at=0,253,0 why=\"nothing holds torch there: it needs a certain block below, above or beside it\"", reply, "what cannot stand there");
		checkThere(server, "what cannot stand there", there, "oak_planks at=0,251,3");
		mcp.call(ctx, "build", flag("forget"));
	}

	/** The front of a furnace faces to whoever places it, and nobody stands in a wall. Two more candles come only with two more clicks. */
	private static void saysWhatNoClickMakesOfIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		fill(server, new BlockPos(-3, FEET, 1), new BlockPos(3, FEET + 3, 1), "stone");
		carry(ctx, server, 0, List.of("furnace 1", "candle 3", "dirt 8"));
		String reply = mcp.call(ctx, "build", blocks("furnace[facing=south] at=0,251,0"));
		checkStart("ERR NOT_BUILT | no block was placed, and 1 is left: you reach it, but only from where it would get to stand in another way, also on a pillar of 3 blocks; ", reply,
			"a furnace with its front to a wall");
		checkEnd(" | hint=leave the side open from which it has to be placed, which is the front of a chest or a furnace and the low side of stairs,"
			+ " or write another facing= for it, or type=single for a chest that is beside another one; then call build again", reply, "a furnace with its front to a wall");
		mcp.call(ctx, "build", flag("forget"));
		reply = mcp.call(ctx, "build", blocks("candle[candles=3] at=0,251,0"));
		checkStart("ERR NOT_BUILT | no block was placed, and 1 is left: it can only become candle[candles=1] and not candle[candles=3] by being placed; ", reply, "three candles");
		checkEnd(" | hint=name it as it can stand, then call build again", reply, "three candles");
		mcp.call(ctx, "build", flag("forget"));
	}

	/** All but the last block of such a plant turn into another one as soon as the next is placed. */
	private static void growsVines(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("twisting_vines 9", "dirt 8"));
		String vines = "twisting_vines at=0,251..253,0";
		checkFinished(3, mcp.call(ctx, "build", blocks(vines)), "vines");
		checkThere(server, "vines", "twisting_vines_plant at=0,251..252,0\ntwisting_vines at=0,253,0");
		checkStart("OK built=0 already_there=3 ", mcp.call(ctx, "build", blocks(vines)), "vines that are there");
	}

	/** Planted, it is a sapling until it grows, and another one on top makes it grow at once. */
	private static void plantsBamboo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("gamerule random_tick_speed 0");
		build(ctx, server, 0, -3);
		String soil = "dirt at=0..2,251,0";
		carry(ctx, server, 0, List.of("bamboo 4", "dirt 8"));
		String bamboo = soil + "\nbamboo at=0,252,0;2,252..253,0\nbamboo_sapling at=1,252,0";
		checkFinished(7, mcp.call(ctx, "build", blocks(bamboo)), "bamboo");
		checkThere(server, "bamboo", soil, "bamboo_sapling at=0..1,252,0\nbamboo at=2,252..253,0");
		checkStart("OK built=0 already_there=7 ", mcp.call(ctx, "build", blocks(bamboo)), "bamboo that is there");
		server.runCommand("gamerule random_tick_speed 3");
	}

	/** A single one lies along the way in which the player looks. */
	private static void laysRails(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String rails : List.of("rail[shape=east_west] at=0,251,0\npowered_rail[shape=east_west] at=3,251,0", "rail[shape=north_south] at=0,251,0\npowered_rail[shape=north_south] at=3,251,0")) {
			build(ctx, server, 0, -3);
			carry(ctx, server, 0, List.of("rail 1", "powered_rail 1"));
			checkFinished(2, mcp.call(ctx, "build", blocks(rails)), rails);
			checkThere(server, rails, rails);
		}
	}

	/** The house stands already, and its door is closed. The player opens it on the way in, unless something would come off with it. */
	private static void furnishesBehindADoor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos door = new BlockPos(0, FEET, 2);
		build(ctx, server, 0, 5);
		fill(server, new BlockPos(-2, FEET, -2), new BlockPos(2, FEET + 3, 2), "oak_planks");
		fill(server, new BlockPos(-1, FEET, -1), new BlockPos(1, FEET + 2, 1), "air");
		placeDoor(ctx, server, door, "oak_door", "facing=north");
		place(ctx, server, door.offset(0, 1, 1), "wall_torch[facing=south]");
		carry(ctx, server, 0, List.of("chest 1", "torch 1", "crafting_table 1", "dirt 8"));
		String outside = mcp.call(ctx, "build", blocks(FURNITURE));
		checkStart("ERR NOT_BUILT | no block was placed, and 3 are left: a door on the way to it did not open, or something would come off or down with it; ", outside,
			"with a torch on the door");
		Matcher inside = Pattern.compile("; it can be placed from (-?\\d+),(\\d+),(-?\\d+); .* \\| hint=call goto to \\1,\\2,\\3, then call build again with the same arguments").matcher(outside);
		if (!inside.find()) throw new AssertionError("with a torch on the door: expected a place to go to, but was <" + outside + ">");
		String way = mcp.call(ctx, "goto", target(Integer.parseInt(inside.group(1)), Integer.parseInt(inside.group(2)), Integer.parseInt(inside.group(3))));
		if (!way.contains("oak_door at 0,251,2 stays closed, because wall_torch at 0,252,3 would come off or down with it; switch_block opens it all the same")) {
			throw new AssertionError("going to that place: expected to be told of the door, but was <" + way + ">");
		}

		place(ctx, server, door.offset(0, 1, 1), "air");
		checkFinished(3, mcp.call(ctx, "build", new JsonObject()), "from outside the door");
		checkThere(server, "from outside the door", FURNISHED);
		boolean open = server.computeOnServer(s -> s.overworld().getBlockState(door).getValue(DoorBlock.OPEN));
		if (open) throw new AssertionError("the player should have closed the door behind them");
	}

	private static void goesOnWithTheFurniture(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 5);
		digAtOnce(ctx, server);
		carryHut(ctx, server, "chest 1");
		var building = mcp.send("build", blocks(FURNISHED));
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(-1, FEET, -1)).is(Blocks.CHEST), WorkProgress.MAX_TICKS);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED | the user paused you while building at -2..2,251..254,-2..2; so far built=", mcp.await(ctx, "build", building), "pausing with the chest in the room");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		String reply = mcp.call(ctx, "build", new JsonObject());
		if (!reply.matches("OK built=\\d+ pos=\\S+")) throw new AssertionError("going on with the furniture: expected that all is built, but was <" + reply + ">");
		checkThere(server, "going on with the furniture", FURNISHED);
		digAsUsual(ctx, server);
	}

	private static void bringsInLaterWhatWasMissing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 5);
		digAtOnce(ctx, server);
		carryHut(ctx, server, "dirt 1");
		String reply = mcp.call(ctx, "build", blocks(FURNISHED));
		checkStart("OK built=" + (HUT_BLOCKS + 2) + " left=1 stopped=no_blocks pos=", reply, "a house without its chest");
		checkEnd(" hint=\"get what is missing, then call build again with the same arguments\"\nleft\n- chest[facing=south] at=-1,251,-1\nmissing\n- chest n=1", reply,
			"a house without its chest");
		carry(ctx, server, 0, List.of("chest 1"));
		checkFinished(1, mcp.call(ctx, "build", new JsonObject()), "the chest behind the door");
		checkThere(server, "the chest behind the door", FURNISHED);
		digAsUsual(ctx, server);
	}

	/** What the hut and its furniture take, with something else in the place of the chest. */
	private static void carryHut(ClientGameTestContext ctx, TestServerContext server, String chest) {
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 7", "oak_door 1", "torch 1", "crafting_table 1", "dirt 8", chest));
	}

	private static void house(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 6);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("cobblestone 58", "oak_planks 64", "oak_planks 64", "oak_planks 16", "glass 6", "oak_stairs 3", "oak_door 1", "chest 1", "furnace 1",
			"crafting_table 1", "red_bed 1", "torch 4", "lantern 2", "dirt 8"));
		checkFinished(HOUSE_BLOCKS, mcp.call(ctx, "build", blocks(HOUSE)), "a house with two storeys");
		checkThere(server, "a house with two storeys", HOUSE);
		// Whoever walks in from outside looks to the north, and the door is on their side of its place.
		checkHigh(server, new Vec3(0.5, 252.5, 2.95), new Vec3(0.5, 252.5, 2.05), "the door to the north");
		checkStart("OK ", mcp.call(ctx, "goto", target(0, FEET + 4, 0)), "going up the stairs");
		digAsUsual(ctx, server);
	}
}
