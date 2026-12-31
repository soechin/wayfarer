package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ComposterBlock;
import wayfarer.client.PauseControls;
import wayfarer.client.world.BlockChanges;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.UseDriver.check;
import static wayfarer.gametest.UseDriver.target;
import static wayfarer.gametest.UseDriver.use;

/** {@code use} with what makes another block of one in a real world: hoes, axes, shovels, honeycomb and shears. And with a composter. */
public class UseToolsGameTest implements FabricClientGameTest {
	/** A block of the floor, with nothing on it. */
	private static final BlockPos GROUND = FLOOR.below();
	private static final String GROUND_TEXT = text(GROUND);
	private static final String FLOOR_TEXT = text(FLOOR);
	/** How often a pie was used before a pause, and whether there was one more on its way. */
	private static final Pattern PAUSED = Pattern.compile("ERR PAUSED \\| the user paused you while using pumpkin_pie at " + FLOOR_TEXT
		+ ", after ([1-4]) uses?( and one more that the server had not confirmed yet)? \\| .*");
	private static final String HOE = " | hint=use it on another block: a hoe makes farmland of dirt, grass_block and dirt_path, and dirt of coarse_dirt and"
		+ " rooted_dirt";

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
			carry(ctx, server, 0, List.of("stick", "stone_hoe", "iron_axe", "wooden_shovel", "honeycomb 2"));
			// With it, vanilla does nothing to a block unless the player sneaks.
			server.runCommand("item replace entity @a weapon.offhand with shield");
			ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
			turnsTheGround(ctx, server, mcp);
			leavesTheGround(ctx, server, mcp);
			changesWhatStandsThere(ctx, server, mcp);
			carvesAPumpkin(ctx, server, mcp);
			picksUpWhatElseDrops(ctx, server, mcp);
			putsOutACampfire(ctx, server, mcp);
			fillsAComposter(ctx, server, mcp);
			fillsAComposterInOneCall(ctx, server, mcp);
			goesOnWhileItDoesSomething(ctx, server, mcp);
		}
	}

	private static void turnsTheGround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		turns(ctx, server, mcp, "stone_hoe", "dirt", "farmland[moisture=0]");
		turns(ctx, server, mcp, "stone_hoe", "coarse_dirt", "dirt");
		turns(ctx, server, mcp, "wooden_shovel", "grass_block", "dirt_path");
		int worn = server.computeOnServer(s -> BlockScene.player(s).getInventory().getItem(1).getDamageValue());
		if (worn != 2) throw new AssertionError("the hoe should have been used twice, but was " + worn + " times");
	}

	private static void turns(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool, String ground, String into) {
		place(ctx, server, GROUND, ground);
		check("OK used=" + tool + " pos=" + GROUND_TEXT + " now=" + into, use(ctx, mcp, tool, GROUND), "on " + ground);
		expectOnServer(server, GROUND, BlockScene.withoutDetails(into), "after " + tool + " on " + ground);
	}

	private static void leavesTheGround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, GROUND, "stone");
		check("ERR NOT_ALLOWED | stone_hoe does nothing to stone at " + GROUND_TEXT + HOE, use(ctx, mcp, "stone_hoe", GROUND), "on stone");
		place(ctx, server, GROUND, "dirt");
		place(ctx, server, FLOOR, "short_grass");
		check("ERR NOT_ALLOWED | stone_hoe does nothing to dirt at " + GROUND_TEXT + " with short_grass at " + FLOOR_TEXT + " on it"
			+ " | hint=break that first, or pick another block", use(ctx, mcp, "stone_hoe", GROUND), "under grass");
		BlockScene.placeAsGenerated(ctx, server, FLOOR, "water");
		check("ERR NOT_ALLOWED | wooden_shovel does nothing to dirt at " + GROUND_TEXT + " with water at " + FLOOR_TEXT + " on it"
			+ " | hint=pick another block", use(ctx, mcp, "wooden_shovel", GROUND), "under water");
		clear(ctx, server);
		BlockPos overhead = new BlockPos(0, FEET + 2, 0);
		place(ctx, server, overhead, "dirt");
		// It does nothing to the bottom of dirt.
		expectWalked(ctx, server, "OK used=stone_hoe pos=" + text(overhead) + " now=farmland", use(ctx, mcp, "stone_hoe", overhead), "from below");
		place(ctx, server, overhead, "oak_log");
		check("OK used=iron_axe pos=" + text(overhead) + " now=stripped_oak_log[axis=y]", use(ctx, mcp, "iron_axe", overhead), "from below");
		clear(ctx, server);
	}

	private static void changesWhatStandsThere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String copper = "OK used=iron_axe pos=" + FLOOR_TEXT + " now=";
		place(ctx, server, FLOOR, "oak_log[axis=x]");
		check(copper + "stripped_oak_log[axis=x]", use(ctx, mcp, "iron_axe", FLOOR), "on a log");
		place(ctx, server, FLOOR, "waxed_exposed_copper");
		check(copper + "exposed_copper", use(ctx, mcp, "iron_axe", FLOOR), "on wax");
		check(copper + "copper_block", use(ctx, mcp, "iron_axe", FLOOR), "on rust");
		check("ERR NOT_ALLOWED | iron_axe does nothing to copper_block at " + FLOOR_TEXT
			+ " | hint=use it on another block: an axe strips logs and wood, and takes wax or one step of rust off copper",
			use(ctx, mcp, "iron_axe", FLOOR), "on clean copper");
		check("OK used=honeycomb pos=" + FLOOR_TEXT + " now=waxed_copper_block left=1", use(ctx, mcp, "honeycomb", FLOOR), "on copper");
		check("ERR NOT_ALLOWED | honeycomb does nothing to waxed_copper_block at " + FLOOR_TEXT + " | hint=use it on another block: honeycomb waxes copper that has"
			+ " no wax yet",
			use(ctx, mcp, "honeycomb", FLOOR), "on wax");
		expectOnServer(server, FLOOR, "waxed_copper_block", "after wax");
		expectCarried(ctx, server, "honeycomb 1, iron_axe 1, stick 1, stone_hoe 1, wooden_shovel 1", "in the end");
		clear(ctx, server);
	}

	/** Vanilla does so only for a player who does not sneak. The one here did right before. */
	private static void carvesAPumpkin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "shears", "wooden_shovel"));
		place(ctx, server, FLOOR, "pumpkin");
		check("OK used=shears pos=" + FLOOR_TEXT + " now=carved_pumpkin[facing=north]\ngot\n- pumpkin_seeds n=4", use(ctx, mcp, "shears", FLOOR), "on a pumpkin");
		expectOnServer(server, FLOOR, "carved_pumpkin", "after shears");
		check("ERR NOT_ALLOWED | shears does nothing to carved_pumpkin at " + FLOOR_TEXT + " | hint=use it on something else: shears carve a pumpkin, take the wool"
			+ " of a sheep, and take honeycomb out of a full beehive or bee_nest",
			use(ctx, mcp, "shears", FLOOR), "on a carved pumpkin");
		clear(ctx, server);
	}

	/** The flower stands on dirt, because it comes off stone. */
	private static void picksUpWhatElseDrops(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "stone_hoe", "bone_meal 2"));
		place(ctx, server, FLOOR, "rooted_dirt");
		check("OK used=stone_hoe pos=" + FLOOR_TEXT + " now=dirt\ngot\n- hanging_roots n=1", use(ctx, mcp, "stone_hoe", FLOOR), "on rooted dirt");
		place(ctx, server, FRONT, "sunflower[half=lower]");
		place(ctx, server, FRONT.above(), "sunflower[half=upper]");
		check("OK used=bone_meal pos=" + text(FRONT) + " now=sunflower[half=lower] changed=false left=1\ngot\n- sunflower n=1", use(ctx, mcp, "bone_meal", FRONT), "on a sunflower");
		clear(ctx, server);
		carry(ctx, server, 0, List.of("stick", "shears", "wooden_shovel"));
	}

	private static void putsOutACampfire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "campfire");
		check("OK used=wooden_shovel pos=" + FLOOR_TEXT + " now=campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]", use(ctx, mcp, "wooden_shovel", FLOOR),
			"on a campfire");
		check("ERR NOT_ALLOWED | wooden_shovel does nothing to campfire at " + FLOOR_TEXT
			+ " | hint=use it on another block: a shovel makes dirt_path of grass_block, dirt, coarse_dirt, rooted_dirt, podzol and mycelium, and puts out a campfire"
			+ " that burns",
			use(ctx, mcp, "wooden_shovel", FLOOR), "on a campfire that does not burn");
		clear(ctx, server);
	}

	/** Vanilla: the first plant always fills it by one, and so does each pie. Whether seeds do is up to chance, but the reply has to fit. */
	private static void fillsAComposter(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "wheat_seeds 3", "pumpkin_pie 2"));
		place(ctx, server, FLOOR, "composter");
		check("ERR NOT_ALLOWED | stick does nothing to composter at " + FLOOR_TEXT + " | hint=use a plant on it, such as wheat_seeds, a sapling or leaves; once it"
			+ " is full (level=8), any item gets the bone meal out", use(ctx, mcp, "stick", FLOOR), "with a stick on an empty composter");
		String seeds = "OK used=wheat_seeds pos=" + FLOOR_TEXT + " now=composter[level=";
		check(seeds + "1] left=2", use(ctx, mcp, "wheat_seeds", FLOOR), "on an empty composter");
		String reply = use(ctx, mcp, "wheat_seeds", FLOOR);
		int level = server.computeOnServer(s -> s.overworld().getBlockState(FLOOR).getValue(ComposterBlock.LEVEL));
		check(seeds + level + (level == 1 ? "] changed=false left=1 hint=\"by chance it did not get any fuller: use another plant on it\"" : "] left=1"), reply, "with seeds on a composter");
		expectCarried(ctx, server, "pumpkin_pie 2, stick 1, wheat_seeds 1", "after seeds");

		place(ctx, server, FLOOR, "air");
		place(ctx, server, FLOOR, "composter[level=5]");
		String pie = "OK used=pumpkin_pie pos=" + FLOOR_TEXT + " now=composter[level=";
		check(pie + "6] left=1", use(ctx, mcp, "pumpkin_pie", FLOOR), "on a composter");
		check(pie + "7] left=0", use(ctx, mcp, "pumpkin_pie", FLOOR), "on a composter that is nearly full");
		// It is full only a second later.
		check("OK used=stick pos=" + FLOOR_TEXT + " now=composter[level=0]\ngot\n- bone_meal n=1", use(ctx, mcp, "stick", FLOOR), "on a full composter");
		clear(ctx, server);
	}

	private static void fillsAComposterInOneCall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "pumpkin_pie 12"));
		place(ctx, server, FLOOR, "composter");
		String pies = "OK used=pumpkin_pie n=";
		check(pies + "2 pos=" + FLOOR_TEXT + " now=composter[level=2] left=10", use(ctx, mcp, "pumpkin_pie", FLOOR, 2), "twice");
		check(pies + "5 pos=" + FLOOR_TEXT + " now=composter[level=7] left=5", use(ctx, mcp, "pumpkin_pie", FLOOR, 64), "until it is full");
		check("OK used=pumpkin_pie pos=" + FLOOR_TEXT + " now=composter[level=0]\ngot\n- bone_meal n=1", use(ctx, mcp, "pumpkin_pie", FLOOR, 64),
			"on a full composter, though several times");

		// Once while a click is on its way to the server, and once when the last one has just been answered.
		pausesWhileFilling(ctx, server, mcp, 0);
		pausesWhileFilling(ctx, server, mcp, 1);
		carry(ctx, server, 0, List.of("pumpkin_pie 2"));
		place(ctx, server, FLOOR, "air");
		place(ctx, server, FLOOR, "composter");
		check("ERR INVALID_ARGUMENT | count must be from 1 to 64", use(ctx, mcp, "pumpkin_pie", FLOOR, 0), "never");
		check(pies + "2 pos=" + FLOOR_TEXT + " now=composter[level=2] left=0", use(ctx, mcp, "pumpkin_pie", FLOOR, 5), "until none is left");
		clear(ctx, server);
	}

	/**
	 * The error has to account for each pie that the server has used up.
	 *
	 * @param later how many ticks to wait between two uses before the pause
	 */
	private static void pausesWhileFilling(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int later) {
		carry(ctx, server, 0, List.of("pumpkin_pie 5"));
		place(ctx, server, FLOOR, "air");
		place(ctx, server, FLOOR, "composter");
		var using = mcp.send("use", target("pumpkin_pie", FLOOR, 5));
		ctx.waitFor(mc -> mc.level.getBlockState(FLOOR).getValue(ComposterBlock.LEVEL) == 2);
		ctx.waitTicks(later);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "use", using);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		Matcher told = PAUSED.matcher(paused);
		if (!told.matches()) throw new AssertionError("a pause should tell how often it was used, but the reply was " + paused);
		ctx.waitFor(mc -> ((BlockChanges) mc.level).wayfarer$acknowledged() == ((BlockChanges) mc.level).wayfarer$lastSent());
		int used = 5 - server.computeOnServer(s -> BlockScene.count(BlockScene.player(s), "pumpkin_pie"));
		if (used != Integer.parseInt(told.group(1)) + (told.group(2) == null ? 0 : 1)) {
			throw new AssertionError("the server has used up " + used + ", but the reply was " + paused);
		}
	}

	private static void goesOnWhileItDoesSomething(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_axe", "bone_meal 12"));
		place(ctx, server, FLOOR, "waxed_oxidized_copper");
		check("OK used=iron_axe n=4 pos=" + FLOOR_TEXT + " now=copper_block", use(ctx, mcp, "iron_axe", FLOOR, 64), "until the copper is clean");
		clear(ctx, server);
		// With bone meal, wheat grows by 2 to 5 of its 7 steps.
		place(ctx, server, GROUND, "farmland");
		place(ctx, server, FLOOR, "wheat");
		String ripe = use(ctx, mcp, "bone_meal", FLOOR, 12);
		int used = 12 - ctx.computeOnClient(mc -> BlockScene.count(mc.player, "bone_meal"));
		check("OK used=bone_meal n=" + used + " pos=" + FLOOR_TEXT + " now=wheat[age=7] left=" + (12 - used), ripe, "until the wheat is ripe");
		if (used < 2 || used > 4) throw new AssertionError("it should take 2 to 4 bone meal, but took " + used);
		clear(ctx, server);
	}
}
