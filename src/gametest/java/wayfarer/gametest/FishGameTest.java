package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.PauseControls;
import wayfarer.client.mixin.FishingHookAccessor;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.fishing.FishProgress;
import wayfarer.gametest.mixin.BiteFate;

import java.net.http.HttpResponse;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.inTheInventory;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/**
 * fish casts into a pond, reels in what bites, and stops where it has to. The server has something bite soon, or never, and the test decides
 * what it is.
 */
public class FishGameTest implements FabricClientGameTest {
	private static final String ELSEWHERE = " | hint=go to another place on the shore, with nothing between you and the water, and call fish again";
	private static final String AGAIN = " | hint=call fish again; when that fails too, fish from another place on the shore";
	/** Longer than a call lasts. */
	private static final int NEVER = 2 * FishProgress.MAX_TICKS;
	/**
	 * Vanilla: at least 100 ticks pass until something comes, which takes 20 to 80 more until it bites. The bobber dips when it lands, and comes
	 * up again before this.
	 */
	private static final int SOON = 40;
	/** Vanilla: the uses of a new rod. */
	private static final int NEW = 64;
	/** The chest that the player looks at, beside the way to the water. */
	private static final BlockPos CHEST = new BlockPos(2, FEET, 0);

	/** The bobber that the test has seen to last, by its number. */
	private int seen = -1;
	/** Whether the server would have had treasure for the last bite. */
	private boolean treasure;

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
			saysWhatIsMissing(ctx, server, mcp);
			buildPond(ctx, server);
			catchesAsManyAsAskedFor(ctx, server, mcp);
			tellsWhereThereIsNoTreasure(ctx, server, mcp);
			castsPastFlowingWater(ctx, server, mcp);
			catchesFromABoat(ctx, server, mcp);
			reelsInWithARodAfterThePlayerTookSomethingElse(ctx, server, mcp);
			waitsForABiteThatChanceBrings(ctx, server, mcp);
			usesNoRodUntilItBreaks(ctx, server, mcp);
			repairsWhatIsWornMeanwhile(ctx, server, mcp);
			stopsWhenTheInventoryIsFull(ctx, server, mcp);
			tellsWhereACatchIs(ctx, server, mcp);
			saysWhenTheBobberIsAshore(ctx, server, mcp);
			saysWhenTheBobberCatchesAnAnimal(ctx, server, mcp);
			tellsWhatWasCaughtWhenPaused(ctx, server, mcp);
			tellsWhatIsOnItsWayWhenPaused(ctx, server, mcp);
			saysWhenThePlayerStopsIt(ctx, server, mcp);
			answersInTime(ctx, server, mcp);
		}
	}

	/** Without water around. */
	private void saysWhatIsMissing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick"));
		check("ERR NO_ITEM | you carry no fishing_rod | hint=craft one from 3 stick and 2 string", fish(ctx, mcp, null), "without a rod");
		check("ERR INVALID_ARGUMENT | count must be from 1 to 64", fish(ctx, mcp, 65), "for too many");
		carry(ctx, server, 0, List.of("fishing_rod"));
		check("ERR CANNOT_REACH | there is no still water with air above it within 12 blocks of you, at most as high as your eyes"
			+ " | hint=call find_blocks with water, then go to its shore with goto", fish(ctx, mcp, null), "without water");
		check("ERR INVALID_ARGUMENT | use does not work with fishing_rod, nor with anything else you carry | hint=call fish for it",
			UseDriver.use(ctx, mcp, "fishing_rod", CHEST), "with the tool for buckets and the like");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot fish in spectator mode | hint=ask the user to change that, then call it again", fish(ctx, mcp, null), "in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		expectCarried(ctx, server, "fishing_rod 1", "after refusing");
	}

	/** Four blocks in front of the player, three deep. */
	private static void buildPond(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -6 " + (Y - 3) + " 3 6 " + Y + " 14 stone");
		server.runCommand("fill -5 " + (Y - 2) + " 4 5 " + Y + " 13 water");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(5, Y, 13)).is(Blocks.WATER) && mc.level.getBlockState(new BlockPos(5, Y - 2, 13)).is(Blocks.WATER));
	}

	/** The rod is outside the hotbar, and the crosshair is on a chest. */
	private void catchesAsManyAsAskedFor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, CHEST, "chest");
		ctx.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(CHEST)));
		ctx.waitFor(mc -> mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(CHEST));
		carry(ctx, server, 0, Stream.concat(Collections.nCopies(9, "dirt").stream(), Stream.of("fishing_rod")).toList());
		holdMouse(ctx, false);
		NextLoot.set(new ItemStack(Items.COD), new ItemStack(Items.SALMON), new ItemStack(Items.COD));
		String reply = awaitBiting(ctx, server, mcp, send(mcp, 3));
		check("OK caught=3 uses=" + (NEW - 3) + "\n- cod n=2\n- salmon", reply, "for three");
		if (!treasure) throw new AssertionError("the server should have treasure in the middle of the pond");
		checkNoScreen(ctx, false, "after fishing");
		expectCarried(ctx, server, "cod 2, dirt 9, fishing_rod 1, salmon 1", "after fishing for three");
		expectNoLine(ctx, server, "after fishing for three");
		checkKeyboard(ctx, "after fishing");
		place(ctx, server, CHEST, "air");
	}

	/** The pond is only one block deep for a while. */
	private void tellsWhereThereIsNoTreasure(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -5 " + (Y - 2) + " 4 5 " + (Y - 1) + " 13 stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(5, Y - 1, 13)).is(Blocks.STONE));
		carry(ctx, server, 0, List.of("fishing_rod"));
		NextLoot.set(new ItemStack(Items.COD));
		check("OK caught=1 uses=" + (NEW - 1) + " treasure=false\n- cod", awaitBiting(ctx, server, mcp, send(mcp, null)), "in shallow water");
		if (treasure) throw new AssertionError("the server should have no treasure in shallow water");
	}

	/** The row of the shallow pond that is next to the player flows, and pulls a bobber from the next row to the bank, which holds back the catch. */
	private void castsPastFlowingWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -5 " + Y + " 4 5 " + Y + " 4 air");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-5, Y, 4, 5, Y, 4).map(mc.level::getFluidState)
			.allMatch(water -> water.is(Fluids.WATER) && !water.isSource()));
		carry(ctx, server, 0, List.of("fishing_rod"));
		NextLoot.set(new ItemStack(Items.COD));
		check("OK caught=1 uses=" + (NEW - 1) + " treasure=false\n- cod", awaitBiting(ctx, server, mcp, send(mcp, null)), "behind flowing water");
		buildPond(ctx, server);
	}

	/** Vanilla: a rider picks up what is near the boat, too, so they have the catch in the tick in which it comes. The client never sees it. */
	private void catchesFromABoat(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod"));
		server.runCommand("summon oak_boat 0.5 " + FEET + " 8.5");
		server.runCommand("ride @p mount @e[type=oak_boat,limit=1]");
		ctx.waitFor(mc -> mc.player.isPassenger());
		NextLoot.set(new ItemStack(Items.COD), new ItemStack(Items.INK_SAC, 10));
		check("OK caught=2 uses=" + (NEW - 2) + "\n- cod\n- ink_sac n=10", awaitBiting(ctx, server, mcp, send(mcp, 2)), "from a boat");
		expectCarried(ctx, server, "cod 1, fishing_rod 1, ink_sac 10", "from a boat");
		server.runCommand("ride @p dismount");
		server.runCommand("kill @e[type=oak_boat]");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	/** Vanilla: a rod in the off hand keeps the line out. What is in the other hand now must not be used. */
	private void reelsInWithARodAfterThePlayerTookSomethingElse(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod", "ender_pearl"));
		server.runCommand("item replace entity @a weapon.offhand with fishing_rod");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.FISHING_ROD));
		NextLoot.set(new ItemStack(Items.COD));
		var fishing = send(mcp, null);
		awaitFloating(ctx, server, mcp, fishing);
		ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
		check("OK caught=1 uses=" + (NEW - 1) + "\n- cod", awaitBiting(ctx, server, mcp, fishing), "with something else in hand");
		expectCarried(ctx, server, "cod 1, ender_pearl 1, fishing_rod 1", "with something else in hand");
	}

	/** Vanilla lets something bite after 34 seconds at most, and it holds on for a second or two. */
	private void waitsForABiteThatChanceBrings(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod"));
		NextLoot.set(new ItemStack(Items.INK_SAC, 10));
		check("OK caught=1 uses=" + (NEW - 1) + "\n- ink_sac n=10", fish(ctx, mcp, null), "for one that comes by chance");
		expectCarried(ctx, server, "fishing_rod 1, ink_sac 10", "after a bite by chance");
	}

	/** Vanilla: a catch gives 1 to 6 points right where the player stands, so the helmet has to be in the off hand before. */
	private void repairsWhatIsWornMeanwhile(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// The player waits a second for more experience after the last catch, and would take the helmet in the off hand at once.
		ctx.waitTicks(WaitLimits.SECOND + 3);
		carry(ctx, server, 0, List.of("fishing_rod", "stick", "diamond_helmet[enchantments={mending:1},damage=300]"));
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
		NextLoot.set(new ItemStack(Items.COD));
		var fishing = send(mcp, null);
		ctx.waitFor(mc -> mc.player.fishing != null && mc.player.fishing.isInWater());
		if (ctx.computeOnClient(mc -> !mc.player.getOffhandItem().is(Items.SHIELD))) throw new AssertionError("the player should have their shield until something bites");
		check("OK caught=1 uses=" + (NEW - 1) + "\n- cod", awaitBiting(ctx, server, mcp, fishing), "with a worn helmet in the inventory");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD) && mc.player.getInventory().getItem(2).is(Items.DIAMOND_HELMET));
		int damage = ctx.computeOnClient(mc -> mc.player.getInventory().getItem(2).getDamageValue());
		if (damage >= 300) throw new AssertionError("with a worn helmet in the inventory: the experience should repair it");
		// Until the server has put the shield back as well.
		ctx.waitTicks(2);
		server.runCommand("item replace entity @a weapon.offhand with air");
		ctx.waitFor(mc -> mc.player.getOffhandItem().isEmpty());
	}

	private void usesNoRodUntilItBreaks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod[damage=54,enchantments={lure:3}]", "fishing_rod[damage=58]"));
		NextLoot.set(new ItemStack(Items.COD));
		check("OK caught=1 uses=5 stopped=no_rod hint=\"repair it with anvil, or craft one from 3 stick and 2 string, then call fish again\"\n- cod\nevents\n- wearing_out item=fishing_rod uses=5 slot=main_hand hint=\"before uses= is 0, repair it with anvil or get another one\"", awaitBiting(ctx, server, mcp, send(mcp, 2)), "with worn rods");
		check("ERR NO_ITEM | the fishing_rod you carry is about to break, and one with enchantments keeps its last 10 uses for a repair"
			+ " | hint=repair it with anvil, or craft one from 3 stick and 2 string", fish(ctx, mcp, null), "with rods that are about to break");
		expectCarried(ctx, server, "cod 1, fishing_rod 2", "with rods that are about to break");
	}

	private void stopsWhenTheInventoryIsFull(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, Stream.concat(Stream.of("fishing_rod"), Collections.nCopies(34, "dirt").stream()).toList());
		NextLoot.set(new ItemStack(Items.LEATHER));
		check("OK caught=1 uses=" + (NEW - 1) + " stopped=inventory_full hint=\"make room with drop, then call it again\"\n- leather" + InventoryFullGameTest.FULL, awaitBiting(ctx, server, mcp, send(mcp, 2)), "with one empty slot");
		check("ERR NOT_CAUGHT | there is no room for a catch in the inventory | hint=make room with drop, then call it again", fish(ctx, mcp, null),
			"without an empty slot");
	}

	/** Once the line is out, a wall rises between the player and the water, which holds the catch up. */
	private void tellsWhereACatchIs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod"));
		var fishing = send(mcp, null);
		awaitFloating(ctx, server, mcp, fishing);
		wall(ctx, server, "glass");
		NextLoot.set(new ItemStack(Items.COD));
		String reply = awaitBiting(ctx, server, mcp, fishing);
		String lies = server.computeOnServer(s -> text(items(player(s).level().getEntitiesOfClass(ItemEntity.class, player(s).getBoundingBox().inflate(20)))));
		check("OK caught=1 uses=" + (NEW - 1) + "\n- cod pos=" + lies, reply, "when a wall holds up the catch");
		expectCarried(ctx, server, "fishing_rod 1", "when a wall holds up the catch");

		check("ERR CANNOT_REACH | you cannot fish well from here: the bobber may miss the water, the nearest of which is at 0," + Y + ",4, or its bank may hold"
			+ " back what you catch | hint=go right to the edge of the water, where its bank is lowest and nothing is in between, and call fish again;"
			+ " when that fails too, go to wider water", fish(ctx, mcp, null), "from behind a wall");
		wall(ctx, server, "air");
	}

	private static BlockPos items(List<ItemEntity> items) {
		if (items.size() != 1) throw new AssertionError("there should be one item, but there are " + items.size());
		return items.getFirst().blockPosition();
	}

	private static void wall(ClientGameTestContext ctx, TestServerContext server, String block) {
		server.runCommand("fill -6 " + FEET + " 2 6 " + (FEET + 9) + " 2 " + block);
		boolean air = block.equals("air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(6, FEET + 9, 2)) == air);
	}

	/** Once the bobber flies, the surface of the pond becomes glass. */
	private void saysWhenTheBobberIsAshore(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod"));
		var fishing = send(mcp, null);
		awaitLine(ctx, mcp, fishing);
		server.runCommand("fill -5 " + Y + " 4 5 " + Y + " 13 glass");
		while (!server.computeOnServer(s -> player(s).fishing.onGround())) ctx.waitTick();
		String lies = server.computeOnServer(s -> text(player(s).fishing.blockPosition()));
		check("ERR NOT_CAUGHT | the bobber landed at " + lies + " on glass and not in the water" + ELSEWHERE, mcp.await(ctx, "fish", fishing),
			"when the bobber lands on glass");
		expectNoLine(ctx, server, "when the bobber lands on glass");
		buildPond(ctx, server);
	}

	/** A cow appears right in front of the bobber. It hangs in the air and does not move. The rod is as worn as one that is used can be. */
	private void saysWhenTheBobberCatchesAnAnimal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod[damage=58]"));
		var fishing = send(mcp, null);
		awaitLine(ctx, mcp, fishing);
		BlockPos cow = server.computeOnServer(s -> BlockPos.containing(player(s).fishing.position().add(0, -1, 1.5)));
		server.runCommand("summon cow " + (cow.getX() + 0.5) + " " + cow.getY() + " " + (cow.getZ() + 0.5) + " {NoAI:1b,NoGravity:1b}");
		check("ERR NOT_CAUGHT | the bobber did not get into the water, but caught this at " + text(cow) + ": cow"
			+ " | hint=go to another place on the shore, away from it, and call fish again", withoutEvents(mcp.await(ctx, "fish", fishing)),
			"when a cow is in the way");
		expectCarried(ctx, server, "fishing_rod 1", "when a cow is in the way");
		expectNoLine(ctx, server, "when a cow is in the way");
		server.runCommand("kill @e[type=cow]");
		server.runCommand("kill @e[type=item]");
	}

	private void tellsWhatWasCaughtWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod"));
		NextLoot.set(new ItemStack(Items.COD), new ItemStack(Items.SALMON));
		var fishing = send(mcp, 2);
		while (server.computeOnServer(s -> BlockScene.count(player(s), "cod")) == 0) biteAndTick(ctx, server);
		awaitFloating(ctx, server, mcp, fishing);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while fishing; caught so far: cod | hint=call get_status until it no longer says paused=true, then go on",
			mcp.await(ctx, "fish", fishing), "when paused");
		checkKeyboard(ctx, "after pausing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();

		// The line is still out.
		int line = server.computeOnServer(s -> player(s).fishing.getId());
		fishing = send(mcp, null);
		ctx.waitTicks(5);
		if (server.computeOnServer(s -> player(s).fishing.getId()) != line) throw new AssertionError("the line that is out should be used");
		check("OK caught=1 uses=" + (NEW - 2) + "\n- salmon", awaitBiting(ctx, server, mcp, fishing), "after a pause");
		expectCarried(ctx, server, "cod 1, fishing_rod 1, salmon 1", "after a pause");
	}

	/** The catch is with the player some ticks after the answer. */
	private void tellsWhatIsOnItsWayWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod"));
		NextLoot.set(new ItemStack(Items.COD));
		var fishing = send(mcp, 2);
		while (!fishing.isDone() && ctx.computeOnClient(mc -> mc.level.getEntitiesOfClass(ItemEntity.class, mc.player.getBoundingBox().inflate(20)).isEmpty())) {
			biteAndTick(ctx, server);
		}
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while fishing; caught so far: cod coming=true | hint=call get_status until it no longer says paused=true, then go on",
			mcp.await(ctx, "fish", fishing), "when paused while a catch flies");
		ctx.waitFor(mc -> BlockScene.count(mc.player, "cod") == 1);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	private void saysWhenThePlayerStopsIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod", "stick"));
		var fishing = send(mcp, null);
		awaitFloating(ctx, server, mcp, fishing);
		ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
		check("ERR NOT_CAUGHT | the bobber is gone, such as because the user took something else in hand" + AGAIN, mcp.await(ctx, "fish", fishing),
			"when the player takes something else in hand");
		carry(ctx, server, 0, inTheInventory("fishing_rod"));
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		check("ERR NOT_CAUGHT | the user has a screen open" + AGAIN, fish(ctx, mcp, null), "with the rod in the inventory, which stays open");
		ctx.setScreen(() -> null);
		expectNoLine(ctx, server, "behind a screen that stays open");

		server.runCommand("tp @a 0.5 " + (Y - 1) + " 8.5");
		ctx.waitFor(mc -> mc.player.isUnderWater());
		check("ERR CANNOT_REACH | you can only fish while you stand on something or ride, with your head above water"
			+ " | hint=go to the shore with goto, and call fish again", fish(ctx, mcp, null), "under water");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	private void answersInTime(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("fishing_rod"));
		var fishing = send(mcp, null);
		awaitFloating(ctx, server, mcp, fishing);
		int ticks = 0;
		while (!fishing.isDone()) {
			ctx.waitTick();
			ticks++;
		}
		check("OK caught=0 uses=" + NEW + " stopped=time_up hint=\"call fish again to go on\"", mcp.await(ctx, "fish", fishing), "when nothing bites");
		if (ticks > FishProgress.MAX_TICKS) throw new AssertionError("the answer took " + ticks + " ticks");
		expectNoLine(ctx, server, "when nothing bites");
	}

	private static void expectNoLine(ClientGameTestContext ctx, TestServerContext server, String when) {
		ctx.waitTicks(2);
		if (server.computeOnServer(s -> player(s).fishing != null)) throw new AssertionError("fish " + when + ": the line should be in");
	}

	/** Waits for the bobber. */
	private static void awaitLine(ClientGameTestContext ctx, McpTestClient mcp, CompletableFuture<HttpResponse<String>> fishing) {
		ctx.waitFor(mc -> fishing.isDone() || mc.player.fishing != null);
		if (fishing.isDone()) throw new AssertionError("no line was seen: " + mcp.await(ctx, "fish", fishing));
	}

	/** Waits until the bobber is in the water, and sees to it that nothing ever bites. */
	private static void awaitFloating(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, CompletableFuture<HttpResponse<String>> fishing) {
		while (!server.computeOnServer(s -> player(s).fishing != null && player(s).fishing.isInWater())) {
			if (fishing.isDone()) throw new AssertionError("the bobber did not get into the water: " + mcp.await(ctx, "fish", fishing));
			ctx.waitTick();
		}
		server.runOnServer(s -> {
			FishingHook bobber = player(s).fishing;
			((BiteFate) bobber).wayfarer$setUntilHooked(0);
			((BiteFate) bobber).wayfarer$setUntilLured(NEVER);
		});
	}

	/** Waits for the answer while something bites soon after a bobber is in the water. */
	private String awaitBiting(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, CompletableFuture<HttpResponse<String>> fishing) {
		while (!fishing.isDone()) biteAndTick(ctx, server);
		return mcp.await(ctx, "fish", fishing);
	}

	private void biteAndTick(ClientGameTestContext ctx, TestServerContext server) {
		seen = server.computeOnServer(s -> {
			FishingHook bobber = player(s).fishing;
			if (bobber != null && ((FishingHookAccessor) bobber).wayfarer$biting()) treasure = bobber.isOpenWaterFishing();
			if (bobber == null || bobber.getId() == seen || !bobber.isInWater()) return seen;
			((BiteFate) bobber).wayfarer$setUntilLured(SOON);
			return bobber.getId();
		});
		ctx.waitTick();
	}

	private static String fish(ClientGameTestContext ctx, McpTestClient mcp, Integer count) {
		return mcp.await(ctx, "fish", send(mcp, count));
	}

	private static String withoutEvents(String reply) {
		return reply.split("\nevents\n")[0];
	}

	private static CompletableFuture<HttpResponse<String>> send(McpTestClient mcp, Integer count) {
		JsonObject o = new JsonObject();
		if (count != null) o.addProperty("count", count);
		return mcp.send("fish", o);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("fish " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
