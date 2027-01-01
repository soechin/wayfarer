package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.standAt;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.RockScene.ABOVE;
import static wayfarer.gametest.RockScene.SIDE;
import static wayfarer.gametest.RockScene.SOUTH;
import static wayfarer.gametest.RockScene.TUNNEL;
import static wayfarer.gametest.RockScene.TUNNEL_LENGTH;
import static wayfarer.gametest.RockScene.checkCount;
import static wayfarer.gametest.RockScene.checkTunnelIsLit;
import static wayfarer.gametest.RockScene.fill;
import static wayfarer.gametest.RockScene.rock;
import static wayfarer.gametest.RockScene.tunnel;

/**
 * {@code mine} on a rock high in the air: it takes a vein that goes on behind stone, one deep below the player, one at the end of a dark tunnel, which gets torches, one near a tunnel, from which it digs, and a tree higher than the player reaches, all of it with the right tool and dirt to stand on, never on its logs, also a log that drops onto its crown, and no log more than asked for without a tool; steps closer to what lies in a slot;
 * walks down no further than a jump goes up; does not begin in a doorway, nor go on in one; gets out of water that something has pushed the player into; digs nothing with a pickaxe that is not good enough; leaves ore beside or above lava, and takes ore that it only gets beside; goes on in a second call when the time is up, also on the way there; stops when the
 * inventory is full or the tool is gone; leaves alone what players have built; and stops when paused.
 */
