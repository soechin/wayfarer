package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;
import wayfarer.client.world.BlockSurroundings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkEnd;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.BuildScene.fill;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;

/** What {@code farm} harvests, tills and plants, what it leaves and why, and that the field stays whole meanwhile. */
public class FarmGameTest implements FabricClientGameTest {
	private static final String AGAIN = ", then call farm again with the same arguments";
	private static final String WET = "farmland[moisture=7]";
	private static final String RIPE = "wheat[age=7]";
	private static final String TOO_DARK = "it is too dark there for crops, which grow only with a light level of 9 or more";
	private static final String NO_WAY = "call goto to one of these places, which opens doors; when it finds no way, follow its hint until you are there" + AGAIN;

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
			harvestsOnlyWhatIsRipe(ctx, server, mcp);
			plantsTheSameAgain(ctx, server, mcp);
			makesAFieldAroundWater(ctx, server, mcp);
			makesAFieldOfAMeadow(ctx, server, mcp);
			clearsNoMoreGrassThanItPlants(ctx, server, mcp);
			tillsNoMoreThanThereAreSeedsFor(ctx, server, mcp);
			keepsNoSeedsForFarmlandThatIsOutOfReach(ctx, server, mcp);
			tillsWithTheBestHoeOfAKind(ctx, server, mcp);
			plantsWithoutHarvesting(ctx, server, mcp);
			harvestsWithoutPlanting(ctx, server, mcp);
			goesOnAfterAPause(ctx, server, mcp);
			goesOnWithWhatBrokeRightAfterAPause(ctx, server, mcp);
			plantsWhatIsNamedWhenTheSeedsAreGone(ctx, server, mcp);
			leavesWhatItHasNoRoomFor(ctx, server, mcp);
			leavesWhatWasThrownAwayToMakeRoom(ctx, server, mcp);
			tellsOfSeedsInTheOffHand(ctx, server, mcp);
			leavesTheDark(ctx, server, mcp);
			leavesWhereACropWouldNotGrow(ctx, server, mcp);
			tellsOfAClosedGate(ctx, server, mcp);
			leavesThePartBehindAFence(ctx, server, mcp);
			leavesThePartBehindWater(ctx, server, mcp);
			leavesAFieldThatIsABlockDeeper(ctx, server, mcp);
			leavesWhatItCannotPlantAgainFromBelow(ctx, server, mcp);
			tellsWhereTheGroundIs(ctx, server, mcp);
		}
	}

	private static JsonObject area(int x1, int z1, int x2, int z2, int y) {
		JsonObject o = new JsonObject();
		o.addProperty("x1", x1);
		o.addProperty("z1", z1);
		o.addProperty("x2", x2);
		o.addProperty("z2", z2);
		o.addProperty("y", y);
		return o;
	}

	private static JsonObject planting(String item, int x1, int z1, int x2, int z2) {
		JsonObject o = area(x1, z1, x2, z2, Y);
		o.addProperty("plant", item);
		return o;
	}

	private static JsonObject switching(BlockPos pos, String state) {
		JsonObject o = target(pos);
		o.addProperty("state", state);
		return o;
	}

	/** Every other row is ripe. */
	private static void harvestsOnlyWhatIsRipe(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(-2, Y, -2), new BlockPos(3, Y, 2), WET);
		fill(ctx, server, new BlockPos(-2, FEET, -2), new BlockPos(3, FEET, 2), "wheat[age=5]");
		for (int x = -2; x <= 3; x += 2) {
			for (int z = -2; z <= 2; z++) placeAsGenerated(ctx, server, new BlockPos(x, FEET, z), RIPE);
		}
		carry(ctx, server, 0, List.of("wheat_seeds 15"));
		String reply = mcp.call(ctx, "farm", area(-2, -2, 3, 2, Y));
		checkStart("OK harvested=15 planted=15 tilled=0 growing=30 dry=30 pos=", reply, "every other row");
		checkCarries(ctx, "wheat", 15, "after every other row");
		checkThere(server, "after every other row", "farmland at=-2..3,250,-2..2\nwheat[age=0] at=-2,251,-2..2;0,251,-2..2;2,251,-2..2\n"
			+ "wheat[age=5] at=-1,251,-2..2;1,251,-2..2;3,251,-2..2");
	}

	/** One row of each crop, and beside them what grows on a field as well and is not looked after. */
	private static void plantsTheSameAgain(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(ctx, server, new BlockPos(-3, Y, -2), new BlockPos(3, Y, 1), WET);
		fill(ctx, server, new BlockPos(-3, Y, 2), new BlockPos(3, Y, 2), "soul_sand");
		fill(ctx, server, new BlockPos(-3, Y, 3), new BlockPos(3, Y, 3), WET);
		fill(ctx, server, new BlockPos(-3, FEET, -2), new BlockPos(3, FEET, -2), RIPE);
		fill(ctx, server, new BlockPos(-3, FEET, -1), new BlockPos(3, FEET, -1), "carrots[age=7]");
		fill(ctx, server, new BlockPos(-3, FEET, 0), new BlockPos(3, FEET, 0), "potatoes[age=7]");
		fill(ctx, server, new BlockPos(-3, FEET, 1), new BlockPos(3, FEET, 1), "beetroots[age=3]");
		fill(ctx, server, new BlockPos(-3, FEET, 2), new BlockPos(3, FEET, 2), "nether_wart[age=3]");
		fill(ctx, server, new BlockPos(-3, FEET, 3), new BlockPos(3, FEET, 3), "melon_stem[age=7]");
		carry(ctx, server, 0, List.of("wheat_seeds 7", "beetroot_seeds 7"));
		String reply = mcp.call(ctx, "farm", area(-3, -2, 3, 3, Y));
		checkStart("OK harvested=35 planted=35 tilled=0 growing=35 dry=35 pos=", reply, "one row of each");
		if (!reply.contains("\ncrops\n- wheat harvested=7 planted=7 growing=7\n- carrots harvested=7 planted=7 growing=7\n- potatoes harvested=7 planted=7 growing=7\n"
			+ "- beetroots harvested=7 planted=7 growing=7\n- nether_wart harvested=7 planted=7 growing=7\n")) {
			throw new AssertionError("one row of each: each crop should have a line, but was <" + reply + ">");
		}
		checkThere(server, "after one row of each", "farmland at=-3..3,250,-2..1;-3..3,250,3\nsoul_sand at=-3..3,250,2\nwheat[age=0] at=-3..3,251,-2\n"
			+ "carrots[age=0] at=-3..3,251,-1\npotatoes[age=0] at=-3..3,251,0\nbeetroots[age=0] at=-3..3,251,1\nnether_wart[age=0] at=-3..3,251,2\n"
			+ "melon_stem[age=7] at=-3..3,251,3");
	}

	/** With a flower and a torch on two of the blocks, and a path on a third. */
	private static void makesAFieldAroundWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -5, 0);
		fill(ctx, server, new BlockPos(-3, Y, -3), new BlockPos(3, Y, 3), "grass_block");
		placeAsGenerated(ctx, server, new BlockPos(0, Y, 0), "water");
		placeAsGenerated(ctx, server, new BlockPos(1, Y, 0), "dirt");
		placeAsGenerated(ctx, server, new BlockPos(-1, Y, 0), "dirt_path");
		placeAsGenerated(ctx, server, new BlockPos(3, FEET, 3), "poppy");
		placeAsGenerated(ctx, server, new BlockPos(3, FEET, -3), "torch");
		carry(ctx, server, 0, List.of("carrot 64", "stone_hoe"));
		String reply = mcp.call(ctx, "farm", planting("carrot", -3, -3, 3, 3));
		checkStart("OK harvested=0 planted=45 tilled=45 growing=45 not_empty=2 pos=", reply, "around water");
		checkEnd("\nnot_empty\n- torch at=3,251,-3\n- poppy at=3,251,3", reply, "around water");
		expectCarried(ctx, server, "carrot 19, stone_hoe 1", "around water");
		checkThere(server, "after a field around water", "grass_block at=3,250,-3;3,250,3\npoppy at=3,251,3\ntorch at=3,251,-3\nwater at=0,250,0\ndirt_path at=-1,250,0\n"
			+ "farmland at=-3..2,250,-3..-1;-3..2,250,1..3;3,250,-2..2;-3..-2,250,0;1..2,250,0\n"
			+ "carrots[age=0] at=-3..2,251,-3..-1;-3..2,251,1..3;3,251,-2..2;-3..-2,251,0;1..2,251,0");
	}

	/**
	 * Something grows on every block, and the player begins in tall grass, from where they see nothing else. The shears in hand would lose a use with every blade
	 * (vanilla: {@code ShearsItem.mineBlock}), so they cut none.
	 */
	private static void makesAFieldOfAMeadow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(-3, Y, -2), new BlockPos(3, Y, 2), "grass_block");
		fill(ctx, server, new BlockPos(-3, FEET, -2), new BlockPos(3, FEET, 2), "short_grass");
		List<String> others = List.of("fern", "bush", "dead_bush", "short_dry_grass", "tall_dry_grass");
		for (int i = 0; i < others.size(); i++) placeAsGenerated(ctx, server, new BlockPos(i - 1, FEET, 2), others.get(i));
		for (BlockPos pos : BlockPos.betweenClosed(-3, FEET, -1, -1, FEET, 1)) placeTall(ctx, server, pos.immutable(), "tall_grass");
		placeTall(ctx, server, new BlockPos(3, FEET, 0), "large_fern");
		placeAsGenerated(ctx, server, new BlockPos(1, FEET, 0), "poppy");
		carry(ctx, server, 0, List.of("shears", "stone_hoe", "wheat_seeds 34"));
		String reply = mcp.call(ctx, "farm", planting("wheat_seeds", -3, -2, 3, 2));
		checkStart("OK harvested=0 planted=34 tilled=34 growing=34 not_empty=1 dry=34 pos=", reply, "in a meadow");
		if (!reply.contains("\nnot_empty\n- poppy at=1,251,0")) throw new AssertionError("in a meadow: it should list the flower, but was <" + reply + ">");
		checkThere(server, "after a meadow", "grass_block at=1,250,0\npoppy at=1,251,0\nfarmland at=-3..3,250,-2..-1;-3..0,250,0;2..3,250,0;-3..3,250,1..2\n"
			+ "wheat[age=0] at=-3..3,251,-2..-1;-3..0,251,0;2..3,251,0;-3..3,251,1..2");
		checkDamage(server, "shears", 0);
		checkDamage(server, "stone_hoe", 34);
	}

	private static void placeTall(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, String plant) {
		placeAsGenerated(ctx, server, pos, plant + "[half=lower]");
		placeAsGenerated(ctx, server, pos.above(), plant + "[half=upper]");
	}

	private static void checkDamage(TestServerContext server, String tool, int expected) {
		int damage = server.computeOnServer(s -> BlockScene.player(s).getInventory().getNonEquipmentItems().stream().filter(item -> BlockScene.isItem(item, tool))
			.mapToInt(ItemStack::getDamageValue).sum());
		if (damage != expected) throw new AssertionError("the damage of the " + tool + " should be " + expected + ", but is " + damage);
	}

	/** With carrots, because grass drops wheat seeds now and then. */
	private static void clearsNoMoreGrassThanItPlants(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(-1, Y, 0), new BlockPos(3, Y, 0), "dirt");
		fill(ctx, server, new BlockPos(-1, FEET, 0), new BlockPos(3, FEET, 0), "short_grass");
		JsonObject args = planting("carrot", -1, 0, 3, 0);
		carry(ctx, server, 0, List.of("carrot 5"));
		checkStart("ERR NOT_FARMED | nothing was harvested, tilled or planted, and 5 blocks are left: dirt n=5 at=-1..3,250,0 why=\"you carry no hoe to make farmland of it\"; you are at ",
			mcp.call(ctx, "farm", args), "in grass without a hoe");
		checkGrass(server, 5, "without a hoe");
		carry(ctx, server, 0, List.of("carrot 2", "wooden_hoe"));
		checkStart("OK harvested=0 planted=2 tilled=2 growing=2 dry=2 left=3 pos=", mcp.call(ctx, "farm", args), "in grass with two carrots");
		checkGrass(server, 3, "with two carrots");
		checkStart("ERR NOT_FARMED | nothing was harvested, tilled or planted, and 3 blocks are left: dirt ", mcp.call(ctx, "farm", args), "in grass without carrots");
		checkGrass(server, 3, "without carrots");
	}

	/** That so many blocks of the row still have grass on them, and the others a crop. */
	private static void checkGrass(TestServerContext server, int expected, String when) {
		List<String> there = server.computeOnServer(s -> BlockPos.betweenClosedStream(-1, FEET, 0, 3, FEET, 0).map(pos -> BlockSurroundings.id(s.overworld().getBlockState(pos))).toList());
		if (Collections.frequency(there, "short_grass") != expected || Collections.frequency(there, "carrots") != there.size() - expected) {
			throw new AssertionError("in grass " + when + ": " + expected + " blocks should still have it, but there is " + there);
		}
	}

	/** Farmland that is there already gets them first. */
	private static void tillsNoMoreThanThereAreSeedsFor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(-2, Y, -1), new BlockPos(3, Y, 1), "dirt");
		fill(ctx, server, new BlockPos(3, Y, -1), new BlockPos(3, Y, 1), WET);
		carry(ctx, server, 0, List.of("wheat_seeds 5", "wooden_hoe"));
		String reply = mcp.call(ctx, "farm", planting("wheat_seeds", -2, -1, 3, 1));
		checkStart("OK harvested=0 planted=5 tilled=2 growing=5 dry=5 left=13 pos=", reply, "with too few seeds");
		if (!reply.contains(" hint=\"get more wheat_seeds" + AGAIN + "\"") || !reply.contains("- dirt n=13 at=") || !reply.contains(" why=\"you carry no more wheat_seeds\"")) {
			throw new AssertionError("with too few seeds: it should say so, but was <" + reply + ">");
		}
		expectCarried(ctx, server, "wooden_hoe 1", "with too few seeds");
	}

	/** The seeds are fewer than the blocks of farmland behind the fence, and more than those to till in front of it. */
	private static void keepsNoSeedsForFarmlandThatIsOutOfReach(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -5, 0);
		fill(ctx, server, new BlockPos(-3, Y, -1), new BlockPos(0, Y, 1), "dirt");
		fill(ctx, server, new BlockPos(1, FEET, -3), new BlockPos(8, FEET, 3), "oak_fence");
		fill(ctx, server, new BlockPos(2, FEET, -2), new BlockPos(7, FEET, 2), "air");
		fill(ctx, server, new BlockPos(2, Y, -1), new BlockPos(7, Y, 1), WET);
		carry(ctx, server, 0, List.of("wheat_seeds 15", "wooden_hoe"));
		String reply = mcp.call(ctx, "farm", planting("wheat_seeds", -3, -1, 7, 1));
		checkStart("OK harvested=0 planted=12 tilled=12 growing=12 dry=30 left=18 pos=", reply, "with farmland behind a fence");
		checkEnd("\nleft\n- farmland n=18 at=2..7,250,-1..1 why=\"no way leads to it from where you are\"", reply, "with farmland behind a fence");
		expectCarried(ctx, server, "wheat_seeds 3, wooden_hoe 1", "with farmland behind a fence");
	}

	/** The one that is about to break comes first in the inventory, and stays as it is. */
	private static void tillsWithTheBestHoeOfAKind(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(-1, Y, 0), new BlockPos(1, Y, 0), "dirt");
		carry(ctx, server, 0, List.of("diamond_hoe[damage=1555]", "wheat_seeds 3", "diamond_hoe"));
		checkStart("OK harvested=0 planted=3 tilled=3 growing=3 dry=3 pos=", mcp.call(ctx, "farm", planting("wheat_seeds", -1, 0, 1, 0)), "with a worn and a new hoe");
		List<Integer> damage = server.computeOnServer(s -> BlockScene.player(s).getInventory().getNonEquipmentItems().stream().filter(item -> BlockScene.isItem(item, "diamond_hoe"))
			.map(ItemStack::getDamageValue).toList());
		if (!damage.equals(List.of(1555, 3))) throw new AssertionError("only the new hoe should have been used, but the damage of the two is " + damage);
	}

	private static void plantsWithoutHarvesting(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(-1, Y, 0), new BlockPos(1, Y, 0), WET);
		placeAsGenerated(ctx, server, new BlockPos(0, FEET, 0), RIPE);
		carry(ctx, server, 0, List.of("potato 8"));
		JsonObject args = planting("potato", -1, 0, 1, 0);
		args.addProperty("leave_ripe", true);
		checkStart("OK harvested=0 planted=2 tilled=0 growing=2 ripe=1 dry=3 pos=", mcp.call(ctx, "farm", args), "around ripe wheat");
		checkThere(server, "after planting around ripe wheat", "farmland at=-1..1,250,0\npotatoes[age=0] at=-1,251,0;1,251,0\nwheat[age=7] at=0,251,0");
	}

	private static void harvestsWithoutPlanting(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(-1, Y, -1), new BlockPos(1, Y, 1), WET);
		fill(ctx, server, new BlockPos(-1, FEET, -1), new BlockPos(1, FEET, 1), "carrots[age=7]");
		carry(ctx, server, 0, List.of());
		checkStart("OK harvested=9 planted=0 tilled=0 empty=9 dry=9 pos=", mcp.call(ctx, "farm", planting("none", -1, -1, 1, 1)), "without planting");
		checkThere(server, "after a harvest without planting", "farmland at=-1..1,250,-1..1");
	}

	/** The second call plants what the first one has harvested, although the arguments do not name it. */
	private static void goesOnAfterAPause(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pauseInTheMiddle(ctx, server, mcp);
		checkStart("OK harvested=", mcp.call(ctx, "farm", area(-2, -2, 2, 2, Y)), "after a pause");
		checkThere(server, "after a pause", "farmland at=-2..2,250,-2..2\nwheat[age=0] at=-2..2,251,-2..2");
		checkCarries(ctx, "wheat", 25, "after a pause");
	}

	/**
	 * The server hears only after the end of the first call that the player has harvested something, so that call can neither count it nor see what it drops.
	 * That lies at the end of the area then, where the player has nothing else to do.
	 */
	private static void goesOnWithWhatBrokeRightAfterAPause(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(-1, Y, 0), new BlockPos(1, Y, 0), WET);
		fill(ctx, server, new BlockPos(-1, FEET, 0), new BlockPos(1, FEET, 0), RIPE);
		carry(ctx, server, 0, List.of("wheat_seeds 3"));
		server.runOnServer(_ -> SlowServer.holdHits());
		var farming = mcp.send("farm", area(-1, 0, 6, 0, Y));
		while (!server.computeOnServer(_ -> SlowServer.holds())) ctx.waitTick();
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while farming at -1..6,250,0; so far harvested=0 planted=0 tilled=0 left=3 | hint=call get_status until it no longer says "
			+ "paused=true, then go on", mcp.await(ctx, "farm", farming), "pausing right after a hit");
		server.runOnServer(_ -> SlowServer.goOn());
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(BlockPos.ZERO.atY(FEET)).inflate(2)).isEmpty());
		server.runCommand("tp @e[type=item] 6.5 " + FEET + " 0.5");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		checkStart("OK harvested=2 planted=3 tilled=0 growing=3 dry=3 pos=", mcp.call(ctx, "farm", area(-1, 0, 6, 0, Y)), "after a pause right after a hit");
		checkThere(server, "after a pause right after a hit", "farmland at=-1..1,250,0\nwheat[age=0] at=-1..1,251,0");
		checkCarries(ctx, "wheat", 3, "after a pause right after a hit");
	}

	/** Without anything to plant the same again with, the places that were harvested before the pause do not stay empty. */
	private static void plantsWhatIsNamedWhenTheSeedsAreGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pauseInTheMiddle(ctx, server, mcp);
		fill(ctx, server, new BlockPos(-2, FEET, -2), new BlockPos(2, FEET, 2), "air");
		server.runCommand("kill @e[type=item]");
		carry(ctx, server, 0, List.of("carrot 25"));
		checkStart("OK harvested=0 planted=25 tilled=0 growing=25 dry=25 pos=", mcp.call(ctx, "farm", planting("carrot", -2, -2, 2, 2)), "without seeds after a pause");
		checkThere(server, "without seeds after a pause", "farmland at=-2..2,250,-2..2\ncarrots[age=0] at=-2..2,251,-2..2");
	}

	/** A field of 25 ripe wheat, of which a part is harvested and not all of that planted again. */
	private static void pauseInTheMiddle(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(-2, Y, -2), new BlockPos(2, Y, 2), WET);
		fill(ctx, server, new BlockPos(-2, FEET, -2), new BlockPos(2, FEET, 2), RIPE);
		carry(ctx, server, 0, List.of("wheat_seeds 25"));
		var farming = mcp.send("farm", area(-2, -2, 2, 2, Y));
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-2, FEET, -2, 2, FEET, 2).filter(mc.level::isEmptyBlock).count() >= 4);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "farm", farming);
		checkStart("ERR PAUSED | the user paused you while farming at -2..2,250,-2..2; so far harvested=", paused, "pausing in the middle");
		checkKeyboard(ctx, "after pausing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** It plants all the same. */
	private static void leavesWhatItHasNoRoomFor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(-1, Y, 0), new BlockPos(2, Y, 0), WET);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(2, FEET, 0), RIPE);
		List<String> items = new ArrayList<>(Collections.nCopies(36, "stick 64"));
		items.set(0, "carrot");
		carry(ctx, server, 0, items);
		String reply = mcp.call(ctx, "farm", planting("carrot", -1, 0, 2, 0));
		checkStart("OK harvested=0 planted=1 tilled=0 growing=1 dry=4 left=3 pos=", reply, "with a full inventory");
		checkEnd("\nleft\n- wheat n=3 at=0..2,251,0 why=\"the inventory has no room for what it drops\"", reply, "with a full inventory");
		checkThere(server, "with a full inventory", "farmland at=-1..2,250,0\ncarrots[age=0] at=-1,251,0\nwheat[age=7] at=0..2,251,0");
	}

	/** What the hint says makes room, although what was thrown away lies as near as what a crop can drop, and is of the same kind. */
	private static void leavesWhatWasThrownAwayToMakeRoom(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -1, 0);
		fill(ctx, server, new BlockPos(0, Y, 0), new BlockPos(2, Y, 0), WET);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(2, FEET, 0), RIPE);
		List<String> items = new ArrayList<>(Collections.nCopies(36, "stick 64"));
		items.set(0, "wheat_seeds 64");
		items.set(1, "wheat_seeds 64");
		carry(ctx, server, 0, items);
		String hint = "put things into a chest, or drop some toward a place outside the field" + AGAIN;
		check("ERR NOT_FARMED | nothing was harvested, tilled or planted, and 3 blocks are left: wheat n=3 at=0..2,251,0 why=\"the inventory has no room for what it drops\"; you are "
			+ "at -1,251,0 | hint=" + hint, mcp.call(ctx, "farm", area(0, 0, 2, 0, Y)), "with an inventory full of seeds");
		JsonObject drop = target(new BlockPos(-1, FEET, 3));
		drop.addProperty("item", "wheat_seeds");
		checkStart("OK dropped=wheat_seeds n=128 ", mcp.call(ctx, "drop", drop), "to make room");
		String reply = mcp.call(ctx, "farm", area(0, 0, 2, 0, Y));
		checkStart("OK harvested=3 planted=3 tilled=0 growing=3 dry=3 pos=", reply, "with room for wheat");
		if (reply.contains("\ndrops\n")) throw new AssertionError("what was thrown away is no matter of the field, but was told: <" + reply + ">");
		int seeds = ctx.computeOnClient(mc -> count((Player) mc.player, "wheat_seeds"));
		if (seeds >= 64) throw new AssertionError("the seeds that were thrown away should still lie there, but the player carries " + seeds);
	}

	/** Vanilla puts what the player picks up to the same in the off hand. What the hint says brings it back. */
	private static void tellsOfSeedsInTheOffHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(-1, Y, 0), new BlockPos(1, Y, 0), WET);
		fill(ctx, server, new BlockPos(-1, FEET, 0), new BlockPos(1, FEET, 0), "carrots[age=7]");
		carry(ctx, server, 0, List.of());
		server.runCommand("item replace entity @a weapon.offhand with carrot 5");
		ctx.waitFor(mc -> mc.player.getOffhandItem().getCount() == 5);
		String reply = mcp.call(ctx, "farm", area(-1, 0, 1, 0, Y));
		checkStart("OK harvested=3 planted=0 tilled=0 dry=3 left=3 pos=", reply, "with carrots in the off hand");
		if (!reply.contains(" hint=\"call equip with item=carrot, off_hand=true and take_off=true" + AGAIN + "\"\n")) {
			throw new AssertionError("with carrots in the off hand: the hint should bring them back, but was <" + reply + ">");
		}
		checkEnd("\nleft\n- farmland n=3 at=-1..1,250,0 why=\"you carry no more carrot but what is in your off hand, from where farm does not plant\"", reply,
			"with carrots in the off hand");
		JsonObject back = new JsonObject();
		back.addProperty("item", "carrot");
		back.addProperty("off_hand", true);
		back.addProperty("take_off", true);
		checkStart("OK took_off=carrot n=", mcp.call(ctx, "equip", back), "to take the carrots back");
		checkStart("OK harvested=0 planted=3 tilled=0 growing=3 dry=3 pos=", mcp.call(ctx, "farm", area(-1, 0, 1, 0, Y)), "with the carrots back");
	}

	private static void leavesTheDark(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 8, 8);
		fill(ctx, server, new BlockPos(-3, FEET, -3), new BlockPos(3, FEET + 3, 3), "stone");
		fill(ctx, server, new BlockPos(-2, FEET, -2), new BlockPos(2, FEET + 2, 2), "air");
		fill(ctx, server, new BlockPos(-1, Y, -1), new BlockPos(1, Y, -1), "dirt");
		GotoDriver.teleport(ctx, server, 0, FEET, 2);
		carry(ctx, server, 0, List.of("wheat_seeds 3", "wooden_hoe"));
		JsonObject args = planting("wheat_seeds", -1, -1, 1, -1);
		check("ERR NOT_FARMED | nothing was harvested, tilled or planted, and 3 blocks are left: dirt n=3 at=-1..1,250,-1 why=\"" + TOO_DARK
			+ "\"; you are at 0,251,2 | hint=place torches beside it with place_block" + AGAIN, mcp.call(ctx, "farm", args), "in the dark");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET, 0), "torch");
		ctx.waitFor(mc -> mc.level.getRawBrightness(new BlockPos(1, FEET, -1), 0) >= 8);
		checkStart("OK harvested=0 planted=3 tilled=3 growing=3 dry=3 pos=", mcp.call(ctx, "farm", args), "beside a torch");
	}

	/** Vanilla: light falls by one a block, a torch gives 14. So the three places have 8, 9 and 10. */
	private static void leavesWhereACropWouldNotGrow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 8, 8);
		fill(ctx, server, new BlockPos(-3, FEET, -3), new BlockPos(3, FEET + 3, 3), "stone");
		fill(ctx, server, new BlockPos(-2, FEET, -2), new BlockPos(2, FEET + 2, 2), "air");
		fill(ctx, server, new BlockPos(-1, Y, -1), new BlockPos(1, Y, -1), "dirt");
		placeAsGenerated(ctx, server, new BlockPos(2, FEET, 2), "torch");
		GotoDriver.teleport(ctx, server, 0, FEET, 2);
		ctx.waitFor(mc -> List.of(8, 9, 10).equals(BlockPos.betweenClosedStream(-1, FEET, -1, 1, FEET, -1).map(pos -> mc.level.getRawBrightness(pos, 0)).toList()));
		carry(ctx, server, 0, List.of("wheat_seeds 3", "wooden_hoe"));
		String reply = mcp.call(ctx, "farm", planting("wheat_seeds", -1, -1, 1, -1));
		checkStart("OK harvested=0 planted=2 tilled=2 growing=2 dry=2 left=1 pos=", reply, "at the edge of the light");
		checkEnd("\nleft\n- dirt at=-1,250,-1 why=\"" + TOO_DARK + "\"", reply, "at the edge of the light");
	}

	/** What the hint says gets the player to the field. */
	private static void tellsOfAClosedGate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -6, 0);
		fill(ctx, server, new BlockPos(-3, FEET, -3), new BlockPos(3, FEET, 3), "oak_fence");
		fill(ctx, server, new BlockPos(-2, FEET, -2), new BlockPos(2, FEET, 2), "air");
		BlockPos gate = new BlockPos(-3, FEET, 0);
		placeAsGenerated(ctx, server, gate, "oak_fence_gate[facing=east]");
		fill(ctx, server, new BlockPos(-1, Y, -1), new BlockPos(1, Y, 1), WET);
		fill(ctx, server, new BlockPos(-1, FEET, -1), new BlockPos(1, FEET, 1), "carrots[age=7]");
		carry(ctx, server, 0, List.of());
		check("ERR NOT_FARMED | nothing was harvested, tilled or planted, and 9 blocks are left: carrots n=9 at=-1..1,251,-1..1 why=\"no way leads to it from where you are, and "
			+ "closed fence gates stay closed, such as the one at -3,251,0\"; you are at -6,251,0 | hint=open the fence gate at -3,251,0 with switch_block, call goto to a place behind "
			+ "it, close it with switch_block" + AGAIN, mcp.call(ctx, "farm", area(-1, -1, 1, 1, Y)), "behind a gate");
		checkStart("OK ", mcp.call(ctx, "switch_block", switching(gate, "open")), "to open the gate");
		checkStart("OK ", mcp.call(ctx, "goto", target(new BlockPos(-2, FEET, 0))), "through the gate");
		checkStart("OK ", mcp.call(ctx, "switch_block", switching(gate, "closed")), "to close the gate");
		checkStart("OK harvested=9 planted=9 tilled=0 growing=9 dry=9 pos=", mcp.call(ctx, "farm", area(-1, -1, 1, 1, Y)), "behind the gate");
		if (!ctx.computeOnClient(mc -> mc.level.getBlockState(gate).is(Blocks.OAK_FENCE_GATE))) throw new AssertionError("the gate should still be there");
	}

	/** Beside it is a pen for animals, whose gate does not lead there. */
	private static void leavesThePartBehindAFence(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -5, 0);
		for (BlockPos ground : List.of(new BlockPos(-3, Y, -1), new BlockPos(2, Y, -1))) {
			BlockPos opposite = ground.offset(ground.getX() < 0 ? 3 : 1, 0, 2);
			fill(ctx, server, ground, opposite, WET);
			fill(ctx, server, ground.above(), opposite.above(), RIPE);
		}
		for (int x : new int[] {1, 4}) fill(ctx, server, new BlockPos(x, FEET, -2), new BlockPos(x, FEET, 2), "oak_fence");
		for (int z : new int[] {-2, 2}) fill(ctx, server, new BlockPos(1, FEET, z), new BlockPos(4, FEET, z), "oak_fence");
		fill(ctx, server, new BlockPos(1, FEET, 3), new BlockPos(4, FEET, 5), "oak_fence");
		fill(ctx, server, new BlockPos(2, FEET, 3), new BlockPos(3, FEET, 4), "air");
		placeAsGenerated(ctx, server, new BlockPos(1, FEET, 4), "oak_fence_gate[facing=east]");
		carry(ctx, server, 0, List.of("wheat_seeds 12"));
		String reply = mcp.call(ctx, "farm", area(-3, -1, 3, 1, Y));
		checkStart("OK harvested=12 planted=12 tilled=0 growing=12 dry=18 left=6 pos=", reply, "with a part behind a fence");
		if (!reply.contains("\nleft\n- wheat n=6 at=2..3,251,-1..1 why=\"no way leads to it from where you are\"")) {
			throw new AssertionError("with a part behind a fence: it should name that part, but was <" + reply + ">");
		}
	}

	/** The player is inside the fence already, so its gate leads nowhere. What the hints say gets them over the water. */
	private static void leavesThePartBehindWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 6);
		fill(ctx, server, new BlockPos(-4, FEET, -2), new BlockPos(4, FEET, 2), "oak_fence");
		fill(ctx, server, new BlockPos(-3, FEET, -1), new BlockPos(3, FEET, 1), "air");
		placeAsGenerated(ctx, server, new BlockPos(-4, FEET, 0), "oak_fence_gate[facing=east]");
		for (int x : new int[] {-3, 1}) {
			fill(ctx, server, new BlockPos(x, Y, -1), new BlockPos(x + 2, Y, 1), WET);
			fill(ctx, server, new BlockPos(x, FEET, -1), new BlockPos(x + 2, FEET, 1), RIPE);
		}
		fill(ctx, server, new BlockPos(0, Y, -1), new BlockPos(0, Y, 1), "water");
		BlockScene.standAt(ctx, server, -2.5, Y + 0.9375, 0.5);
		carry(ctx, server, 0, List.of("wheat_seeds 18", "dirt 16"));
		String reply = mcp.call(ctx, "farm", area(-3, -1, 3, 1, Y));
		checkStart("OK harvested=9 planted=9 tilled=0 growing=9 left=9 pos=", reply, "with a part behind water");
		if (!reply.contains(" hint=\"" + NO_WAY + "\"\n") || !reply.contains("\nleft\n- wheat n=9 at=1..3,251,-1..1 why=\"no way leads to it from where you are\"")) {
			throw new AssertionError("with a part behind water: no gate leads there, but the reply was <" + reply + ">");
		}
		BlockPos there = new BlockPos(1, FEET, 0);
		String none = mcp.call(ctx, "goto", target(there));
		checkStart("ERR NO_PATH | ", none, "over the water");
		if (!none.contains("otherwise make_path with the same target")) throw new AssertionError("over the water: the hint should go on, but was <" + none + ">");
		checkStart("OK pos=1,", mcp.call(ctx, "make_path", target(there)), "over the water");
		checkStart("OK harvested=9 planted=9 tilled=0 growing=18 pos=", mcp.call(ctx, "farm", area(-3, -1, 3, 1, Y)), "behind the water");
	}

	/** From the edge the player would reach the first row, but what it drops would stay down there, where they do not jump. */
	private static void leavesAFieldThatIsABlockDeeper(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -2, 0);
		fill(ctx, server, new BlockPos(-1, Y, -1), new BlockPos(1, Y, 1), "air");
		fill(ctx, server, new BlockPos(-1, Y - 1, -1), new BlockPos(1, Y - 1, 1), WET);
		fill(ctx, server, new BlockPos(-1, Y, -1), new BlockPos(1, Y, 1), RIPE);
		carry(ctx, server, 0, List.of());
		check("ERR NOT_FARMED | nothing was harvested, tilled or planted, and 9 blocks are left: wheat n=9 at=-1..1,250,-1..1 why=\"no way leads to it from where you are\"; you are at "
			+ "-2,251,0 | hint=" + NO_WAY, mcp.call(ctx, "farm", area(-1, -1, 1, 1, Y - 1)),
			"a block deeper");
	}

	/** From beside a field two blocks high the player sees the crops, but not the top of the ground. */
	private static void leavesWhatItCannotPlantAgainFromBelow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -2, 0);
		fill(ctx, server, new BlockPos(-1, FEET, -1), new BlockPos(1, FEET, 1), "stone");
		fill(ctx, server, new BlockPos(-1, FEET + 1, -1), new BlockPos(1, FEET + 1, 1), WET);
		fill(ctx, server, new BlockPos(-1, FEET + 2, -1), new BlockPos(1, FEET + 2, 1), "carrots[age=7]");
		carry(ctx, server, 0, List.of("carrot"));
		check("ERR NOT_FARMED | nothing was harvested, tilled or planted, and 9 blocks are left: carrots n=9 at=-1..1,253,-1..1 why=\"no way leads to it from where you are\"; you are "
			+ "at -2,251,0 | hint=" + NO_WAY, mcp.call(ctx, "farm", area(-1, -1, 1, 1, FEET + 1)), "from below");
		JsonObject harvest = area(-1, -1, 1, 1, FEET + 1);
		harvest.addProperty("plant", "none");
		checkStart("OK harvested=8 planted=0 tilled=0 empty=8 dry=9 left=1 pos=", mcp.call(ctx, "farm", harvest), "from below without planting");
	}

	private static void tellsWhereTheGroundIs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		check("ERR NOT_FARMED | in that area there is no crop at y=251 and no farmland at y=250 | hint=call inspect_area to see which blocks are there: y is that of the ground, one "
			+ "below the crops; to make a field of dirt or grass_block, name in plant what to plant", mcp.call(ctx, "farm", area(-1, 0, 1, 0, Y)), "on stone");
		// Vanilla: the overworld ends above y=319 (data/minecraft/dimension_type/overworld.json), so there is no ground at y=320 that the hint could name.
		check("ERR NOT_FARMED | in that area there is no crop at y=320 and no farmland at y=319 | hint=call inspect_area to see which blocks are there: y is that of the ground, one "
			+ "below the crops; to make a field of dirt or grass_block, name in plant what to plant", mcp.call(ctx, "farm", area(-1, 0, 1, 0, 319)), "at the top of the world");
		fill(ctx, server, new BlockPos(-1, Y, 0), new BlockPos(1, Y, 0), WET);
		fill(ctx, server, new BlockPos(-1, FEET, 0), new BlockPos(1, FEET, 0), "wheat[age=2]");
		check("ERR NOT_FARMED | in that area there is no crop at y=252 and no farmland at y=251 | hint=call farm again with y=250, where the ground of the field is",
			mcp.call(ctx, "farm", area(-1, 0, 1, 0, FEET)), "with the y of the crops");
		check("OK harvested=0 planted=0 tilled=0 growing=3 dry=3 pos=-3,251,0\ncrops\n- wheat growing=3", mcp.call(ctx, "farm", area(-1, 0, 1, 0, Y)), "with nothing to do");
	}

	/** Who harvests gets one of this for each, and a number of seeds that is up to chance. */
	private static void checkCarries(ClientGameTestContext ctx, String item, int count, String when) {
		int carried = ctx.computeOnClient(mc -> count((Player) mc.player, item));
		if (carried != count) throw new AssertionError(when + ": expected " + count + " " + item + " but was " + carried);
	}
}
