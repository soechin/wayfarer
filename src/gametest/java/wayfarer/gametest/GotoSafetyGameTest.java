package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.WalkInput;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Walker;

import java.util.Optional;
import java.util.function.Predicate;

import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkInside;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * {@code goto} where walking on blindly would hurt: beside lava and a deep drop, on narrow ice in the air, down drops with
 * fire behind the landing, out of a fire and off a magma block, and when the walk is disturbed. Each scenario has its own row.
 */
public class GotoSafetyGameTest implements FabricClientGameTest {
	/** High above any terrain, so only the blocks placed here matter. */
	private static final int Y = 250;
	private static final int FEET = Y + 1;
	/** Long enough to reach full speed on ice (about 95% after 26 ticks, some 4 blocks). */
	private static final int LENGTH = 9;
	private static final int ICE_ROW = 0;
	/** Where the player slid the farthest past the end of a row of blue ice, at normal speed and with Speed II; see the scenario. */
	private static final int SLIDING_LENGTH = 13;
	private static final int FAST_LENGTH = 8;
	private static final int LONG_ROW = 20;
	private static final int DROP_ROW = 30;
	private static final int STONE_ROW = 40;
	private static final int DANGER_ROW = 60;
	/** Beside the other rows, with room for a square of {@link #LENGTH}. */
	private static final int SQUARE = -40;
	private static final int FIRE_ROW = 70;
	/** Beside the other rows, wide enough that no drop is beside the way. */
	private static final int OPEN_ROW = -60;
	private static final int TOWER_ROW = -80;
	/** Beside the other rows, wide enough that the drop at its sides is not beside the way. */
	private static final int POOL_ROW = -20;
	private static final int POOL_START = -30;
	private static final int POOL_END = POOL_START + LENGTH;
	/** Higher than a player falls in the time that one step may take, which is 74 blocks (derived as in {@code Body.fallTicks}). */
	private static final int TOWER = 90;
	/** Room for a corner between two rows. */
	private static final int ROWS_APART = 6;
	/** The walk is under way, and far from its end, after this many blocks. */
	private static final int UNDER_WAY = 2;
	/** Longer than a slide or a fall off the row takes to show. */
	private static final int SETTLE_TICKS = 40;
	/** Longer than one step may take, so counting ticks while paused would end the walk. */
	private static final int PAUSED_TICKS = Walker.STEP_TICKS + 10;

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
			server.runCommand("gamemode survival @a");
			server.runCommand("difficulty peaceful");
			// Otherwise a short touch of fire has healed again when a scenario looks.
			server.runCommand("gamerule natural_health_regeneration false");
			endsBeforeADeadlyPlace(ctx, server, mcp);
			keepsAwayFromDanger(ctx, server, mcp);
			keepsAwayFromDangerBesideTheStraightLine(ctx, server, mcp);
			startsAtTheEdgeOfAPitOfLava(ctx, server, mcp);
			stopsAndTurnsOnIce(ctx, server, mcp);
			brakesBeforeTheFire(ctx, server, mcp);
			turnsAtAnySpeed(ctx, server, mcp);
			dropsLandShortOfTheFire(ctx, server, mcp);
			bouncesShortOfTheFire(ctx, server, mcp);
			bouncesOntoTheNextRise(ctx, server, mcp);
			row(server, "stone", 0, LENGTH, STONE_ROW);
			startsAtTheEdgeOfABlock(ctx, server, mcp);
			startsAtTheEdgeOfAPath(ctx, server, mcp);
			comesDownFromTheEdgeShortOfTheFire(ctx, server, mcp);
			startsAtTheSideOfStairs(ctx, server, mcp);
			startsRightAtAFence(ctx, server, mcp);
			goesInsideTheBlockItIsIn(ctx, server, mcp);
			waitsWhileTheGameIsPaused(ctx, server, mcp);
			sprintsWithFoodToSpare(ctx, server, mcp);
			endsWhenDisturbed(ctx, server, mcp);
			goesOnInAnotherCallWhenTheTimeIsUp(ctx, server, mcp);
			walksOutOfAFire(ctx, server, mcp);
			walksOffAMagmaBlock(ctx, server, mcp);
			staysWithinTheBorder(ctx, server, mcp);
			walksOutOfACobweb(ctx, server, mcp);
			tellsTheWayOutOfACobwebAboveTheGround(ctx, server, mcp);
			refusesWhenThePlayerDoesNotComeDown(ctx, server, mcp);
			refusesWhenThePlayerCannotWalk(ctx, server, mcp);
			dropsFromAnyHeightInCreativeMode(ctx, server, mcp);
			comesDownWhenThePlayerFlies(ctx, server, mcp);
			endsWhenThePlayerDies(ctx, server, mcp);
		}
	}

	/** The straight way runs beside a trench, once with lava in it and once open to the ground far below. */
	private static void keepsAwayFromDanger(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int trench = DANGER_ROW + 1;
		for (int z = DANGER_ROW - 4; z <= DANGER_ROW + 4; z++) row(server, "stone", -2, LENGTH + 2, z);
		for (String danger : new String[] {"lava", "air"}) {
			row(server, danger, 2, LENGTH - 2, trench);
			teleport(ctx, server, 0, FEET, DANGER_ROW);
			keepsOutOf(ctx, mcp, DANGER_ROW, feet -> feet.getX() >= 2 && feet.getX() <= LENGTH - 2 && feet.getZ() == DANGER_ROW,
				"past a trench of " + danger);
		}
	}

	/** From one corner of a square to the other, past a fire or a deep hole that is a bit more than a block beside the line between them. */
	private static void keepsAwayFromDangerBesideTheStraightLine(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int z = -2; z <= LENGTH + 2; z++) row(server, "netherrack", -2, LENGTH + 2, SQUARE + z);
		int x = LENGTH / 2;
		int z = SQUARE + x + 2;
		for (String danger : new String[] {"fire", "hole"}) {
			if (danger.equals("fire")) server.runCommand("setblock " + x + " " + FEET + " " + z + " fire");
			else server.runCommand("fill " + x + " " + Y + " " + z + " " + x + " " + FEET + " " + z + " air");
			teleport(ctx, server, 0, FEET, SQUARE);
			keepsOutOf(ctx, mcp, SQUARE + LENGTH, feet -> Math.abs(feet.getX() - x) <= 1 && Math.abs(feet.getZ() - z) <= 1, "straight past a " + danger);
		}
	}

	/** The target is beside lava, and once at the edge of the floor, high above the ground. */
	private static void endsBeforeADeadlyPlace(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int z = POOL_ROW - 3; z <= POOL_ROW + 3; z++) row(server, "stone", POOL_START - 3, POOL_END + 3, z);
		server.runCommand("setblock " + POOL_END + " " + Y + " " + POOL_ROW + " lava");
		endsBefore(ctx, server, mcp, POOL_END - 1, "something that hurts, such as lava or fire");
		row(server, "stone", POOL_END, POOL_END, POOL_ROW);
		endsBefore(ctx, server, mcp, POOL_END + 3, "a drop that kills");
	}

	private static void endsBefore(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int x, String danger) {
		String why = x + "," + FEET + "," + POOL_ROW + " is right beside " + danger;
		String next = "to go there all the same, call goto again with the same target and anyway=true";
		JsonObject target = target(x, FEET, POOL_ROW);
		target.addProperty("anyway", false);
		teleport(ctx, server, POOL_START, FEET, POOL_ROW);
		check("OK pos=" + (x - 1) + "," + FEET + "," + POOL_ROW + " left=1 hint=\"" + why + ", so this walk ended before it; " + next + "\"",
			mcp.call(ctx, "goto", target), "to a place beside " + danger);
		check("ERR NOT_ALLOWED | " + why + ", and on the way there is no safer place to stop nearer to it | hint=" + next + "; otherwise pick another target",
			mcp.call(ctx, "goto", target), "again to a place beside " + danger);
		checkInside(ctx, x - 1, FEET, POOL_ROW, "again to a place beside " + danger);
		arrivesAndStays(ctx, mcp, x, FEET, POOL_ROW, "to a place beside " + danger + " anyway");
	}

	/** Walks to the end of the row, and never through one of those blocks. */
	private static void keepsOutOf(ClientGameTestContext ctx, McpTestClient mcp, int z, Predicate<BlockPos> beside, String when) {
		var walk = mcp.send("goto", target(LENGTH, FEET, z));
		while (!walk.isDone()) {
			ctx.waitTick();
			BlockPos feet = ctx.computeOnClient(mc -> mc.player.blockPosition());
			if (beside.test(feet)) throw new AssertionError("goto " + when + " should keep away from it, but was at " + feet);
		}
		check("OK pos=" + LENGTH + "," + FEET + "," + z, mcp.await(ctx, "goto", walk), when);
	}

	/**
	 * The straight way leads through the pit, 1 block deep, and the middle of the body is over the lava already. Walls beside it make the
	 * way around so long that to go down into the pit and up again would be shorter.
	 */
	private static void startsAtTheEdgeOfAPitOfLava(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int x = 3;
		var edge = Optional.of(new BlockPos(x, Y, DANGER_ROW));
		row(server, "stone", 0, LENGTH, DANGER_ROW + 1);
		for (int side : new int[] {DANGER_ROW - 1, DANGER_ROW + 1}) {
			server.runCommand("fill " + (x - 1) + " " + FEET + " " + side + " " + (x + 3) + " " + (FEET + 1) + " " + side + " stone");
		}
		server.runCommand("setblock " + (x + 1) + " " + (Y - 1) + " " + DANGER_ROW + " stone");
		server.runCommand("setblock " + (x + 1) + " " + Y + " " + DANGER_ROW + " lava");
		server.runCommand("tp @a " + (x + 1.15) + " " + (FEET + 0.5) + " " + (DANGER_ROW + 0.5));
		ctx.waitFor(mc -> mc.player.getBlockX() == x + 1 && mc.player.getY() == FEET && mc.player.onGround()
			&& mc.player.mainSupportingBlockPos.equals(edge));
		arrivesAndStays(ctx, mcp, LENGTH, FEET, DANGER_ROW, "from the edge of a pit of lava");
		checkUnhurt(ctx, "from the edge of a pit of lava");
	}

	/** One block wide with nothing beside it: sliding off the row is a fall. */
	private static void stopsAndTurnsOnIce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String ice : new String[] {"ice", "blue_ice"}) {
			row(server, ice, 0, LENGTH, ICE_ROW);
			server.runCommand("fill " + LENGTH + " " + Y + " " + ICE_ROW + " " + LENGTH + " " + Y + " " + (ICE_ROW + LENGTH) + " " + ice);
			teleport(ctx, server, 0, FEET, ICE_ROW);
			arrivesAndStays(ctx, mcp, LENGTH, FEET, ICE_ROW, "to the end of a row of " + ice);
			teleport(ctx, server, 0, FEET, ICE_ROW);
			arrivesAndStays(ctx, mcp, LENGTH, FEET, ICE_ROW + LENGTH, "around a corner of " + ice);
		}
	}

	/**
	 * Fire on every side of the last block but the one the player comes from, or right behind a corner. With these lengths and
	 * speeds the player slid into it, 0.02 blocks at normal speed and 0.23 with Speed II, when it braked only in the last block
	 * (measured). Blue ice, because the fire does not melt it.
	 */
	private static void brakesBeforeTheFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int z = FIRE_ROW;
		for (int length : new int[] {SLIDING_LENGTH, FAST_LENGTH}) {
			if (length == FAST_LENGTH) {
				server.runCommand("effect give @a speed infinite 1");
				ctx.waitFor(mc -> !mc.player.getActiveEffects().isEmpty());
			}
			for (boolean corner : new boolean[] {false, true}) {
				int last = corner ? z + 3 : z;
				String around = length + " %d " + (z - 1) + " " + (length + 1) + " %d " + (z + 1);
				server.runCommand("fill " + around.formatted(Y, Y) + " netherrack");
				server.runCommand("fill " + around.formatted(FEET, FEET) + " fire");
				server.runCommand("fill " + length + " " + FEET + " " + z + " " + length + " " + FEET + " " + last + " air");
				server.runCommand("fill " + length + " " + Y + " " + z + " " + length + " " + Y + " " + last + " blue_ice");
				row(server, "blue_ice", 0, length, z);
				teleport(ctx, server, 0, FEET, z);
				String when = (corner ? "around a corner" : "to the end") + " before a fire after " + length + " blocks of blue ice";
				arrivesAndStays(ctx, mcp, length, FEET, last, when);
				checkUnhurt(ctx, when);
				z += ROWS_APART;
			}
		}
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> mc.player.getActiveEffects().isEmpty());
	}

	/** The same way, of stone, under a potion that makes the player faster and one that makes them slower. */
	private static void turnsAtAnySpeed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		row(server, "stone", 0, LENGTH, ICE_ROW);
		server.runCommand("fill " + LENGTH + " " + Y + " " + ICE_ROW + " " + LENGTH + " " + Y + " " + (ICE_ROW + LENGTH) + " stone");
		for (String effect : new String[] {"speed infinite 1", "slowness infinite 3"}) {
			server.runCommand("effect give @a " + effect);
			ctx.waitFor(mc -> !mc.player.getActiveEffects().isEmpty());
			teleport(ctx, server, 0, FEET, ICE_ROW);
			arrivesAndStays(ctx, mcp, LENGTH, FEET, ICE_ROW + LENGTH, "around a corner with " + effect);
			server.runCommand("effect clear @a");
			ctx.waitFor(mc -> mc.player.getActiveEffects().isEmpty());
		}
	}

	/** Drops of 1, 2 and 3 in a row, and right behind the last landing a fire level with the feet. */
	private static void dropsLandShortOfTheFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int drop = 1; drop <= 3; drop++) {
			int z = DROP_ROW + 2 * drop;
			row(server, "stone", 0, 2, z);
			server.runCommand("fill 3 " + (Y - drop) + " " + z + " 4 " + (Y - drop) + " " + z + " netherrack");
			server.runCommand("setblock 4 " + (FEET - drop) + " " + z + " fire");
			teleport(ctx, server, 0, FEET, z);
			arrivesAndStays(ctx, mcp, 3, FEET - drop, z, "down a drop of " + drop);
			checkUnhurt(ctx, "down a drop of " + drop + " with a fire behind the landing");
		}
	}

	/**
	 * A drop of 3 onto slime, which throws the player up again toward the target, and right behind that a fire. The player got 0.25
	 * blocks into it when it did not brake in the air (simulated).
	 */
	private static void bouncesShortOfTheFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int drop = 3;
		int z = DROP_ROW + 2 * drop + 2;
		row(server, "stone", 0, 2, z);
		server.runCommand("setblock 3 " + (Y - drop) + " " + z + " slime_block");
		server.runCommand("fill 4 " + (Y - drop) + " " + z + " 5 " + (Y - drop) + " " + z + " netherrack");
		server.runCommand("setblock 5 " + (FEET - drop) + " " + z + " fire");
		teleport(ctx, server, 0, FEET, z);
		arrivesAndStays(ctx, mcp, 4, FEET - drop, z, "over slime");
		checkUnhurt(ctx, "over slime with a fire behind the target");
	}

	/** The bounce carries the player over the block behind the slime, right onto the edge of the higher one after it. */
	private static void bouncesOntoTheNextRise(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int drop = 3;
		int z = DROP_ROW - 2;
		row(server, "stone", 0, 2, z);
		server.runCommand("setblock 3 " + (Y - drop) + " " + z + " slime_block");
		server.runCommand("setblock 4 " + (Y - drop) + " " + z + " stone");
		server.runCommand("setblock 5 " + (FEET - drop) + " " + z + " stone");
		teleport(ctx, server, 0, FEET, z);
		arrivesAndStays(ctx, mcp, 5, FEET - drop + 1, z, "over slime and up again");
	}

	/**
	 * The middle of the body is over the drop, past the end of the row and past its corner, and only the edge holds it up. The
	 * player falls onto the edge, because right after a teleport on the ground the client still has the block that held it up before.
	 */
	private static void startsAtTheEdgeOfABlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var end = Optional.of(new BlockPos(LENGTH, Y, STONE_ROW));
		for (double pastSide : new double[] {0.5, 1.2}) {
			for (int target : new int[] {0, LENGTH}) {
				server.runCommand("tp @a " + (LENGTH + 1.2) + " " + (FEET + 0.5) + " " + (STONE_ROW + pastSide));
				ctx.waitFor(mc -> mc.player.getBlockX() == LENGTH + 1 && mc.player.getY() == FEET && mc.player.onGround()
					&& mc.player.mainSupportingBlockPos.equals(end));
				arrivesAndStays(ctx, mcp, target, FEET, STONE_ROW, "from the edge at z+" + pastSide + " to x=" + target);
			}
		}
	}

	/** The middle of the body is above the lower floor beside the path, and only the edge of the path holds the player up. */
	private static void startsAtTheEdgeOfAPath(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var path = new BlockPos(LENGTH, FEET, STONE_ROW);
		server.runCommand("setblock " + LENGTH + " " + FEET + " " + STONE_ROW + " dirt_path");
		for (int target : new int[] {LENGTH, 0}) {
			server.runCommand("tp @a " + (LENGTH - 0.1) + " " + (FEET + 1.5) + " " + (STONE_ROW + 0.5));
			ctx.waitFor(mc -> mc.player.getBlockX() == LENGTH - 1 && mc.player.getY() == FEET + 0.9375 && mc.player.onGround()
				&& mc.player.mainSupportingBlockPos.equals(Optional.of(path)));
			arrivesAndStays(ctx, mcp, target, FEET, STONE_ROW, "from the edge of a path to x=" + target);
		}
		server.runCommand("setblock " + LENGTH + " " + FEET + " " + STONE_ROW + " air");
	}

	/**
	 * The player is in the target already, a slab, but held up by the edge of the full block beside it. When it walked off that
	 * edge at full speed, it went 0.22 blocks past the other side of the slab, from this very start and with Speed II (simulated).
	 */
	private static void comesDownFromTheEdgeShortOfTheFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var edge = new BlockPos(LENGTH, Y, FIRE_ROW - 2);
		server.runCommand("setblock " + LENGTH + " " + Y + " " + edge.getZ() + " stone");
		server.runCommand("setblock " + (LENGTH - 1) + " " + Y + " " + edge.getZ() + " stone_slab");
		server.runCommand("setblock " + (LENGTH - 2) + " " + (Y - 1) + " " + edge.getZ() + " netherrack");
		server.runCommand("setblock " + (LENGTH - 2) + " " + Y + " " + edge.getZ() + " fire");
		server.runCommand("effect give @a speed infinite 1");
		server.runCommand("tp @a " + (LENGTH - 0.05) + " " + (FEET + 0.5) + " " + (edge.getZ() + 0.5));
		ctx.waitFor(mc -> mc.player.getBlockX() == LENGTH - 1 && mc.player.getY() == FEET && mc.player.onGround()
			&& mc.player.mainSupportingBlockPos.equals(Optional.of(edge)) && !mc.player.getActiveEffects().isEmpty());
		arrivesAndStays(ctx, mcp, LENGTH - 1, Y, edge.getZ(), "from the edge down to a slab with a fire behind it");
		checkUnhurt(ctx, "from the edge down to a slab with a fire behind it");
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> mc.player.getActiveEffects().isEmpty());
	}

	/** The body rests on the lower half of stairs beside it, and the first steps to the middle of its block lift it onto the upper one. */
	private static void startsAtTheSideOfStairs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var stairs = new BlockPos(LENGTH, FEET, STONE_ROW);
		server.runCommand("setblock " + LENGTH + " " + FEET + " " + STONE_ROW + " stone_stairs[facing=south]");
		server.runCommand("tp @a " + (LENGTH - 0.1) + " " + (FEET + 1) + " " + (STONE_ROW + 0.1));
		ctx.waitFor(mc -> mc.player.getBlockX() == LENGTH - 1 && mc.player.getY() == FEET + 0.5 && mc.player.onGround()
			&& mc.player.mainSupportingBlockPos.equals(Optional.of(stairs)));
		arrivesAndStays(ctx, mcp, 0, FEET, STONE_ROW, "from the side of stairs");
		server.runCommand("setblock " + LENGTH + " " + FEET + " " + STONE_ROW + " air");
	}

	/** The post is thinner than its block, so that the middle of the body is in that, where nobody can stand. They fall there, see {@link #startsAtTheEdgeOfABlock}. */
	private static void startsRightAtAFence(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("setblock " + LENGTH + " " + FEET + " " + STONE_ROW + " oak_fence");
		server.runCommand("tp @a " + (LENGTH + 0.07) + " " + (FEET + 0.5) + " " + (STONE_ROW + 0.5));
		ctx.waitFor(mc -> mc.player.getBlockX() == LENGTH && mc.player.getY() == FEET && mc.player.onGround()
			&& mc.player.mainSupportingBlockPos.equals(Optional.of(new BlockPos(LENGTH, Y, STONE_ROW))));
		arrivesAndStays(ctx, mcp, 0, FEET, STONE_ROW, "from right at a fence");
		server.runCommand("setblock " + LENGTH + " " + FEET + " " + STONE_ROW + " air");
	}

	/** In the target already, but with a part of the body over the block beside it. */
	private static void goesInsideTheBlockItIsIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("tp @a " + (LENGTH - 0.9) + " " + FEET + " " + (STONE_ROW + 0.5));
		ctx.waitFor(mc -> mc.player.getBlockX() == LENGTH - 1 && mc.player.getBoundingBox().minX < LENGTH - 1 && mc.player.onGround());
		arrivesAndStays(ctx, mcp, LENGTH - 1, FEET, STONE_ROW, "to the block it is in");
	}

	private static void waitsWhileTheGameIsPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		teleport(ctx, server, 0, FEET, STONE_ROW);
		var walk = mcp.send("goto", target(LENGTH, FEET, STONE_ROW));
		ctx.waitFor(mc -> mc.player.getX() >= UNDER_WAY);
		ctx.runOnClient(mc -> mc.player.setSprinting(true));
		ctx.waitTicks(2);
		if (ctx.computeOnClient(mc -> mc.player.isSprinting())) throw new AssertionError("goto should walk beside a drop, not sprint");
		ctx.setScreen(() -> new PauseScreen(true));
		ctx.waitFor(mc -> mc.isPaused());
		ctx.waitTicks(PAUSED_TICKS);
		if (walk.isDone()) throw new AssertionError("goto should wait while the game is paused");
		ctx.setScreen(() -> null);
		check("OK pos=" + LENGTH + "," + FEET + "," + STONE_ROW, mcp.await(ctx, "goto", walk), "after the pause menu");
	}

	/** Over open ground. With so much food the player still heals, and with one point less they would not. */
	private static void sprintsWithFoodToSpare(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int z = OPEN_ROW - 1; z <= OPEN_ROW + 1; z++) row(server, "stone", -1, LENGTH + 1, z);
		int walked = ticksOverOpenGround(ctx, server, mcp, FoodConstants.HEAL_LEVEL, false);
		int sprinted = ticksOverOpenGround(ctx, server, mcp, FoodConstants.HEAL_LEVEL + 1, true);
		if (sprinted >= walked) throw new AssertionError("goto took " + sprinted + " ticks at a sprint and " + walked + " at a walk");
		feed(ctx, server, FoodConstants.MAX_FOOD);
	}

	/** Walks along the open row with that much food, checks whether the player sprints on the way, and answers how long it took. */
	private static int ticksOverOpenGround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int food, boolean sprints) {
		String when = "with " + food + " food points";
		feed(ctx, server, food);
		teleport(ctx, server, 0, FEET, OPEN_ROW);
		var walk = mcp.send("goto", target(LENGTH, FEET, OPEN_ROW));
		int ticks = 0;
		boolean sprinted = false;
		while (!walk.isDone()) {
			ctx.waitTick();
			if (ctx.computeOnClient(mc -> mc.player.input instanceof WalkInput)) ticks++;
			sprinted |= ctx.computeOnClient(mc -> mc.player.isSprinting());
		}
		check("OK pos=" + LENGTH + "," + FEET + "," + OPEN_ROW, mcp.await(ctx, "goto", walk), when);
		checkInside(ctx, LENGTH, FEET, OPEN_ROW, when);
		if (sprinted != sprints) throw new AssertionError("goto " + when + " should " + (sprints ? "sprint" : "walk"));
		return ticks;
	}

	private static void feed(ClientGameTestContext ctx, TestServerContext server, int food) {
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getFoodData().setFoodLevel(food));
		ctx.waitFor(mc -> mc.player.getFoodData().getFoodLevel() == food);
	}

	private static void endsWhenDisturbed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		teleport(ctx, server, 0, FEET, STONE_ROW);
		var walk = mcp.send("goto", target(LENGTH, FEET, STONE_ROW));
		ctx.waitFor(mc -> mc.player.getX() >= UNDER_WAY);
		check("ERR BUSY | already walking to " + LENGTH + "," + FEET + "," + STONE_ROW + " | hint=call it again when the other call has answered",
			mcp.call(ctx, "goto", target(0, FEET, STONE_ROW)), "during a goto");
		server.runCommand("setblock " + (LENGTH - 1) + " " + Y + " " + STONE_ROW + " air");
		checkStart("ERR STUCK | the blocks on the way changed; stopped at " + (LENGTH - 2) + "," + FEET + "," + STONE_ROW,
			mcp.await(ctx, "goto", walk), "with a hole in the way");
		checkKeyboard(ctx, "after the way changed");
		row(server, "stone", 0, LENGTH, STONE_ROW);

		row(server, "stone", 0, LENGTH, STONE_ROW + 3);
		teleport(ctx, server, 0, FEET, STONE_ROW);
		walk = mcp.send("goto", target(LENGTH, FEET, STONE_ROW));
		ctx.waitFor(mc -> mc.player.getX() >= UNDER_WAY);
		server.runCommand("tp @a 5.5 " + FEET + " " + (STONE_ROW + 3 + 0.5));
		checkStart("ERR STUCK | something moved you off the route; stopped at 5," + FEET + "," + (STONE_ROW + 3),
			mcp.await(ctx, "goto", walk), "after a teleport");

		teleport(ctx, server, 0, FEET, STONE_ROW);
		server.runCommand("attribute @p minecraft:movement_speed base set 0");
		ctx.waitFor(mc -> mc.player.getSpeed() == 0);
		check("ERR STUCK | stuck at 0," + FEET + "," + STONE_ROW + " on the way to " + LENGTH + "," + FEET + "," + STONE_ROW
			+ " | hint=call it again with the same target; when that fails too, pick another target", mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)), "when unable to move");
		checkKeyboard(ctx, "after getting stuck");
		server.runCommand("attribute @p minecraft:movement_speed base reset");
	}

	/** With Slowness VI a block takes 46 ticks, still less than a step may, and the whole row 2963 (calculated), of which a call has 2800. */
	private static void goesOnInAnotherCallWhenTheTimeIsUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int end = PathFinder.MAX_DISTANCE;
		row(server, "stone", 0, end, LONG_ROW);
		teleport(ctx, server, 0, FEET, LONG_ROW);
		server.runCommand("effect give @a slowness infinite 5");
		ctx.waitFor(mc -> !mc.player.getActiveEffects().isEmpty());
		String reply = mcp.call(ctx, "goto", target(end, FEET, LONG_ROW));
		String hint = " | hint=call goto again with the same target to go on from there";
		checkStart("ERR STUCK | still on the way to " + end + "," + FEET + "," + LONG_ROW + " after 140 seconds, the most that this call takes; stopped at ",
			reply, "over a row that takes too long");
		if (!reply.endsWith(hint)) throw new AssertionError("goto should tell how to go on, but was <" + reply + ">");
		checkKeyboard(ctx, "after the longest call");
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> mc.player.getActiveEffects().isEmpty());
		arrivesAndStays(ctx, mcp, end, FEET, LONG_ROW, "over the rest of the row");
	}

	/**
	 * The fire comes to where the player stands, as from the fireball of a blaze: in the middle of a block, and at the end of the row, where
	 * the middle of the body is over the drop and only the edge of the block with the fire holds it up.
	 */
	private static void walksOutOfAFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("effect give @a fire_resistance infinite");
		walksOutOfAFire(ctx, server, mcp, 0.5, 0, LENGTH);
		walksOutOfAFire(ctx, server, mcp, LENGTH + 1.2, LENGTH, 0);
		server.runCommand("effect clear @a");
	}

	private static void walksOutOfAFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, double x, int fire, int target) {
		var ground = new BlockPos(fire, Y, STONE_ROW);
		server.runCommand("setblock " + fire + " " + Y + " " + STONE_ROW + " netherrack");
		fallOnto(ctx, server, x, ground);
		server.runCommand("setblock " + fire + " " + FEET + " " + STONE_ROW + " fire");
		ctx.waitFor(mc -> mc.level.getBlockState(ground.above()).is(Blocks.FIRE));
		arrivesAndStays(ctx, mcp, target, FEET, STONE_ROW, "out of a fire from x=" + x);
		server.runCommand("setblock " + fire + " " + FEET + " " + STONE_ROW + " air");
	}

	private static void walksOffAMagmaBlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var magma = new BlockPos(0, Y, STONE_ROW);
		server.runCommand("setblock 0 " + Y + " " + STONE_ROW + " magma_block");
		ctx.waitFor(mc -> mc.level.getBlockState(magma).is(Blocks.MAGMA_BLOCK));
		fallOnto(ctx, server, 0.5, magma);
		arrivesAndStays(ctx, mcp, LENGTH, FEET, STONE_ROW, "off a magma block");
		row(server, "stone", 0, 0, STONE_ROW);
	}

	/** From the middle of it, and from the edge, where it is the farthest way out. */
	private static void walksOutOfACobweb(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String web = " " + FEET + " " + STONE_ROW + " ";
		for (double x : new double[] {0.5, LENGTH + 1.2}) {
			int block = Math.min((int) x, LENGTH);
			fallOnto(ctx, server, x, new BlockPos(block, Y, STONE_ROW));
			server.runCommand("fill " + block + web + block + web.replace("" + FEET, "" + (FEET + 1)) + "cobweb");
			ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(block, FEET + 1, STONE_ROW)).is(Blocks.COBWEB));
			arrivesAndStays(ctx, mcp, LENGTH - block, FEET, STONE_ROW, "out of a cobweb from x=" + x);
			server.runCommand("fill " + block + web + block + web.replace("" + FEET, "" + (FEET + 1)) + "air");
		}
	}

	/** The player sinks too slowly to come down in time. */
	private static void tellsTheWayOutOfACobwebAboveTheGround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var web = new BlockPos(0, FEET + 2, STONE_ROW);
		String at = web.getX() + "," + web.getY() + "," + web.getZ();
		server.runCommand("item replace entity @a hotbar.0 with iron_sword");
		server.runCommand("setblock " + at.replace(',', ' ') + " cobweb");
		ctx.waitFor(mc -> mc.level.getBlockState(web).is(Blocks.COBWEB) && mc.player.getInventory().getItem(0).is(Items.IRON_SWORD));
		server.runCommand("tp @a 0.5 " + (web.getY() + 0.5) + " " + (STONE_ROW + 0.5));
		ctx.waitFor(mc -> mc.player.getInBlockState().is(Blocks.COBWEB));
		check("ERR NO_PATH | you hang in a cobweb at " + at + " | hint=call break_block there, then call it again", mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)),
			"in a cobweb above the ground");
		String broke = mcp.call(ctx, "break_block", target(web.getX(), web.getY(), web.getZ()));
		if (!broke.startsWith("OK broke=cobweb pos=" + at + " ")) throw new AssertionError("breaking the cobweb around the player: " + broke);
		arrivesAndStays(ctx, mcp, LENGTH, FEET, STONE_ROW, "once the cobweb is gone");
		server.runCommand("clear @a");
	}

	/** Because right after a teleport on the ground the client still has the block that held the player up before, or none for a tick. */
	private static void fallOnto(ClientGameTestContext ctx, TestServerContext server, double x, BlockPos ground) {
		server.runCommand("tp @a " + x + " " + (FEET + 0.5) + " " + (STONE_ROW + 0.5));
		ctx.waitFor(mc -> mc.player.getX() == x && mc.player.getY() == FEET && mc.player.onGround()
			&& mc.player.mainSupportingBlockPos.equals(Optional.of(ground)));
	}

	private static void refusesWhenThePlayerDoesNotComeDown(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		teleport(ctx, server, 0, FEET, STONE_ROW);
		GotoDriver.lift(ctx, server, FEET);
		check("ERR NO_PATH | you are not standing on a floor goto can walk on, with room above it; under you is air"
				+ " | hint=call it again; when that fails too, ask the user to bring you down to the ground",
			mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)), "while the player rises");
		checkKeyboard(ctx, "after waiting in vain for the player to come down");
		server.runCommand("effect clear @a");
	}

	/** The straight way, along a wall, leads around its end beyond the border. The way around the other end is longer, and within it. */
	private static void staysWithinTheBorder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int edge = LENGTH;
		for (int z = -LENGTH; z <= 2; z++) row(server, "stone", 0, edge + 3, z);
		server.runCommand("fill 3 " + FEET + " 0 " + edge + " " + (FEET + 1) + " 0 stone");
		teleport(ctx, server, edge - 1, FEET, 1);
		GotoDriver.border(ctx, server, 2 * edge);
		arrivesAndStays(ctx, mcp, edge - 1, FEET, -1, "to the other side of a wall that ends beyond the border");
		check("ERR NO_PATH | " + (edge + 1) + "," + FEET + ",-1 is beyond the border of the world | hint=call get_surroundings to look around, then pick another target", mcp.call(ctx, "goto", target(edge + 1, FEET, -1)),
			"beyond the border");
		teleport(ctx, server, edge + 1, FEET, -1);
		arrivesAndStays(ctx, mcp, edge - 1, FEET, -1, "from beyond the border");
		GotoDriver.noBorder(ctx, server);
	}

	private static void refusesWhenThePlayerCannotWalk(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		teleport(ctx, server, 0, FEET, STONE_ROW);
		server.runCommand("summon pig 0.5 " + FEET + " " + (STONE_ROW + 0.5) + " {NoAI:1b}");
		server.runCommand("ride @p mount @e[type=pig,limit=1,sort=nearest]");
		ctx.waitFor(mc -> mc.player.isPassenger());
		check("ERR NO_PATH | you are riding something | hint=ask the user to change that, then call it again",
			mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)), "while riding");
		server.runCommand("ride @p dismount");
		server.runCommand("gamemode spectator @a");
		ctx.waitFor(mc -> mc.player.isSpectator());
		check("ERR NO_PATH | you are in spectator mode | hint=ask the user to change that, then call it again",
			mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)), "as a spectator");
	}

	private static void endsWhenThePlayerDies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String hint = " | hint=call respawn";
		server.runCommand("gamemode survival @a");
		teleport(ctx, server, 0, FEET, STONE_ROW);
		var walk = mcp.send("goto", target(LENGTH, FEET, STONE_ROW));
		ctx.waitFor(mc -> mc.player.getX() >= UNDER_WAY);
		server.runCommand("kill @a");
		String died = mcp.await(ctx, "goto", walk);
		checkStart("ERR DEAD | you died while walking at ", died, "when the player dies");
		if (!died.endsWith(hint)) throw new AssertionError("goto should ask for a respawn, but was <" + died + ">");
		check("ERR DEAD | you are dead" + hint, mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)), "when dead");
	}

	/** From the top of a pillar down to a floor far below, which nobody does who would be hurt. */
	private static void dropsFromAnyHeightInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gameMode(ctx, server, GameType.SURVIVAL);
		int bottom = Y - TOWER;
		server.runCommand("fill 0 " + bottom + " " + TOWER_ROW + " " + LENGTH + " " + bottom + " " + TOWER_ROW + " stone");
		server.runCommand("fill 0 " + bottom + " " + TOWER_ROW + " 0 " + Y + " " + TOWER_ROW + " stone");
		teleport(ctx, server, 0, FEET, TOWER_ROW);
		checkStart("ERR NO_PATH | ", mcp.call(ctx, "goto", target(LENGTH, bottom + 1, TOWER_ROW)), "down a tower in survival mode");
		gameMode(ctx, server, GameType.CREATIVE);
		arrivesAndStays(ctx, mcp, LENGTH, bottom + 1, TOWER_ROW, "down a tower in creative mode");
	}

	private static void comesDownWhenThePlayerFlies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gameMode(ctx, server, GameType.CREATIVE);
		for (double above : new double[] {0.3, 6}) {
			fly(ctx, server, FEET + above);
			arrivesAndStays(ctx, mcp, LENGTH, FEET, STONE_ROW, "flying " + above + " blocks above the floor");
		}
		server.runCommand("fill -1 " + Y + " " + (STONE_ROW - 1) + " 1 " + Y + " " + (STONE_ROW + 1) + " lava");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, Y, STONE_ROW)).is(Blocks.LAVA));
		fly(ctx, server, FEET + 6);
		check("ERR NO_PATH | you are not standing on a floor goto can walk on, with room above it; under you is air"
			+ " | hint=call it again; when that fails too, ask the user to bring you down to the ground", mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)), "flying above lava");
		double y = ctx.computeOnClient(mc -> mc.player.getY());
		if (y != FEET + 6) throw new AssertionError("above lava the player should go on flying, but is at y=" + y);
		server.runCommand("fill -1 " + Y + " " + (STONE_ROW - 1) + " 1 " + Y + " " + (STONE_ROW + 1) + " air");
		row(server, "stone", 0, LENGTH, STONE_ROW);
	}

	/** Lets the player fly in one place above the beginning of the row, as after pressing jump twice. */
	private static void fly(ClientGameTestContext ctx, TestServerContext server, double y) {
		server.runCommand("tp @a 0.5 " + (y + 1) + " " + (STONE_ROW + 0.5));
		ctx.waitFor(mc -> mc.player.getX() == 0.5 && mc.player.getZ() == STONE_ROW + 0.5 && mc.player.getY() > FEET && !mc.player.onGround());
		ctx.runOnClient(mc -> {
			mc.player.setPos(0.5, y, STONE_ROW + 0.5);
			mc.player.setDeltaMovement(Vec3.ZERO);
			mc.player.getAbilities().flying = true;
			mc.player.onUpdateAbilities();
		});
		ctx.waitTicks(2);
	}

	private static void checkUnhurt(ClientGameTestContext ctx, String when) {
		boolean unhurt = ctx.computeOnClient(mc -> !mc.player.isOnFire() && mc.player.getHealth() == mc.player.getMaxHealth());
		if (!unhurt) throw new AssertionError("goto " + when + ": the player should not touch the fire");
	}

	private static void arrivesAndStays(ClientGameTestContext ctx, McpTestClient mcp, int x, int y, int z, String when) {
		check("OK pos=" + x + "," + y + "," + z, mcp.call(ctx, "goto", target(x, y, z)), when);
		checkKeyboard(ctx, when);
		ctx.waitTicks(SETTLE_TICKS);
		checkInside(ctx, x, y, z, when);
	}

	private static void row(TestServerContext server, String block, int fromX, int toX, int z) {
		server.runCommand("fill " + fromX + " " + Y + " " + z + " " + toX + " " + Y + " " + z + " " + block);
	}
}