public class MineGameTest implements FabricClientGameTest {
	/** Where a wall begins that has ore in it. */
	private static final int WALL = 4;
	private static final BlockPos ORE = new BlockPos(0, FEET + 1, WALL);
	/** The lowest log of a tree. */
	private static final BlockPos TRUNK = new BlockPos(0, FEET, 6);
	private static final String GROWN = "oak_leaves[persistent=false,distance=1]";
	private static final Pattern LEFT = Pattern.compile("\nleft\n- \\w+(?: n=\\d+)? pos=(-?\\d+),(-?\\d+),(-?\\d+)");
	/**
	 * Measured: the high tree takes 343 to 426 ticks. It took 934 when the player placed blocks (logs at that time) and dug them again, on and on, and had all
	 * logs in the end, too.
	 * Design choice: about 1.4 times the longest of these. Cost: a player who is a little slow is not noticed.
	 */
	private static final int HIGH_TREE_TICKS = 600;
	/**
	 * Measured: 336 to 352 ticks. It took 1,084 to 1,096, which is as long as a call may take, when each hole was tried from three places. Design choice: about
	 * halfway between. Cost: a player who is a little slow is not noticed.
	 */
	private static final int BLOCKED_HOLES_TICKS = 700;
	private static final String NO_TREE = "ERR NOT_ALLOWED | no leaves grow on this oak_log, so it may be a part of a building | hint=to get wood, call mine at a log with"
		+ " leaves around it; to take this one all the same, call break_block";
	private static final String PICK_ANOTHER = " | hint=pick another block; from here, another call for this one ends in the same way";
	private static final String NO_WAY = "; mine opens no doors, and goes down only where you can jump up again; you are at ";
	private static final String BESIDE_TREE = " | hint=call goto to a place beside it, then call mine again with the same x, y, z and count; when that fails too, pick another block";
	private static final String BESIDE_ORE = " | hint=call goto to a place beside it, and make_path when goto finds no way, then call mine again with the same x, y, z and count; when"
		+ " that fails too, pick another block";
	private static final String WITHOUT_AN_AXE = " slow=\"without wooden_axe or better, each block takes longer, and mine stops as soon as it has count blocks\"";
	/** Longer than ore takes with a stone pickaxe (23 ticks). */
	private static final int SETTLE_TICKS = 40;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			minesAVeinBehindStone(ctx, server, mcp);
			digsDownToAVeinAndCanWalkBack(ctx, server, mcp);
			keepsAWayThatLeadsOverOre(ctx, server, mcp);
			keepsTheFloorOfACave(ctx, server, mcp);
			givesUpHolesThatCannotBeMended(ctx, server, mcp);
			lightsTheWayToAVein(ctx, server, mcp);
			beginsTheWayInATunnelNearTheOre(ctx, server, mcp);
			fellsATreeHigherThanThePlayerReaches(ctx, server, mcp);
			leavesTheTopOfATreeWithoutBlocksToStandOn(ctx, server, mcp);
			getsALogDownFromTheTopOfTheCrown(ctx, server, mcp);
			takesNoLogMoreThanAskedForByHand(ctx, server, mcp);
			tellsWhyATreeIsLeftWhenTheAxeIsGone(ctx, server, mcp);
			stepsCloserToWhatLiesInASlot(ctx, server, mcp);
			walksDownAsFarAsAJumpGoesUp(ctx, server, mcp);
			walksDownNoFurtherThanAJumpGoesUp(ctx, server, mcp);
			tellsTheWayOutOfAClosedHouse(ctx, server, mcp);
			tellsThatALogIsTooHigh(ctx, server, mcp);
			doesNotBeginInADoorway(ctx, server, mcp);
			doesNotGoOnInADoorway(ctx, server, mcp);
			goesOnAfterAPushIntoWater(ctx, server, mcp);
			saysThatThereIsNoShore(ctx, server, mcp);
			keepsOreForABetterPickaxe(ctx, server, mcp);
			leavesOreBesideLava(ctx, server, mcp);
			leavesOreAboveLava(ctx, server, mcp);
			minesOreWithLavaAboveItsPlace(ctx, server, mcp);
			goesOnInASecondCall(ctx, server, mcp);
			goesOnWhenTheTimeIsUpOnTheWay(ctx, server, mcp);
			forgetsATreeThatIsGone(ctx, server, mcp);
			stopsWhenTheInventoryIsFull(ctx, server, mcp);
			needsNoRoomInCreativeMode(ctx, server, mcp);
			stopsWhenTheToolIsGone(ctx, server, mcp);
			keepsAGoodToolFromBreaking(ctx, server, mcp);
			leavesAloneWhatIsNoVeinOrTree(ctx, server, mcp);
			leavesAHouseThatTouchesATree(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
		}
	}

	/** Four blocks, each of which touches the next one only at an edge or a corner; one shows, and the last two are in deepslate. */
	private static void minesAVeinBehindStone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		placeAsGenerated(ctx, server, ORE, "iron_ore");
		placeAsGenerated(ctx, server, ORE.offset(1, 1, 1), "iron_ore");
		placeAsGenerated(ctx, server, ORE.offset(1, 2, 2), "deepslate_iron_ore");
		placeAsGenerated(ctx, server, ORE.offset(2, 3, 3), "deepslate_iron_ore");
		carry(ctx, server, 0, List.of("stone_pickaxe"));
		String answer = mine(ctx, mcp, ORE);
		checkAll(answer, "iron_ore", 4, "raw_iron", "a vein behind stone");
		checkCount(server, Blocks.IRON_ORE, 0, "iron ore after mining");
		checkCount(server, Blocks.DEEPSLATE_IRON_ORE, 0, "deepslate iron ore after mining");
		checkHas(server, "raw_iron", 4, "a vein behind stone");
		checkKeyboard(ctx, "after mining a vein");
	}

	/** Then {@code goto}, which never digs, takes the player up again. */
	private static void digsDownToAVeinAndCanWalkBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos ore = new BlockPos(0, Y - 6, 0);
		placeAsGenerated(ctx, server, ore, "coal_ore");
		placeAsGenerated(ctx, server, ore.east(), "coal_ore");
		placeAsGenerated(ctx, server, ore.below(), "coal_ore");
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkAll(mine(ctx, mcp, ore), "coal_ore", 3, "coal", "a vein deep below");
		checkHas(server, "coal", 3, "a vein deep below");
		BlockPos above = new BlockPos(5, FEET, 5);
		GotoDriver.check("OK pos=" + text(above), mcp.call(ctx, "goto", target(above)), "after mining a vein deep below");
	}

	/** A way down as an earlier call leaves it, with one step on a vein two blocks deep. The player has not stood on that step in this call. */
	private static void keepsAWayThatLeadsOverOre(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos top = new BlockPos(0, FEET, 0);
		for (int i = 1; i <= 5; i++) fill(server, top.offset(0, -i, i), top.offset(0, 2 - i, i), "air");
		BlockPos step = top.offset(0, -3, 2);
		placeAsGenerated(ctx, server, step, "coal_ore");
		placeAsGenerated(ctx, server, step.below(), "coal_ore");
		BlockPos bottom = top.offset(0, -5, 5);
		teleport(ctx, server, bottom.getX(), bottom.getY(), bottom.getZ());
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 8"));
		checkAll(mine(ctx, mcp, step), "coal_ore", 2, "coal", "a step of a way");
		GotoDriver.check("OK pos=" + text(top), mcp.call(ctx, "goto", target(top)), "after mining a step of the way");
	}

	/** Ore all over the floor of a cave, and more below the middle of it. The rock is of diorite, and so is what the player puts back. */
	private static void keepsTheFloorOfACave(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos middle = new BlockPos(0, Y - 6, 0);
		fill(server, middle.offset(-6, -3, -5), middle.offset(6, 3, 5), "diorite");
		fill(server, middle.offset(-4, 1, -3), middle.offset(4, 3, 3), "air");
		List<BlockPos> ore = BlockPos.betweenClosedStream(middle.offset(-2, 0, -1), middle.offset(2, 0, 1)).map(BlockPos::immutable).toList();
		List<BlockPos> below = List.of(middle.below(), middle.offset(1, -1, 0), middle.below(2));
		for (BlockPos pos : ore) placeAsGenerated(ctx, server, pos, "coal_ore");
		for (BlockPos pos : below) placeAsGenerated(ctx, server, pos, "coal_ore");
		teleport(ctx, server, -4, middle.getY() + 1, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 64", "diorite 32"));
		int n = ore.size() + below.size();
		checkAll(mine(ctx, mcp, middle), "coal_ore", n, "coal", "the floor of a cave");
		for (BlockPos pos : ore) {
			Block floor = server.computeOnServer(l -> l.overworld().getBlockState(pos).getBlock());
			if (floor != Blocks.DIORITE) throw new AssertionError("the floor of the cave should be of diorite again, but at " + text(pos) + " is " + floor);
		}
	}

	/** In each block of the ore is an armor stand, so low that the player looks over it when they mine, which keeps any other block out of its place. */
	private static void givesUpHolesThatCannotBeMended(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos middle = new BlockPos(0, Y - 6, 0);
		fill(server, middle.offset(-4, 1, -2), middle.offset(4, 3, 2), "air");
		List<BlockPos> ore = BlockPos.betweenClosedStream(middle.west(2), middle.east(2)).map(BlockPos::immutable).toList();
		for (BlockPos pos : ore) {
			placeAsGenerated(ctx, server, pos, "coal_ore");
			server.runCommand("summon armor_stand " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " {NoGravity:1b,attributes:[{id:\"minecraft:scale\",base:0.1}]}");
		}
		teleport(ctx, server, -4, middle.getY() + 1, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 64"));
		long start = time(ctx);
		checkAll(mine(ctx, mcp, middle), "coal_ore", ore.size(), "coal", "with holes that cannot be mended");
		long ticks = time(ctx) - start;
		if (ticks > BLOCKED_HOLES_TICKS) throw new AssertionError("holes that cannot be mended should be given up within " + BLOCKED_HOLES_TICKS + " ticks, but it took " + ticks);
		checkCount(server, Blocks.COBBLESTONE, 0, "blocks in holes that cannot be mended");
		server.runCommand("kill @e[type=armor_stand]");
	}

	/** The whole way is there already, so that the player only walks: one torch where they set out, and one on the way. */
	private static void lightsTheWayToAVein(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		tunnel(ctx, server, TUNNEL_LENGTH);
		BlockPos ore = TUNNEL.offset(0, 1, TUNNEL_LENGTH);
		placeAsGenerated(ctx, server, ore, "coal_ore");
		carry(ctx, server, 0, List.of("iron_pickaxe", "torch 5"));
		String answer = mine(ctx, mcp, ore);
		// The coal can roll into the hole, so that some stone has to go for it.
		if (!answer.matches("OK mined=coal_ore n=1 pos=\\S+ torches=2\ngot\n(- cobblestone n=\\d+\n)?- coal n=1")) throw new AssertionError("mine at the end of a tunnel: " + answer);
		checkTunnelIsLit(server);
	}

	/** Stairs from an earlier call lead down from the other side of the rock, and three blocks of stone are left between their end and the ore. */
	private static void beginsTheWayInATunnelNearTheOre(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int deep = 10;
		BlockPos top = new BlockPos(SIDE - 2, FEET, -SIDE + 2);
		for (int i = 1; i <= deep; i++) fill(server, top.offset(0, -i, i), top.offset(0, 2 - i, i), "air");
		BlockPos ore = top.offset(0, 1 - deep, deep + 4);
		placeAsGenerated(ctx, server, ore, "coal_ore");
		teleport(ctx, server, -SIDE + 2, FEET, ore.getZ());
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		int stone = RockScene.count(server, Blocks.STONE);
		checkAll(mine(ctx, mcp, ore), "coal_ore", 1, "coal", "beside a tunnel");
		int dug = stone - RockScene.count(server, Blocks.STONE);
		// It takes 6, and some more when the coal rolls into the hole. From above it would be 2 at least for each step down.
		if (dug >= 2 * deep) throw new AssertionError("the way to the ore should begin at the end of the tunnel, but " + dug + " blocks of stone are gone");
	}

	/** Nine logs, of which seven are in reach from the ground. The player stands on dirt for the others, and takes it away again. */
	private static void fellsATreeHigherThanThePlayerReaches(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int height = 9;
		tree(ctx, server, height, 1);
		teleport(ctx, server, 0, FEET, -2);
		carry(ctx, server, 0, List.of("iron_axe", "dirt 3"));
		int logs = placed(server, Items.OAK_LOG);
		int dirt = placed(server, Items.DIRT);
		long start = time(ctx);
		checkAll(mine(ctx, mcp, TRUNK), "oak_log", height, "oak_log", "a high tree");
		long ticks = time(ctx) - start;
		if (ticks > HIGH_TREE_TICKS) throw new AssertionError("a high tree should be felled within " + HIGH_TREE_TICKS + " ticks, but took " + ticks);
		checkCount(server, Blocks.OAK_LOG, 0, "logs after felling a tree");
		checkHas(server, "oak_log", height, "a high tree");
		checkCount(server, Blocks.DIRT, 0, "dirt after felling a tree");
		checkHas(server, "dirt", 3, "a high tree");
		if (placed(server, Items.DIRT) == dirt) throw new AssertionError("the player should have stood on dirt");
		checkPlacedNoLog(server, logs, "a high tree");
		int y = ctx.computeOnClient(mc -> mc.player.getBlockY());
		if (y != FEET) throw new AssertionError("after felling a tree the player should be on the ground, but is at y=" + y);
	}

	/**
	 * The last log drops onto leaves with nothing above them, and is still in the air when nothing is left to dig. The player gets at these leaves only from
	 * where they have taken that log: they are two blocks aside, so that one block lower they are out of reach.
	 */
	private static void getsALogDownFromTheTopOfTheCrown(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int height = 9;
		BlockPos top = TRUNK.above(height - 1);
		tree(ctx, server, height, 1);
		fill(server, top.offset(-2, 0, -2), top.offset(2, 1, 2), "air");
		placeAsGenerated(ctx, server, top, "oak_log");
		teleport(ctx, server, 0, FEET, -2);
		carry(ctx, server, 0, List.of("iron_axe", "dirt 3"));
		var mining = mcp.send("mine", args(TRUNK, 1));
		ctx.waitFor(mc -> mc.level.getBlockState(top).isAir() && !mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(top)).isEmpty(), HIGH_TREE_TICKS);
		int x = ctx.computeOnClient(mc -> mc.player.getBlockX());
		BlockPos leaves = new BlockPos(x > 0 ? x - 2 : x + 2, top.getY() - 1, top.getZ());
		server.runCommand("execute positioned " + text(top).replace(',', ' ') + " as @e[type=item,distance=..2,limit=1,sort=nearest] run data merge entity @s {Motion:[0d,0d,0d],Pos:["
			+ (leaves.getX() + 0.5) + "d," + (leaves.getY() + 1.3) + "d," + (leaves.getZ() + 0.5) + "d]}");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(leaves.above())).stream().anyMatch(ItemEntity::onGround));
		checkAll(mcp.await(ctx, "mine", mining), "oak_log", height, "oak_log", "a tree with a log on top of its crown");
		checkHas(server, "oak_log", height, "a log on top of the crown");
		checkHas(server, "dirt", 3, "a log on top of the crown");
	}

	/** With nothing to stand on but the logs, which stay in the inventory. The next call gets the upper ones, once the player carries dirt. */
	private static void leavesTheTopOfATreeWithoutBlocksToStandOn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int height = 9;
		tree(ctx, server, height, 1);
		teleport(ctx, server, 0, FEET, -2);
		carry(ctx, server, 0, List.of("iron_axe"));
		int logs = placed(server, Items.OAK_LOG);
		String answer = mine(ctx, mcp, TRUNK);
		BlockPos high = TRUNK.above(height - 2);
		String expected = "OK mined=oak_log n=7 left=2 pos=\\S+\ngot\n(?s:.*)- oak_log n=7(?s:.*)\nleft\n- oak_log n=2 pos=" + text(high) + " others=" + text(high.above())
			+ " why=\"no place to walk to was found from which you see and reach it, and you carry too few blocks to stand on; with 3 blocks such as dirt in the inventory, mine gets higher\"";
		if (!answer.matches(expected)) throw new AssertionError("mine a high tree without blocks to stand on: expected <" + expected + "> but was <" + answer + ">");
		for (BlockPos log : List.of(high, high.above())) expectOnServer(server, log, "oak_log", "out of reach");
		checkPlacedNoLog(server, logs, "without blocks to stand on");
		carry(ctx, server, 0, List.of("iron_axe", "dirt 3"));
		checkAll(mine(ctx, mcp, high), "oak_log", 2, "oak_log", "the top of a tree");
		checkHas(server, "dirt", 3, "the top of a tree");
	}

	/** How many of the item the player has placed so far, as the server counts them. */
	private static int placed(TestServerContext server, Item item) {
		return server.computeOnServer(s -> BlockScene.player(s).getStats().getValue(Stats.ITEM_USED.get(item)));
	}

	private static void checkPlacedNoLog(TestServerContext server, int before, String when) {
		int more = placed(server, Items.OAK_LOG) - before;
		if (more > 0) throw new AssertionError(when + ": the player should not stand on logs, but has placed " + more);
	}

	/** The lower ones, so that what is left is still a tree. */
	private static void takesNoLogMoreThanAskedForByHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int height = 4;
		tree(ctx, server, height, 1);
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of());
		String answer = mine(ctx, mcp, TRUNK, 2);
		String expected = "OK mined=oak_log n=2 left=2 pos=\\S+" + WITHOUT_AN_AXE + "\ngot\n- oak_log n=2\nleft\n- oak_log n=2 pos=" + text(TRUNK.above(2)) + " others=" + text(TRUNK.above(3));
		if (!answer.matches(expected)) throw new AssertionError("mine two logs by hand: expected <" + expected + "> but was <" + answer + ">");
		checkCount(server, Blocks.OAK_LOG, height - 2, "logs after taking two by hand");
	}

	/** Vanilla: a stone axe lasts for 131 blocks. */
	private static void tellsWhyATreeIsLeftWhenTheAxeIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		tree(ctx, server, 4, 1);
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("stone_axe[damage=130]"));
		String answer = mine(ctx, mcp, TRUNK, 1);
		if (!answer.matches("OK mined=oak_log n=1 left=3 pos=\\S+" + WITHOUT_AN_AXE + "\n(?s:.*)")) throw new AssertionError("with an axe for one log: " + answer);
	}

	/**
	 * A log lies under a ceiling one block high, against the wall at the back. It comes only to a player who goes farther into the place in front than they
	 * have to for standing there.
	 */
	private static void stepsCloserToWhatLiesInASlot(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos log = new BlockPos(0, FEET, 3);
		placeAsGenerated(ctx, server, log, "oak_log");
		placeAsGenerated(ctx, server, log.above(), GROWN);
		BlockPos slot = log.east(2);
		fill(server, slot.offset(0, 0, -1), slot.offset(1, 1, 1), "stone");
		fill(server, slot, slot, "air");
		carry(ctx, server, 0, List.of("iron_axe"));
		teleport(ctx, server, 0, FEET, 0);
		server.runCommand("summon item " + (slot.getX() + 0.875) + " " + FEET + " " + (slot.getZ() + 0.5) + " {Item:{id:oak_log}}");
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(slot)).isEmpty());
		String answer = mine(ctx, mcp, log);
		if (!answer.matches("OK mined=oak_log n=1 pos=\\S+\ngot\n- oak_log n=2")) {
			throw new AssertionError("mine beside a log in a slot: expected <OK mined=oak_log n=1 pos=...> with oak_log n=2 and nothing left lying but was <" + answer + ">");
		}
	}

	/** From stone onto soul sand it is 1.125 blocks down, although the feet are two blocks lower then. */
	private static void walksDownAsFarAsAJumpGoesUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos log = logBelowALedge(ctx, server, "stone", 1, 1, "soul_sand");
		checkAll(mine(ctx, mcp, log), "oak_log", 1, "oak_log", "a log 1.125 blocks below");
	}

	/** From soul sand onto stone it is 1.875 blocks down, although the feet are only one block lower then. */
	private static void walksDownNoFurtherThanAJumpGoesUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos log = logBelowALedge(ctx, server, "soul_sand", 0.875, 2, "stone");
		check("ERR NOT_MINED | could not mine any oak_log: no place to walk to was found from which you see and reach it" + NO_WAY + text(new BlockPos(0, Y, 0))
			+ BESIDE_TREE, mine(ctx, mcp, log), "a log 1.875 blocks below");
		expectOnServer(server, log, "oak_log", "1.875 blocks below");
	}

	/** It is of planks all around, with a closed door toward the tree, and there is ore outside as well. As the hint says, {@code goto} leads out to the tree. */
	private static void tellsTheWayOutOfAClosedHouse(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		tree(ctx, server, 4, 1);
		BlockPos ore = new BlockPos(6, Y, 6);
		placeAsGenerated(ctx, server, ore, "iron_ore");
		BlockPos inside = new BlockPos(0, FEET, -2);
		fill(server, inside.offset(-3, -1, -3), inside.offset(3, 3, 3), "oak_planks");
		fill(server, inside.offset(-2, 0, -2), inside.offset(2, 2, 2), "air");
		placeDoor(ctx, server, inside.south(3), "oak_door", "facing=south");
		teleport(ctx, server, inside.getX(), inside.getY(), inside.getZ());
		carry(ctx, server, 0, List.of("iron_axe", "iron_pickaxe"));
		check("ERR NOT_MINED | could not mine any oak_log: no place to walk to was found from which you see and reach it" + NO_WAY + text(inside) + BESIDE_TREE,
			mine(ctx, mcp, TRUNK), "a tree outside of a closed house");
		String answer = mine(ctx, mcp, ore);
		if (!answer.startsWith("ERR NOT_MINED | could not mine any iron_ore: no way to ") || !answer.endsWith(BESIDE_ORE)) throw new AssertionError("mine ore outside of a closed house: " + answer);
		BlockPos beside = TRUNK.north();
		GotoDriver.check("OK pos=" + text(beside), mcp.call(ctx, "goto", target(beside)), "out of the house");
		checkAll(mine(ctx, mcp, TRUNK), "oak_log", 4, "oak_log", "from beside the tree");
	}

	/** The player gets to right below it, where {@code goto} leads as well. */
	private static void tellsThatALogIsTooHigh(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		// One higher than the player reaches from a pillar, and out of what the other scenes clear.
		BlockPos log = TRUNK.above(10);
		placeAsGenerated(ctx, server, log, "oak_log");
		placeAsGenerated(ctx, server, log.above(), GROWN);
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_axe", "dirt 3"));
		String tooHigh = "ERR NOT_MINED | could not mine any oak_log: no place to walk to was found from which you see and reach it, also not on a pillar of 3 blocks; you are at "
			+ text(new BlockPos(0, FEET, 0)) + PICK_ANOTHER;
		check(tooHigh, mine(ctx, mcp, log), "a log high up");
		// Steps lead up to a place that is nearer to the log in a straight line than the ground below it.
		for (int step = 0; step < 5; step++) fill(server, log.atY(FEET).offset(3 + step, 0, 0), log.atY(FEET).offset(7, step, 0), "stone");
		check(tooHigh, mine(ctx, mcp, log), "a log high up with higher ground some blocks aside");
		fill(server, log.atY(FEET).offset(3, 0, 0), log.atY(FEET).offset(7, 4, 0), "air");
		fill(server, log, log.above(), "air");
	}

	/** The doorway stands open, so that {@code goto} would lead out of it. */
	private static void doesNotBeginInADoorway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		placeAsGenerated(ctx, server, ORE, "iron_ore");
		placeDoor(ctx, server, new BlockPos(0, FEET, 0), "oak_door", "facing=south,open=true");
		carry(ctx, server, 0, List.of("stone_pickaxe"));
		check("ERR NO_PATH | you are in a doorway, and mine leads around doors | hint=call goto to a place in front of the door or behind it first, then"
			+ " call it again", mine(ctx, mcp, ORE), "from a doorway");
		expectOnServer(server, ORE, "iron_ore", "from a doorway");
	}

	/** On the way to the ore something pushes the player into it. */
	private static void doesNotGoOnInADoorway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		BlockPos ore = ORE.east(SIDE - 1);
		placeAsGenerated(ctx, server, ore, "iron_ore");
		BlockPos doorway = new BlockPos(0, FEET, -4);
		placeDoor(ctx, server, doorway, "oak_door", "facing=south,open=true");
		carry(ctx, server, 0, List.of("stone_pickaxe"));
		var mining = mcp.send("mine", args(ore, 1));
		ctx.waitFor(mc -> mc.player.getX() > 1);
		teleport(ctx, server, doorway.getX(), doorway.getY(), doorway.getZ());
		check("ERR NOT_MINED | could not mine any iron_ore: you are in a doorway, and mine leads around doors; you are at " + text(doorway)
			+ " | hint=call mine again; when that fails too, pick another block", mcp.await(ctx, "mine", mining), "after a push into a doorway");
		expectOnServer(server, ore, "iron_ore", "after a push into a doorway");
	}

	/** Something pushes the player into a pool while they fell a tree: they swim ashore and go on. */
	private static void goesOnAfterAPushIntoWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		checkAll(mineUntilPushedIntoAPool(ctx, server, mcp, Y), "oak_log", 4, "oak_log", "after a push into water");
		checkCount(server, Blocks.OAK_LOG, 0, "logs after a push into water");
	}

	/** The edge of this pool is too high to get out of it. */
	private static void saysThatThereIsNoShore(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String answer = mineUntilPushedIntoAPool(ctx, server, mcp, Y - 1);
		String expected = "ERR NO_PATH \\| you are in water, and no shore was found that you can swim to; mined [0-3] of 4 oak_log so far \\| hint=.*";
		if (!answer.matches(expected)) throw new AssertionError("mine in a pool without a shore: expected <" + expected + "> but was <" + answer + ">");
	}

	/** @param surface the height of the highest blocks of water in the pool; the rock around it is as high as {@link BlockScene#Y} */
	private static String mineUntilPushedIntoAPool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int surface) {
		rock(server);
		BlockPos bottom = new BlockPos(-5, Y - 3, 0);
		fill(server, bottom, new BlockPos(-3, Y, 2), "air");
		fill(server, bottom, new BlockPos(-3, surface, 2), "water");
		tree(ctx, server, 4, 1);
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_axe"));
		var mining = mcp.send("mine", args(TRUNK, 1));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		server.runCommand("tp @a -3.5 " + (surface - 1) + " 1.5");
		return mcp.await(ctx, "mine", mining);
	}

	private static void keepsOreForABetterPickaxe(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		placeAsGenerated(ctx, server, ORE, "iron_ore");
		carry(ctx, server, 0, List.of("wooden_pickaxe"));
		check("ERR NO_ITEM | with what you carry, iron_ore would break and drop nothing; you need a stone_pickaxe or a better one"
			+ " | hint=craft one first, then call mine again", mine(ctx, mcp, ORE), "with a wooden pickaxe");
		ctx.waitTicks(SETTLE_TICKS);
		expectOnServer(server, ORE, "iron_ore", "with a wooden pickaxe");
		expectCarried(ctx, server, "wooden_pickaxe 1", "with a wooden pickaxe");
	}

	/** Three blocks side by side, the last of which has lava behind it. */
	private static void leavesOreBesideLava(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		for (int x = 0; x <= 2; x++) placeAsGenerated(ctx, server, ORE.east(x), "iron_ore");
		BlockPos kept = ORE.east(2);
		placeAsGenerated(ctx, server, kept.south(), "lava");
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		String answer = mine(ctx, mcp, ORE);
		String start = "OK mined=iron_ore n=2 left=1 pos=";
		String left = "\nleft\n- iron_ore pos=" + text(kept) + " why=\"there is lava in or beside it, which would flow out\"";
		if (!answer.startsWith(start) || !answer.endsWith(left)) throw new AssertionError("beside lava: expected <" + start + "..." + left + "> but was <" + answer + ">");
		checkHas(server, "raw_iron", 2, "beside lava");
		ctx.waitTicks(SETTLE_TICKS);
		expectOnServer(server, kept, "iron_ore", "beside lava");
		checkCount(server, Blocks.LAVA, 1, "lava should not flow");
	}

	/** The lava is two blocks above the ore, so nobody may dig their way into the place of the ore itself. */
	private static void minesOreWithLavaAboveItsPlace(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		fill(server, new BlockPos(-SIDE, FEET, WALL), new BlockPos(SIDE, Y + ABOVE, SOUTH), "stone");
		BlockPos ore = ORE.south(6);
		placeAsGenerated(ctx, server, ore, "iron_ore");
		placeAsGenerated(ctx, server, ore.above(2), "lava");
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkAll(mine(ctx, mcp, ore), "iron_ore", 1, "raw_iron", "with lava above its place");
		ctx.waitTicks(SETTLE_TICKS);
		checkCount(server, Blocks.LAVA, 1, "the lava should not flow");
	}

	private static void leavesOreAboveLava(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		BlockPos ore = new BlockPos(0, FEET + 2, WALL - 1);
		BlockPos lava = new BlockPos(0, Y, WALL - 1);
		placeAsGenerated(ctx, server, ore, "nether_quartz_ore");
		placeAsGenerated(ctx, server, lava, "lava");
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		check("ERR NOT_MINED | could not mine any nether_quartz_ore: the quartz from it would fall into lava at " + text(lava) + "; you are at " + text(new BlockPos(0, FEET, 0))
			+ PICK_ANOTHER, mine(ctx, mcp, ore), "above lava");
		expectOnServer(server, ore, "nether_quartz_ore", "above lava");
	}

	/** Sixteen logs by hand take 48 seconds without the walking. */
	private static void goesOnInASecondCall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int height = 4;
		tree(ctx, server, height, 2);
		teleport(ctx, server, 0, FEET, 3);
		carry(ctx, server, 0, List.of());
		String first = mine(ctx, mcp, TRUNK, 4 * height);
		if (!first.contains(" stopped=time_up ")) throw new AssertionError("many logs by hand should take two calls, but the first said <" + first + ">");
		int gone = 4 * height - RockScene.count(server, Blocks.OAK_LOG);
		if (!first.startsWith("OK mined=oak_log n=" + gone + " left=" + (4 * height - gone) + " ")) throw new AssertionError(gone + " logs are gone, but the reply was <" + first + ">");
		checkAll(mine(ctx, mcp, left(first), 4 * height - gone), "oak_log", 4 * height - gone, "oak_log", "the rest of a tree");
		checkCount(server, Blocks.OAK_LOG, 0, "logs after the second call");
		checkHas(server, "oak_log", 4 * height, "in two calls");
	}

	/** So deep in the rock that a player who digs slowly does not get there in one call. The second one begins where the first one has ended. */
	private static void goesOnWhenTheTimeIsUpOnTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos ore = new BlockPos(0, Y - 6, SOUTH - 1);
		placeAsGenerated(ctx, server, ore, "coal_ore");
		teleport(ctx, server, 0, FEET, -SIDE + 1);
		carry(ctx, server, 0, List.of("wooden_pickaxe"));
		server.runCommand("effect give @a mining_fatigue infinite 0");
		ctx.waitFor(mc -> mc.player.hasEffect(MobEffects.MINING_FATIGUE));
		String first = mine(ctx, mcp, ore);
		server.runCommand("effect clear @a mining_fatigue");
		ctx.waitFor(mc -> !mc.player.hasEffect(MobEffects.MINING_FATIGUE));
		BlockPos here = ctx.computeOnClient(mc -> mc.player.blockPosition());
		check("ERR NOT_MINED | could not mine any coal_ore: the time for one call is over; you are at " + text(here) + ", and the nearest coal_ore is "
			+ Math.round(Math.sqrt(here.distSqr(ore))) + " blocks away at " + text(ore)
			+ " | hint=call mine again with the same x, y, z and count; it goes on from where you are now", first, "far away");
		if (here.getY() == FEET) throw new AssertionError("the player should be on the way down, but is at " + text(here));
		checkAll(mine(ctx, mcp, ore), "coal_ore", 1, "coal", "in the second call");
	}

	/** As when the player builds a cabin where the tree stood. */
	private static void forgetsATreeThatIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int height = 4;
		tree(ctx, server, height, 1);
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_axe"));
		checkAll(mine(ctx, mcp, TRUNK), "oak_log", height, "oak_log", "a tree before a cabin");
		rock(server);
		fill(server, TRUNK, TRUNK.above(height - 1), "oak_log");
		ctx.waitFor(mc -> mc.level.getBlockState(TRUNK.above(height - 1)).is(Blocks.OAK_LOG));
		teleport(ctx, server, 0, FEET, 0);
		check(NO_TREE, mine(ctx, mcp, TRUNK), "at logs in the place of a tree");
		checkCount(server, Blocks.OAK_LOG, height, "logs in the place of a tree");
	}

	/** With room for two more of what the ore drops, and then for none. */
	private static void stopsWhenTheInventoryIsFull(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		for (int x = -1; x <= 2; x++) placeAsGenerated(ctx, server, ORE.east(x), "iron_ore");
		List<String> items = new ArrayList<>(List.of("iron_pickaxe", "raw_iron 62"));
		// As many as there are slots besides these two.
		items.addAll(Collections.nCopies(34, "stick 64"));
		carry(ctx, server, 0, items);
		String answer = mine(ctx, mcp, ORE);
		if (!answer.startsWith("OK mined=iron_ore n=2 left=2 stopped=inventory_full ")) throw new AssertionError("with room for two: " + answer);
		checkHas(server, "raw_iron", 64, "with room for two");
		check("ERR NOT_MINED | there is no room for raw_iron in the inventory | hint=make room with drop, then call it again",
			mine(ctx, mcp, left(answer)), "with a full inventory");
		checkCount(server, Blocks.IRON_ORE, 2, "ore with a full inventory");
	}

	private static void needsNoRoomInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		for (int x = 0; x <= 1; x++) placeAsGenerated(ctx, server, ORE.east(x), "iron_ore");
		carry(ctx, server, 0, Collections.nCopies(36, "stick 64"));
		gameMode(ctx, server, GameType.CREATIVE);
		String answer = mine(ctx, mcp, ORE);
		if (!answer.startsWith("OK mined=iron_ore n=2 ") || answer.contains("left=")) throw new AssertionError("with a full inventory in creative mode: " + answer);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/** Vanilla: a stone pickaxe lasts for 131 blocks. */
	private static void stopsWhenTheToolIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		for (int x = 0; x <= 2; x++) placeAsGenerated(ctx, server, ORE.east(x), "iron_ore");
		carry(ctx, server, 0, List.of("stone_pickaxe[damage=129]", "wooden_pickaxe"));
		String answer = mine(ctx, mcp, ORE, 3);
		if (!answer.startsWith("OK mined=iron_ore n=2 left=1 stopped=no_tool ") || answer.contains(" slow=")) throw new AssertionError("with a pickaxe for two blocks: " + answer);
		checkCount(server, Blocks.IRON_ORE, 1, "ore without a stone pickaxe");
	}

	/** Vanilla: a diamond pickaxe lasts for 1561 blocks. */
	private static void keepsAGoodToolFromBreaking(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		placeAsGenerated(ctx, server, ORE, "iron_ore");
		carry(ctx, server, 0, List.of("diamond_pickaxe[damage=1551]"));
		check("ERR NO_ITEM | the only tool you carry with which iron_ore drops anything is about to break, and one that is enchanted or made of diamond or"
			+ " netherite keeps its last 10 uses for a repair | hint=repair it with anvil, or craft another one, then call mine again", mine(ctx, mcp, ORE), "with a worn diamond pickaxe");
		expectOnServer(server, ORE, "iron_ore", "with a worn diamond pickaxe");
	}

	/** A wall of logs with leaves that a player has placed on it, and a stone. */
	private static void leavesAloneWhatIsNoVeinOrTree(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		fill(server, TRUNK.west(2), TRUNK.offset(2, 2, 0), "oak_log");
		placeAsGenerated(ctx, server, TRUNK.above(3), "oak_leaves[persistent=true]");
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_axe"));
		check(NO_TREE, mine(ctx, mcp, TRUNK), "at a wall of logs");
		checkCount(server, Blocks.OAK_LOG, 15, "logs of a building");
		BlockPos stone = new BlockPos(0, Y, 2);
		check("ERR NOT_ALLOWED | with x, y and z, mine takes only ores and the logs of trees, not stone at " + text(stone) + " | hint=to gather ground or rock such as stone, call mine with block and count; to break this one block, call break_block;"
			+ " to find ores and logs, call find_blocks", mine(ctx, mcp, stone), "at a stone");
	}

	/** A cabin of logs with a floor of planks, whose corner touches the trunk of a tree only at an edge. Leaves of the tree grow on the cabin as well. */
	private static void leavesAHouseThatTouchesATree(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int height = 5;
		tree(ctx, server, height, 1);
		BlockPos corner = TRUNK.offset(1, 0, 1);
		fill(server, corner, corner.offset(4, 2, 4), "oak_log");
		fill(server, corner.offset(1, 0, 1), corner.offset(3, 2, 3), "air");
		BlockPos floor = corner.offset(1, 0, 1);
		fill(server, floor, floor.offset(2, 0, 2), "oak_planks");
		ctx.waitFor(mc -> mc.level.getBlockState(floor.offset(2, 0, 2)).is(Blocks.OAK_PLANKS));
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_axe"));
		int logs = RockScene.count(server, Blocks.OAK_LOG);
		for (BlockPos log : List.of(TRUNK, corner.offset(4, 0, 0))) {
			String answer = mine(ctx, mcp, log);
			if (!answer.matches("ERR NOT_ALLOWED \\| oak_planks at \\S+ touches this oak_log or a log connected with it, so it may be a part of a building \\| hint=to get wood, call mine at another"
				+ " tree, which touches nothing that may be built; to take this one all the same, call break_block")) throw new AssertionError("mine a tree that touches a cabin: " + answer);
		}
		checkCount(server, Blocks.OAK_LOG, logs, "logs of a tree and a cabin");
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server);
		placeAsGenerated(ctx, server, ORE, "iron_ore");
		placeAsGenerated(ctx, server, ORE.east(), "iron_ore");
		carry(ctx, server, 0, List.of("stone_pickaxe"));
		var mining = mcp.send("mine", args(ORE, 1));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while mining iron_ore at " + text(ORE) + "; mined 0 of 2 iron_ore so far | hint="
			+ "call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "mine", mining), "when paused");
		checkKeyboard(ctx, "after pausing");
		ctx.waitTicks(SETTLE_TICKS);
		checkCount(server, Blocks.IRON_ORE, 2, "a paused AI should leave the ore");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** The rock with a wall of stone on it, as high as anything there is, and the player in front of it. */
	private static void wall(ClientGameTestContext ctx, TestServerContext server) {
		rock(server);
		fill(server, new BlockPos(-SIDE, FEET, WALL), new BlockPos(SIDE, Y + ABOVE, WALL + 4), "stone");
		ctx.waitFor(mc -> mc.level.getBlockState(ORE).is(Blocks.STONE));
		teleport(ctx, server, 0, FEET, 0);
	}

	/**
	 * The rock with the player on a ledge of it, and a log that they reach only from the lower part to the south.
	 *
	 * @param upper what the ledge is made of
	 * @param top   how high that is
	 * @param down  how many blocks lower that part is
	 * @param lower what it is made of
	 */
	private static BlockPos logBelowALedge(ClientGameTestContext ctx, TestServerContext server, String upper, double top, int down, String lower) {
		rock(server);
		int floor = Y - down;
		fill(server, new BlockPos(-SIDE, Y, -SIDE), new BlockPos(SIDE, Y, 0), upper);
		fill(server, new BlockPos(-SIDE, floor, 1), new BlockPos(SIDE, floor, SOUTH), lower);
		fill(server, new BlockPos(-SIDE, floor + 1, 1), new BlockPos(SIDE, Y, SOUTH), "air");
		BlockPos log = new BlockPos(0, floor + 1, 7);
		placeAsGenerated(ctx, server, log, "oak_log");
		placeAsGenerated(ctx, server, log.above(), GROWN);
		standAt(ctx, server, 0.5, Y + top, 0.5);
		carry(ctx, server, 0, List.of("iron_axe"));
		return log;
	}

	/** A trunk so high and so wide, in a crown that begins two blocks above the ground and reaches above it. */
	private static void tree(ClientGameTestContext ctx, TestServerContext server, int height, int width) {
		fill(server, TRUNK.offset(-2, 2, -2), TRUNK.offset(width + 1, height, width + 1), GROWN);
		fill(server, TRUNK, TRUNK.offset(width - 1, height - 1, width - 1), "oak_log");
		ctx.waitFor(mc -> mc.level.getBlockState(TRUNK.above(height - 1)).is(Blocks.OAK_LOG));
	}

	private static long time(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> mc.level.getGameTime());
	}

	/** Asks for one block, so that with the right tool all the others come from rounding that up. */
	private static String mine(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos) {
		return mine(ctx, mcp, pos, 1);
	}

	private static String mine(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos, int count) {
		return mcp.call(ctx, "mine", args(pos, count));
	}

	private static JsonObject args(BlockPos pos, int count) {
		JsonObject args = target(pos);
		args.addProperty("count", count);
		return args;
	}

	/** The first block that the reply says is left. */
	private static BlockPos left(String answer) {
		Matcher left = LEFT.matcher(answer);
		if (!left.find()) throw new AssertionError("something should be left, but the reply was <" + answer + ">");
		return new BlockPos(Integer.parseInt(left.group(1)), Integer.parseInt(left.group(2)), Integer.parseInt(left.group(3)));
	}

	/** Where the player ends, and what else has come along, depends on the way. */
	private static void checkAll(String answer, String mined, int n, String drop, String when) {
		String start = "OK mined=" + mined + " n=" + n + " pos=";
		if (!answer.startsWith(start) || !(answer + "\n").contains("\n- " + drop + " n=" + n + "\n") || answer.contains("\ndrops")) {
			throw new AssertionError("mine " + when + ": expected <" + start + "...> with " + drop + " n=" + n + " and nothing left lying but was <" + answer + ">");
		}
	}

	private static void checkHas(TestServerContext server, String item, int expected, String when) {
		int has = server.computeOnServer(s -> count(BlockScene.player(s), item));
		if (has != expected) throw new AssertionError(when + ": the player should have " + expected + " " + item + " but has " + has);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("mine " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
