package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.PacketProcessor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import wayfarer.client.world.BlockChanges;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.UseDriver.check;
import static wayfarer.gametest.UseDriver.target;
import static wayfarer.gametest.UseDriver.use;

/** {@code use} with what is clicked on a block in a real world: flint and steel, bone meal and ender eyes. */
public class UseOnBlockGameTest implements FabricClientGameTest {
	private static final String FLOOR_TEXT = text(FLOOR);
	private static final String LIT = "OK used=flint_and_steel pos=" + FLOOR_TEXT + " now=";
	private static final String GROWN = "OK used=bone_meal pos=" + FLOOR_TEXT + " now=";
	private static final String EYE = "OK used=ender_eye pos=" + FLOOR_TEXT + " now=end_portal_frame[eye=true,facing=south]";
	/** A block of the floor, which a plant at {@link BlockScene#FLOOR} stands on. */
	private static final BlockPos GROUND = FLOOR.below();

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
			growsACrop(ctx, server, mcp);
			growsGrass(ctx, server, mcp);
			growsASapling(ctx, server, mcp);
			growsNothingElse(ctx, server, mcp);
			putsEyesIntoFrames(ctx, server, mcp);
			goesThroughTheEndPortal(ctx, server, mcp);
			carry(ctx, server, 0, List.of("stick", "flint_and_steel"));
			lightsFire(ctx, server, mcp);
			lightsFireAndIsTakenAway(ctx, server, mcp);
			lightsNoFireWhereItMayNot(ctx, server, mcp);
			lightsNoFireUnderAMob(ctx, server, mcp);
			lightsNoCampfire(ctx, server, mcp);
			lightsAPortal(ctx, server, mcp);
			goesThroughALitPortal(ctx, server, mcp);
		}
	}

	private static void growsACrop(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "bone_meal 3"));
		place(ctx, server, GROUND, "farmland");
		place(ctx, server, FLOOR, "wheat");
		String reply = use(ctx, mcp, "bone_meal", FLOOR);
		int age = server.computeOnServer(s -> s.overworld().getBlockState(FLOOR).getValue(BlockStateProperties.AGE_7));
		if (age == 0) throw new AssertionError("the wheat should have grown, but the reply was " + reply);
		check(GROWN + "wheat[age=" + age + "] left=2", reply, "on wheat");
		expectCarried(ctx, server, "bone_meal 2, stick 1", "after wheat has grown");
		clear(ctx, server);
	}

	/** The block itself stays as it is, and what grows on it is up to chance. */
	private static void growsGrass(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, GROUND, "grass_block");
		check("OK used=bone_meal pos=" + text(GROUND) + " now=grass_block[snowy=false] changed=false left=1", use(ctx, mcp, "bone_meal", GROUND),
			"on a grass block");
		expectCarried(ctx, server, "bone_meal 1, stick 1", "after grass has grown");
		clear(ctx, server);
	}

	/** Whether it grows is up to chance, but the reply has to fit. The torch in the off hand stays there. */
	private static void growsASapling(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("item replace entity @a weapon.offhand with torch");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.TORCH));
		place(ctx, server, GROUND, "dirt");
		place(ctx, server, FLOOR, "oak_sapling");
		String reply = use(ctx, mcp, "bone_meal", FLOOR);
		boolean grown = server.computeOnServer(s -> s.overworld().getBlockState(FLOOR).getValue(BlockStateProperties.STAGE)) == 1;
		check(GROWN + (grown ? "oak_sapling[stage=1]" : "oak_sapling[stage=0] changed=false") + " left=0", reply, "on a sapling");
		expectOnServer(server, FLOOR.north(), "air", "with a torch in the off hand");

		carry(ctx, server, 0, List.of("bone_meal"));
		place(ctx, server, FLOOR, "dark_oak_sapling");
		check("ERR NOT_USED | nothing came of using bone_meal at " + FLOOR_TEXT + ", and none was used up; the server may not allow it here | hint=dark_oak_sapling"
			+ " and pale_oak_sapling grow only as four in a square, so plant three more; otherwise use it on something else", use(ctx, mcp, "bone_meal", FLOOR), "on a single dark oak");
		expectCarried(ctx, server, "bone_meal 1", "after a single dark oak");
		clear(ctx, server);
	}

	private static void growsNothingElse(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, GROUND, "farmland");
		place(ctx, server, FLOOR, "wheat[age=7]");
		check("ERR NOT_ALLOWED | bone_meal does nothing to wheat at " + FLOOR_TEXT + " as it is now"
			+ " | hint=it may be fully grown, or have a block above it; pick another one", use(ctx, mcp, "bone_meal", FLOOR), "on wheat that is ripe");
		clear(ctx, server);
		place(ctx, server, GROUND, "stone");
		check("ERR NOT_ALLOWED | bone_meal does nothing to stone at " + text(GROUND)
			+ " | hint=use it on something that grows, such as a crop, a sapling or a grass_block", use(ctx, mcp, "bone_meal", GROUND), "on stone");
	}

	private static void putsEyesIntoFrames(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "ender_eye 2"));
		place(ctx, server, FLOOR, "end_portal_frame[facing=south]");
		check(EYE + " left=1", use(ctx, mcp, "ender_eye", FLOOR), "on a frame");
		check("ERR NOT_ALLOWED | end_portal_frame at " + FLOOR_TEXT + " has an eye already | hint=pick another frame",
			use(ctx, mcp, "ender_eye", FLOOR), "on a frame with an eye");
		check("ERR NOT_ALLOWED | an ender_eye goes only into an end_portal_frame, and not into stone at " + text(GROUND.west())
			+ " | hint=end_portal_frame blocks are in strongholds", use(ctx, mcp, "ender_eye", GROUND.west()), "on stone");
		expectCarried(ctx, server, "ender_eye 1, stick 1", "after one eye");

		buildRing(ctx, server);
		check(EYE + " opened=end_portal left=0", use(ctx, mcp, "ender_eye", FLOOR), "on the last frame");
		expectOnServer(server, FLOOR.south(2), "end_portal", "after the last eye");
		clear(ctx, server);
	}

	/** The only way through, because goto keeps out of a portal that is open. */
	private static void goesThroughTheEndPortal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("ender_eye"));
		buildRing(ctx, server);
		BlockPos middle = FLOOR.south(2);
		GotoDriver.teleport(ctx, server, middle.getX(), middle.getY(), middle.getZ());
		check(EYE + " opened=end_portal left=0", use(ctx, mcp, "ender_eye", FLOOR), "on the last frame from within the ring");
		ctx.waitFor(mc -> mc.player != null && mc.player.level().dimension().equals(Level.END), GotoDriver.NETHER_TICKS);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		clear(ctx, server);
	}

	/** Twelve frames of an end portal around a middle of three by three, all with an eye but the one on the floor in front of the player. */
	private static void buildRing(ClientGameTestContext ctx, TestServerContext server) {
		String level = " " + FEET + " ";
		server.runCommand("fill -1" + level + "2 1" + level + "2 end_portal_frame[facing=south,eye=true]");
		server.runCommand("fill -1" + level + "6 1" + level + "6 end_portal_frame[facing=north,eye=true]");
		server.runCommand("fill -2" + level + "3 -2" + level + "5 end_portal_frame[facing=east,eye=true]");
		server.runCommand("fill 2" + level + "3 2" + level + "5 end_portal_frame[facing=west,eye=true]");
		server.runCommand("setblock 0" + level + "2 end_portal_frame[facing=south]");
		ctx.waitFor(mc -> mc.level.getBlockState(FLOOR).equals(Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
			Direction.SOUTH)) && mc.level.getBlockState(FLOOR.south(3).west(2)).is(Blocks.END_PORTAL_FRAME));
	}

	/** The planks are just out of its range. */
	private static void lightsFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR.east(3), "oak_planks");
		place(ctx, server, FLOOR.above(6), "oak_planks");
		check(LIT + "fire", use(ctx, mcp, "flint_and_steel", FLOOR), "on stone");
		expectOnServer(server, FLOOR, "fire", "on stone");
		place(ctx, server, FLOOR.above(6), "air");
		clear(ctx, server);
	}

	/**
	 * As when the last ender eye opens the portal around the player: the server answers and then moves the player to another dimension, and
	 * the client learns both before its next tick. Here each side handles what the other has sent at once, so that it is so every time.
	 */
	private static void lightsFireAndIsTakenAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int before = ctx.computeOnClient(mc -> ((BlockChanges) mc.level).wayfarer$lastSent());
		var using = mcp.send("use", target("flint_and_steel", FLOOR));
		ctx.waitFor(mc -> ((BlockChanges) mc.level).wayfarer$lastSent() > before);
		server.runOnServer(s -> {
			receive(s.packetProcessor(), () -> !s.overworld().isEmptyBlock(FLOOR));
			s.getPlayerList().getPlayers().getFirst().connection.tick(); // sends the answer
		});
		server.runCommand("execute in minecraft:the_nether run tp @a 0.5 " + GotoDriver.ABOVE_THE_NETHER + " 0.5");
		ctx.runOnClient(mc -> receive(mc.packetProcessor(), () -> mc.player.level().dimension().equals(Level.NETHER)));
		check(LIT + "fire", mcp.await(ctx, "use", using), "right before a change of dimension");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		clear(ctx, server);
	}

	/** Handles the packets that arrive until {@code done}, without a tick in between. */
	private static void receive(PacketProcessor packets, BooleanSupplier done) {
		long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
		while (!done.getAsBoolean()) {
			if (System.nanoTime() > end) throw new AssertionError("the packets of the other side did not arrive");
			packets.processQueuedPackets();
			Thread.onSpinWait();
		}
	}

	private static void lightsNoFireWhereItMayNot(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String away = " | hint=light it at least 3 blocks beside or above what burns, or 6 below it";
		for (BlockPos near : List.of(FLOOR.south(), FLOOR.east(2), FLOOR.above(5))) {
			for (String burns : List.of("oak_planks", "tnt")) {
				place(ctx, server, near, burns);
				check("ERR NOT_ALLOWED | the fire would spread to " + burns + " at " + text(near) + away, use(ctx, mcp, "flint_and_steel", FLOOR),
					"with " + burns + " near");
			}
			place(ctx, server, near, "air");
		}
		BlockPos hole = GROUND.south();
		place(ctx, server, hole, "air");
		place(ctx, server, hole.south(), "oak_planks");
		check("ERR NOT_ALLOWED | the fire would spread to oak_planks at " + text(hole.south()) + away, use(ctx, mcp, "flint_and_steel", FLOOR),
			"with planks in a hole");
		place(ctx, server, hole, "stone");
		place(ctx, server, hole.south(), "stone");
		BlockPos feet = new BlockPos(0, FEET, 0);
		check("ERR NOT_ALLOWED | you are in that place, and fire would hurt you | hint=pick another place",
			use(ctx, mcp, "flint_and_steel", feet), "on the player");
		place(ctx, server, FRONT.south(), "stone");
		check("ERR NOT_ALLOWED | fire does not hold there; it may need a certain block below or beside it | hint=pick another place",
			use(ctx, mcp, "flint_and_steel", FRONT), "with nothing below");
		place(ctx, server, FLOOR, "torch");
		check("ERR NOT_ALLOWED | torch is already there | hint=name the empty place beside it instead, or break it first", use(ctx, mcp, "flint_and_steel", FLOOR), "on a torch");
		clear(ctx, server);
	}

	private static void lightsNoFireUnderAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		summonVillager(ctx, server, FLOOR);
		check("ERR NOT_USED | something is in the way of using flint_and_steel at " + FLOOR_TEXT + ", such as a mob"
			+ " | hint=call use again, or pick another place", use(ctx, mcp, "flint_and_steel", FLOOR), "where a villager stands");
		expectOnServer(server, FLOOR, "air", "where a villager stands");

		var using = mcp.send("use", target("flint_and_steel", FLOOR));
		ctx.waitFor(mc -> mc.player.isShiftKeyDown());
		GotoDriver.teleportAboveTheNether(ctx, server, 0, 0);
		check("ERR NOT_USED | you respawned or changed dimension while using flint_and_steel at " + FLOOR_TEXT
			+ " | hint=call use again, or pick another place", mcp.await(ctx, "use", using), "when the player changes dimension before the click");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		removeVillager(ctx, server, FLOOR);
	}

	/** The player sees only the bottom of the campfire, and a click on that would light the campfire. */
	private static void lightsNoCampfire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos below = FRONT.above();
		BlockPos campfire = below.above();
		place(ctx, server, FRONT, "stone");
		place(ctx, server, campfire, "campfire[lit=false]");
		check("ERR CANNOT_REACH | you see no side of a block beside " + text(below) + " to place it against"
			+ " | hint=go beside it, where there is room above it, or place a block beside it first",
			use(ctx, mcp, "flint_and_steel", below), "below a campfire");
		if (server.computeOnServer(s -> s.overworld().getBlockState(campfire).getValue(BlockStateProperties.LIT))) {
			throw new AssertionError("the campfire should not be lit");
		}
		clear(ctx, server);
	}

	/** The planks touch the portal, but there is no fire that could burn them. */
	private static void lightsAPortal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		buildFrame(ctx, server);
		place(ctx, server, FLOOR.south(), "oak_planks");
		check(LIT + "nether_portal", use(ctx, mcp, "flint_and_steel", FLOOR), "in a portal frame");
		expectOnServer(server, FLOOR.east().above(2), "nether_portal", "in a portal frame");
	}

	/** What an AI has to do on the way back, because goto keeps out of a portal that is lit. Then out of the portal on the other side. */
	private static void goesThroughALitPortal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("diamond_pickaxe", "obsidian", "flint_and_steel"));
		BlockPos side = FLOOR.west();
		succeeds("break_block", mcp.call(ctx, "break_block", BlockScene.target(side)));
		expectOnServer(server, FLOOR, "air", "in a frame without one block");
		JsonObject obsidian = BlockScene.target(side);
		obsidian.addProperty("block", "obsidian");
		succeeds("place_block", mcp.call(ctx, "place_block", obsidian));
		succeeds("goto", mcp.call(ctx, "goto", BlockScene.target(FLOOR)));
		check(LIT + "nether_portal", use(ctx, mcp, "flint_and_steel", FLOOR), "in the frame the player stands in");
		// Vanilla does not move the player before the client has loaded the world around them.
		ctx.waitFor(mc -> mc.player != null && mc.player.level().dimension().equals(Level.NETHER) && mc.player.connection.hasClientLoaded(),
			GotoDriver.NETHER_TICKS);

		BlockPos feet = ctx.computeOnClient(mc -> mc.player.blockPosition());
		boolean alongX = server.computeOnServer(s -> s.getLevel(Level.NETHER).getBlockState(feet).getValue(BlockStateProperties.HORIZONTAL_AXIS))
			== Direction.Axis.X;
		Direction out = alongX ? Direction.SOUTH : Direction.EAST;
		Direction aside = out.getClockWise();
		BlockPos goal = feet.relative(out, 2);
		// A passage of its own, whatever is there.
		String inNether = "execute in minecraft:the_nether run fill ";
		server.runCommand(inNether + corners(feet.relative(out).relative(aside).below(), feet.relative(out, 3).relative(aside, -1).above(2)) + " stone");
		server.runCommand(inNether + corners(feet.relative(out), goal.above()) + " air");
		ctx.waitFor(mc -> mc.level.getBlockState(goal).isAir() && mc.level.getBlockState(goal.above(2)).is(Blocks.STONE));
		String walked = mcp.call(ctx, "goto", BlockScene.target(goal));
		if (!walked.equals("OK pos=" + text(goal))) throw new AssertionError("goto out of the portal: was <" + walked + ">");
	}

	private static String corners(BlockPos from, BlockPos to) {
		return from.getX() + " " + from.getY() + " " + from.getZ() + " " + to.getX() + " " + to.getY() + " " + to.getZ();
	}

	private static void succeeds(String tool, String reply) {
		if (!reply.startsWith("OK")) throw new AssertionError(tool + ": was <" + reply + ">");
	}

	/** A frame of obsidian around the empty place on the floor in front of the player, two wide and three high. */
	private static void buildFrame(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -1 " + Y + " 2 2 " + (FEET + 3) + " 2 obsidian");
		server.runCommand("fill 0 " + FEET + " 2 1 " + (FEET + 2) + " 2 air");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(2, FEET + 3, 2)).is(Blocks.OBSIDIAN)
			&& BlockPos.betweenClosedStream(0, FEET, 2, 1, FEET + 2, 2).allMatch(mc.level::isEmptyBlock));
	}
}
