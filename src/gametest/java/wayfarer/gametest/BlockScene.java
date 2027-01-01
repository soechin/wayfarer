package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import wayfarer.client.world.BlockChanges;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/** What the scenarios for breaking and placing blocks, crafting, smelting, storing, equipping and dropping share: a small floor high up, what is on it, and the inventory. */
final class BlockScene {
	/** High above any terrain, so only the blocks placed here matter. */
	static final int Y = 250;
	static final int FEET = Y + 1;
	/** Where the player stands. */
	static final BlockPos START = new BlockPos(0, FEET, 0);
	/** In front of the player's eyes, two blocks away. */
	static final BlockPos FRONT = new BlockPos(0, FEET + 1, 2);
	static final String FRONT_TEXT = text(FRONT);
	/** On the floor in front of the player. */
	static final BlockPos FLOOR = FRONT.below();

	/** What every tool says when there is no item with an id. */
	static final String NO_SUCH_ITEM = " | hint=write its id, such as oak_planks; get_status lists the ids of what you carry";

	/** What a tool adds to an error when it is the same from everywhere near. */
	static final String NOWHERE = "; no way was found to a safe place from which it works";
	/** The hint when a block is in front that the player may break. */
	static final String BREAK_IT = " | hint=break that first with break_block, then call it again";
	/** The hint when a mob or the like stays in front of what the player has to click on. */
	static final String PAST_THEM = " | hint=call goto to a place from which nothing is between you and it, then call it again";

	private BlockScene() {
	}

	/** Lays the floor and puts the player on it, in survival mode and without monsters. */
	static void build(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		server.runCommand("difficulty peaceful");
		// They turn farmland into dirt.
		server.runCommand("gamerule random_tick_speed 0");
		server.runCommand("fill -3 " + Y + " -3 3 " + Y + " 6 stone");
		GotoDriver.teleport(ctx, server, START.getX(), START.getY(), START.getZ());
	}

	/** The player as the server has them. */
	static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** Puts the player somewhere on a block other than in its middle, and waits until they stand there. */
	static void standAt(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z) {
		server.runCommand("tp @a " + x + " " + y + " " + z);
		// The first tick after a teleport is not on the ground.
		ctx.waitTicks(2);
		ctx.waitFor(mc -> mc.player.getX() == x && mc.player.getY() == y && mc.player.getZ() == z && mc.player.onGround());
	}

	static void gameMode(ClientGameTestContext ctx, TestServerContext server, GameType mode) {
		server.runCommand("gamemode " + mode.getName() + " @a");
		ctx.waitFor(mc -> mc.gameMode.getPlayerMode() == mode);
	}

	/** Puts the mouse in the game, or lets go of it, as a player does who uses it elsewhere. */
	static void holdMouse(ClientGameTestContext ctx, boolean grabbed) {
		ctx.runOnClient(mc -> {
			if (grabbed) mc.mouseHandler.grabMouse();
			else mc.mouseHandler.releaseMouse();
		});
	}

	/** That no screen is open, and that the game holds the mouse or not, as before the tool was called. */
	static void checkNoScreen(ClientGameTestContext ctx, boolean grabbed, String when) {
		if (ctx.computeOnClient(mc -> mc.gui.screen() != null)) throw new AssertionError(when + ": its screen should be closed");
		if (ctx.computeOnClient(mc -> mc.mouseHandler.isMouseGrabbed()) != grabbed) throw new AssertionError(when + ": the mouse should stay so");
	}

	/** Puts a villager that does not move into the middle of the block. */
	static void summonVillager(ClientGameTestContext ctx, TestServerContext server, BlockPos pos) {
		server.runCommand("summon villager " + (pos.getX() + 0.5) + " " + pos.getY() + " " + (pos.getZ() + 0.5) + " {NoAI:1b}");
		ctx.waitFor(mc -> !mc.level.getEntities(mc.player, new AABB(pos)).isEmpty());
	}

	static void removeVillager(ClientGameTestContext ctx, TestServerContext server, BlockPos pos) {
		// Without a dying villager, which would still be in the way for a second.
		server.runCommand("tp @e[type=villager] 0.5 -200 0.5");
		ctx.waitFor(mc -> mc.level.getEntities(mc.player, new AABB(pos)).isEmpty());
	}

	static void expectSwapped(TestServerContext server, int inHand, int stored, String items) {
		String onServer = server.computeOnServer(s -> {
			Inventory inventory = player(s).getInventory();
			return inventory.getSelectedSlot() + " " + inventory.getSelectedItem().getItem() + " " + inventory.getItem(stored).getItem();
		});
		String expected = inHand + " " + items;
		if (!onServer.equals(expected)) throw new AssertionError("in hand and in the inventory: expected " + expected + " but was " + onServer);
	}

	/**
	 * That a call for something out of reach has walked to where the player reaches it and done it, and says where the player is now. Puts them back to where they came from.
	 *
	 * @param begin how the reply begins
	 */
	static void expectWalked(ClientGameTestContext ctx, TestServerContext server, String begin, String reply, String when) {
		String you = ctx.computeOnClient(mc -> text(mc.player.blockPosition()));
		if (you.equals(text(START))) throw new AssertionError(when + ": the player should have walked there, but was: " + reply);
		String first = reply.lines().findFirst().orElseThrow();
		if (!reply.startsWith(begin) || !(first + " ").contains(" you=" + you + " ")) {
			throw new AssertionError(when + ": expected <" + begin + "... you=" + you + "...> but was <" + reply + ">");
		}
		GotoDriver.teleport(ctx, server, START.getX(), START.getY(), START.getZ());
	}

	static JsonObject target(BlockPos pos) {
		return GotoDriver.target(pos.getX(), pos.getY(), pos.getZ());
	}

	/** Gives the player exactly these items, from the first inventory slot on, and waits until the client knows them. */
	static void carry(ClientGameTestContext ctx, TestServerContext server, int inHand, List<String> items) {
		// Otherwise what lies around from the last block could be picked up in between.
		server.runCommand("kill @e[type=item]");
		server.runCommand("clear @a");
		for (int i = 0; i < items.size(); i++) {
			String slot = Inventory.isHotbarSlot(i) ? "hotbar." + i : "inventory." + (i - Inventory.SELECTION_SIZE);
			server.runCommand("item replace entity @a " + slot + " with " + items.get(i));
		}
		ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(inHand));
		List<String> ids = items.stream().map(BlockScene::id).toList();
		ctx.waitFor(mc -> mc.player.getInventory().getNonEquipmentItems().stream().filter(item -> !item.isEmpty())
			.map(item -> item.getItem().toString()).toList().equals(ids));
	}

	/** For {@link #carry}: the item in the first slot outside the hotbar, which is full of sticks. */
	static List<String> inTheInventory(String item) {
		List<String> items = new ArrayList<>(Collections.nCopies(Inventory.SELECTION_SIZE, "stick"));
		items.add(item);
		return items;
	}

	static boolean isItem(ItemStack stack, String item) {
		return stack.getItem().toString().equals(id(item));
	}

	/** How many of the item the player carries, without the off hand and what they wear. */
	static int count(Player player, String item) {
		return player.getInventory().getNonEquipmentItems().stream().filter(stack -> isItem(stack, item)).mapToInt(ItemStack::getCount).sum();
	}

	/** That the player carries exactly this on the server and on the client, by id, and nothing is left in a grid. */
	static void expectCarried(ClientGameTestContext ctx, TestServerContext server, String expected, String when) {
		ctx.waitTicks(2);
		String onServer = server.computeOnServer(s -> carried(player(s)));
		String onClient = ctx.computeOnClient(mc -> carried(mc.player));
		for (String carried : List.of(onServer, onClient)) {
			if (!carried.equals(expected)) {
				throw new AssertionError(when + ": expected <" + expected + "> but was <" + onServer + "> on the server and <" + onClient + "> on the client");
			}
		}
	}

	private static String carried(Player player) {
		Map<String, Integer> all = new TreeMap<>();
		for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
			if (!stack.isEmpty()) all.merge(stack.getItem().toString().replace("minecraft:", ""), stack.getCount(), Integer::sum);
		}
		String grid = player.inventoryMenu.getInputGridSlots().stream().anyMatch(Slot::hasItem) ? ", and something in the grid" : "";
		return String.join(", ", all.entrySet().stream().map(item -> item.getKey() + " " + item.getValue()).toList()) + grid;
	}

	/** The id of an item as in a command, without its components and how many. */
	static String id(String item) {
		return "minecraft:" + withoutDetails(item);
	}

	/** An item or block as in a command, without its components, properties or data, and without how many. */
	static String withoutDetails(String thing) {
		return thing.replaceFirst("[\\[{ ].*", "");
	}

	/** Places a block and waits until the client knows it. */
	static void place(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, String block) {
		place(ctx, server, pos, block, "replace");
	}

	/** The same, but as world generation leaves it: gravel floats and water stands until a block beside them changes. */
	static void placeAsGenerated(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, String block) {
		place(ctx, server, pos, block, "strict");
	}

	/**
	 * Both halves of a door.
	 *
	 * @param properties as in a command, such as {@code facing=south,open=true}, or empty
	 */
	static void placeDoor(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, String door, String properties) {
		placeAsGenerated(ctx, server, pos, door + "[" + properties + "]");
		placeAsGenerated(ctx, server, pos.above(), door + "[" + (properties.isEmpty() ? "" : properties + ",") + "half=upper]");
	}

	/** Waits for the kind of the block, and then until its state is the same on both sides, because one of the same kind may have been there. */
	private static void place(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, String block, String mode) {
		server.runCommand("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block + " " + mode);
		Identifier id = Identifier.parse(withoutDetails(block));
		ctx.waitFor(mc -> BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).equals(id));
		while (server.computeOnServer(s -> s.overworld().getBlockState(pos)) != ctx.computeOnClient(mc -> mc.level.getBlockState(pos))) ctx.waitTick();
	}

	/** A frame of obsidian around the empty place on the floor in front of the player, two wide and three high. */
	static void buildFrame(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -1 " + Y + " 2 2 " + (FEET + 3) + " 2 obsidian");
		server.runCommand("fill 0 " + FEET + " 2 1 " + (FEET + 2) + " 2 air");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(2, FEET + 3, 2)).is(Blocks.OBSIDIAN)
			&& BlockPos.betweenClosedStream(0, FEET, 2, 1, FEET + 2, 2).allMatch(mc.level::isEmptyBlock));
	}

	/** Twelve frames of an end portal around a middle of three by three, all with an eye but the one on the floor in front of the player. */
	static void buildRing(ClientGameTestContext ctx, TestServerContext server) {
		String level = " " + FEET + " ";
		server.runCommand("fill -1" + level + "2 1" + level + "2 end_portal_frame[facing=south,eye=true]");
		server.runCommand("fill -1" + level + "6 1" + level + "6 end_portal_frame[facing=north,eye=true]");
		server.runCommand("fill -2" + level + "3 -2" + level + "5 end_portal_frame[facing=east,eye=true]");
		server.runCommand("fill 2" + level + "3 2" + level + "5 end_portal_frame[facing=west,eye=true]");
		server.runCommand("setblock 0" + level + "2 end_portal_frame[facing=south]");
		ctx.waitFor(mc -> mc.level.getBlockState(FLOOR).equals(Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
			Direction.SOUTH)) && mc.level.getBlockState(FLOOR.south(3).west(2)).is(Blocks.END_PORTAL_FRAME));
	}

	/**
	 * Where a reply may say that an item lies which lies at this place some ticks later: it still slides a little after it has landed. Measured on 160
	 * drops of a cow: 20 slid over one edge of a block and 3 over two, none any farther.
	 */
	static Stream<String> landings(BlockPos lies) {
		return BlockPos.betweenClosedStream(lies.offset(-1, 0, -1), lies.offset(1, 0, 1)).map(BlockScene::text);
	}

	/** Takes away everything above the floor, and waits until the client knows it. */
	static void clear(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -3 " + FEET + " -3 3 " + (FEET + 5) + " 6 air");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-3, FEET, -3, 3, FEET + 5, 6).allMatch(pos -> mc.level.getBlockState(pos).isAir()));
	}

	static void expectOnServer(TestServerContext server, BlockPos pos, String id, String when) {
		String found = server.computeOnServer(s -> BuiltInRegistries.BLOCK.getKey(s.overworld().getBlockState(pos).getBlock()).getPath());
		if (!found.equals(id)) throw new AssertionError(when + ": expected " + id + " on the server but was " + found);
	}

	/**
	 * Waits for the answer to a tool call while the server undoes every change to the place before the next client tick. A
	 * server that is near does so in the real game, but here the two take turns, and its packets always come a tick later. So
	 * this does to the client what they do ({@code ClientPacketListener.handleBlockUpdate} and {@code handleBlockChangedAck}).
	 */
	static String awaitWhileUndone(ClientGameTestContext ctx, McpTestClient mcp, String tool, CompletableFuture<HttpResponse<String>> call,
			BlockPos pos) {
		BlockState before = ctx.computeOnClient(mc -> mc.level.getBlockState(pos));
		while (!call.isDone()) {
			ctx.runOnClient(mc -> {
				if (mc.level.getBlockState(pos).equals(before)) return;
				mc.level.setServerVerifiedBlockState(pos, before, Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE);
				mc.level.handleBlockChangedAck(((BlockChanges) mc.level).wayfarer$lastSent());
			});
			ctx.waitTick();
		}
		return mcp.await(ctx, tool, call);
	}

	/**
	 * Waits for the answer to a tool call while the server confirms every change to a block in this box before the next client tick, for
	 * the same reason as {@link #awaitWhileUndone}.
	 */
	static String awaitWhileConfirmed(ClientGameTestContext ctx, McpTestClient mcp, String tool, CompletableFuture<HttpResponse<String>> call,
			BlockPos from, BlockPos to) {
		while (!call.isDone()) {
			ctx.runOnClient(mc -> {
				BlockChanges changes = (BlockChanges) mc.level;
				if (changes.wayfarer$acknowledged() >= changes.wayfarer$lastSent()) return;
				for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
					mc.level.setServerVerifiedBlockState(pos, mc.level.getBlockState(pos), Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE);
				}
				mc.level.handleBlockChangedAck(changes.wayfarer$lastSent());
			});
			ctx.waitTick();
		}
		return mcp.await(ctx, tool, call);
	}

	static String text(BlockPos pos) {
		return pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}
}
