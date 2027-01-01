package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.PauseControls;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Nearby;

import java.util.List;
import java.util.function.Predicate;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.GotoDriver.target;

/** Long work puts in order what it would leave half done and ends when another player goes to bed or a mob attacks them near, and the AI hears why. */
public class InterruptGameTest implements FabricClientGameTest {
	/** Beside the floor on which the player works, and near enough to hear of it when somebody is attacked there. */
	private static final BlockPos FRIEND = new BlockPos(-20, FEET, 0);
	private static final BlockPos BED = FRIEND.south();
	private static final BlockPos MOB = FRIEND.north(2);
	private static final String IN_BED = "\nevents\n- player_to_bed name=Alex sleeping=1 needed=2 hint=\"the night passes as soon as needed= players sleep; to be one of them, call sleep\"";
	private static final String FIRST = "stopped=event hint=\"decide first what to do about what has happened; to go on, ";
	private static final String COLUMN = "oak_planks at=0,251..259,0";
	/** Vanilla: midnight of the first day, and how long a day is. */
	private static final int MIDNIGHT = 18_000;
	private static final int DAY = 24_000;

	private int night;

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
			MobScene.allowMonsters(server);
			build(ctx, server, -10, 0);
			server.runCommand("fill -22 " + Y + " -3 -18 " + Y + " 3 stone");
			placeAsGenerated(ctx, server, BED, "red_bed[facing=south,part=foot]");
			placeAsGenerated(ctx, server, BED.south(), "red_bed[facing=south,part=head]");
			Friend alex = Friend.joins(ctx, server, "Alex", FRIEND);
			// That Alex has joined.
			mcp.call(ctx, "get_status");
			endsAWalk(ctx, server, mcp, alex);
			doesNotBeginBeforeTheAiKnows(ctx, server, mcp, alex);
			shortWorkGoesOn(ctx, server, mcp, alex);
			closesTheDoorFirst(ctx, server, mcp, alex);
			endsTheWayToOre(ctx, server, mcp, alex);
			endsAPath(ctx, server, mcp, alex);
			endsMining(ctx, server, mcp, alex);
			digsWhatItHasLeftInTheAir(ctx, server, mcp, alex);
			forgetsWhatIsOverAfterAPause(ctx, server, mcp, alex);
			comesDownWhenAMobAttacks(ctx, server, mcp, alex);
			takesAFallForNoBusinessOfTheAi(ctx, server, mcp, alex);
			hearsWhoStillWaitsInBedAfterGettingUp(ctx, server, mcp, alex);
			rowsAwayFromASkeletonFirst(ctx, server, mcp, alex);
		}
	}

	/** The floor with nothing on it, the player at that place, and Alex beside the bed: the scene before has brought both to the same place. */
	private static void begin(ClientGameTestContext ctx, TestServerContext server, Friend alex, int x, int z) {
		build(ctx, server, x, z);
		alex.goes(server, FRIEND);
		ctx.waitFor(mc -> alex.seen(mc.level.players()) instanceof Player there && there.blockPosition().equals(FRIEND));
	}

	/** Another night, in which Alex goes to bed. */
	private void goesToBed(TestServerContext server, Friend alex) {
		night++;
		server.runCommand("time set " + (MIDNIGHT + night * DAY));
		alex.liesDown(server, BED);
	}

	/** Calls the tool, lets Alex go to bed once the player has come so far, and answers the reply. */
	private String whileAlexGoesToBed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex, String tool, JsonObject args, Predicate<Minecraft> soFar) {
		var call = mcp.send(tool, args);
		while (!call.isDone() && !ctx.computeOnClient(soFar::test)) ctx.waitTick();
		goesToBed(server, alex);
		return mcp.await(ctx, tool, call);
	}

	private void endsAWalk(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		String reply = whileAlexGoesToBed(ctx, server, mcp, alex, "goto", target(10, FEET, 0), mc -> mc.player.getX() > -7);
		BlockPos at = here(ctx);
		check("OK pos=" + text(at) + " left=" + (10 - at.getX()) + " " + FIRST + "call goto again with the same target to go on from there\"" + IN_BED, reply, "on a walk");
		// Measured: about 4 blocks, for the half second until it is clear who lies in bed.
		if (at.getX() > 3) throw new AssertionError("the walk should end soon, but the player is at " + text(at));
		String before = "ERR INTERRUPTED | this call was sent before you knew of this: player_to_bed name=Alex sleeping=1 needed=2 | hint=read the events in the replies"
			+ " before this one, decide what to do now, and call again what you still need";
		check(before, mcp.callNext(ctx, "goto", target(10, FEET, 0)), "the next walk, which was sent with the first");
		check(before, mcp.callNext(ctx, "break_block", BlockScene.target(at.below())), "a short call that was sent with them");
		check("OK pos=10," + FEET + ",0", mcp.call(ctx, "goto", target(10, FEET, 0)), "a walk once the AI has thought");
	}

	private void doesNotBeginBeforeTheAiKnows(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		goesToBed(server, alex);
		waitUntilKnown(ctx);
		check("ERR INTERRUPTED | before you begin with walking to -10," + FEET + ",0, decide about this: player_to_bed name=Alex sleeping=1 needed=2"
			+ " | hint=the night passes as soon as needed= players sleep; to be one of them, call sleep; otherwise call it again",
			mcp.call(ctx, "goto", target(-10, FEET, 0)), "a walk after somebody went to bed");
		check("OK pos=-10," + FEET + ",0", mcp.call(ctx, "goto", target(-10, FEET, 0)), "the same again");
	}

	private void shortWorkGoesOn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		goesToBed(server, alex);
		waitUntilKnown(ctx);
		carry(ctx, server, 0, List.of("dirt 2"));
		JsonObject args = BlockScene.target(new BlockPos(-10, FEET, 2));
		args.addProperty("block", "dirt");
		String reply = mcp.call(ctx, "place_block", args);
		if (!reply.startsWith("OK ") || !reply.endsWith(IN_BED)) throw new AssertionError("a short call brings the news, but was <" + reply + ">");
		// Who gets up and lies down again in the same night is not told again.
		alex.liesDown(server, BED);
		waitUntilKnown(ctx);
		if (mcp.call(ctx, "get_status").contains("player_to_bed")) throw new AssertionError("it should be told once in a night");
	}

	/** The door is in a wall across the floor, and the way to it is so short that Alex goes to bed while the player opens it or goes through. */
	private void closesTheDoorFirst(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		begin(ctx, server, alex, -10, 0);
		BuildScene.fill(ctx, server, new BlockPos(-6, FEET, -BuildScene.SIDE), new BlockPos(-6, FEET + 2, BuildScene.SIDE), "stone");
		BlockPos door = new BlockPos(-6, FEET, 0);
		placeDoor(ctx, server, door, "oak_door", "facing=east");
		String reply = whileAlexGoesToBed(ctx, server, mcp, alex, "goto", target(10, FEET, 0),
			mc -> mc.level.getBlockState(door).getValue(DoorBlock.OPEN));
		BlockPos at = here(ctx);
		check("OK pos=" + text(at) + " left=" + (10 - at.getX()) + " " + FIRST + "call goto again with the same target to go on from there\"" + IN_BED, reply, "through a door");
		if (ctx.computeOnClient(mc -> mc.level.getBlockState(door).getValue(DoorBlock.OPEN))) throw new AssertionError("the door should be closed again");
		if (at.getX() <= door.getX()) throw new AssertionError("the player should be behind the door, but is at " + text(at));
	}

	/** Through a wall of stone that fills the floor, to ore at its other end. */
	private void endsTheWayToOre(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		begin(ctx, server, alex, -10, 0);
		BuildScene.fill(ctx, server, new BlockPos(-8, FEET, -BuildScene.SIDE), new BlockPos(12, FEET + 4, BuildScene.SIDE), "stone");
		BlockPos ore = new BlockPos(10, FEET + 1, 0);
		placeAsGenerated(ctx, server, ore, "iron_ore");
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		JsonObject args = BlockScene.target(ore);
		args.addProperty("count", 1);
		String reply = whileAlexGoesToBed(ctx, server, mcp, alex, "mine", args, mc -> mc.player.getX() > -6);
		BlockPos at = here(ctx);
		check("ERR NOT_MINED | could not mine any iron_ore: something has happened that you decide about first; you are at " + text(at) + ", and the nearest iron_ore is "
			+ (ore.getX() - at.getX()) + " blocks away at " + text(ore) + "; player_to_bed name=Alex sleeping=1 needed=2 | hint=decide first what to do about what has happened; to go on, call mine"
			+ " again with the same x, y, z and count; it goes on from where you are now", reply, "on the way to ore");
		if (at.getX() > 3) throw new AssertionError("the way to ore should end soon, but the player is at " + text(at));
	}

	/** Through the same wall. */
	private void endsAPath(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		begin(ctx, server, alex, -10, 0);
		BuildScene.fill(ctx, server, new BlockPos(-8, FEET, -BuildScene.SIDE), new BlockPos(12, FEET + 4, BuildScene.SIDE), "stone");
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 64"));
		String reply = whileAlexGoesToBed(ctx, server, mcp, alex, "make_path", target(10, FEET, 0), mc -> mc.player.getX() > -6);
		BlockPos at = here(ctx);
		if (!reply.startsWith("OK pos=" + text(at) + " left=") || !reply.endsWith(" " + FIRST + "call make_path again with the same target\"" + IN_BED) || at.getX() > 3) {
			throw new AssertionError("a path should end soon, but was <" + reply + ">");
		}
	}

	/** From where that path has ended. */
	private void endsMining(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		JsonObject args = new JsonObject();
		args.addProperty("block", "stone");
		args.addProperty("count", 60);
		BlockPos begins = here(ctx);
		String reply = whileAlexGoesToBed(ctx, server, mcp, alex, "mine", args, mc -> BlockScene.count(mc.player, "cobblestone") >= 70);
		if (!reply.startsWith("OK mined=stone n=") || !reply.contains(" stopped=event pos=") || !reply.contains(FIRST.substring("stopped=event ".length()) + "call mine again with the same block\"")
			|| !reply.endsWith(IN_BED)) {
			throw new AssertionError("mining from " + text(begins) + " should end soon, but was <" + reply + ">");
		}
	}

	/** A high wall, which the player digs away from a pillar, and below from the ground. */
	private void digsWhatItHasLeftInTheAir(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		begin(ctx, server, alex, 0, -4);
		BuildScene.fill(ctx, server, new BlockPos(-4, FEET, 0), new BlockPos(4, FEET + 10, 0), "dirt");
		carry(ctx, server, 0, List.of("dirt 5"));
		JsonObject args = new JsonObject();
		args.addProperty("x1", -4);
		args.addProperty("z1", -1);
		args.addProperty("x2", 4);
		args.addProperty("z2", 1);
		args.addProperty("floor_y", Y);
		args.addProperty("height", 11);
		String reply = whileAlexGoesToBed(ctx, server, mcp, alex, "level_ground", args, mc -> mc.player.getY() > FEET + 3 && BlockScene.count(mc.player, "dirt") > 8);
		if (!reply.startsWith("OK dug=") || !reply.contains(" stopped=event ") || !reply.endsWith(IN_BED) || reply.contains("helper_blocks")) {
			throw new AssertionError("leveling should end soon and leave no helper block, but was <" + reply + ">");
		}
		if (here(ctx).getY() != FEET) throw new AssertionError("the player should have come down, but is at " + text(here(ctx)));
		List<String> wrong = server.computeOnServer(s -> BlockPos.betweenClosedStream(-BuildScene.SIDE, FEET, -BuildScene.SIDE, BuildScene.SIDE, FEET + 18, BuildScene.SIDE)
			.filter(pos -> !s.overworld().isEmptyBlock(pos) && (pos.getZ() != 0 || s.overworld().isEmptyBlock(pos.below()))).map(BlockScene::text).toList());
		if (!wrong.isEmpty()) throw new AssertionError("helper blocks, or a part of the wall up in the air: " + wrong);
	}

	/** The pause ends the work while the player still comes down from the pillar. */
	private void forgetsWhatIsOverAfterAPause(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		begin(ctx, server, alex, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 9", "dirt 12"));
		var call = mcp.send("build", BuildScene.blocks(COLUMN));
		while (!call.isDone() && ctx.computeOnClient(mc -> mc.player.getY() < FEET + 3)) ctx.waitTick();
		goesToBed(server, alex);
		waitUntilKnown(ctx);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "build", call);
		if (!reply.startsWith("ERR PAUSED | the user paused you while building")) throw new AssertionError("the pause should end the work, but was <" + reply + ">");
		alex.getsUp(server);
		waitUntilKnown(ctx);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		begin(ctx, server, alex, 0, -3);
		check("OK pos=10," + FEET + ",0", mcp.call(ctx, "goto", target(10, FEET, 0)), "a walk after Alex has got up");
	}

	/** The player stands high up on a pillar to build a column. The blow pushes Alex a little, and some of their health can be back by the time of the reply. The next call has the same, and the one after the next hit in this fight goes on to the end. */
	private static void comesDownWhenAMobAttacks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		begin(ctx, server, alex, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 9", "dirt 12"));
		MobScene.summon(ctx, server, "zombie", MOB, "NoAI:1b,Silent:1b");
		JsonObject column = BuildScene.blocks(COLUMN);
		var call = mcp.send("build", column);
		while (!call.isDone() && ctx.computeOnClient(mc -> mc.player.getY() < FEET + 3)) ctx.waitTick();
		alex.isHurt(server, MOB);
		String reply = mcp.await(ctx, "build", call);
		if (!reply.matches("(?s)OK built=\\d left=\\d stopped=event pos=\\S+ hint=\"decide first what to do about what has happened; to go on, call build again with the same arguments\"\n"
			+ "left\n- oak_planks .*\nevents\n- player_attacked name=Alex by=zombie pos=-20," + FEET + ",\\d dir=w dist=\\d+ health=\\d+/20 hint=\"to help them, call attack with that mob\"")) {
			throw new AssertionError("building should end soon, but was <" + reply + ">");
		}
		if (here(ctx).getY() != FEET) throw new AssertionError("the player should have come down, but is at " + text(here(ctx)));
		if (server.computeOnServer(s -> BlockPos.betweenClosedStream(-12, FEET, -12, 12, FEET + 12, 12).anyMatch(pos -> BlockSurroundings.id(s.overworld().getBlockState(pos)).equals("dirt")))) throw new AssertionError("the pillar should be gone");

		call = mcp.send("build", column);
		while (!call.isDone() && ctx.computeOnClient(mc -> mc.player.getY() < FEET + 3)) ctx.waitTick();
		alex.isHurt(server, MOB);
		reply = mcp.await(ctx, "build", call);
		if (!reply.matches("OK built=\\d pos=\\S+")) throw new AssertionError("another hit in the same fight should not end the work, but was <" + reply + ">");
		MobScene.removeMobs(ctx, server);
	}

	private static void takesAFallForNoBusinessOfTheAi(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		begin(ctx, server, alex, -10, 0);
		var call = mcp.send("goto", target(10, FEET, 0));
		while (!call.isDone() && ctx.computeOnClient(mc -> mc.player.getX() < -7)) ctx.waitTick();
		alex.isHurt(server, null);
		check("OK pos=10," + FEET + ",0", mcp.await(ctx, "goto", call), "while somebody falls");
	}

	/** Alex lies down while the player lies in bed, and with a third one in the game the night does not pass. */
	private void hearsWhoStillWaitsInBedAfterGettingUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		begin(ctx, server, alex, 0, -3);
		Friend sam = Friend.joins(ctx, server, "Sam", FRIEND.west());
		BlockPos own = new BlockPos(0, FEET, 0);
		placeAsGenerated(ctx, server, own, "red_bed[facing=south,part=foot]");
		placeAsGenerated(ctx, server, own.south(), "red_bed[facing=south,part=head]");
		// That Sam has joined.
		mcp.call(ctx, "get_status");
		night++;
		server.runCommand("time set " + (MIDNIGHT + night * DAY));
		ctx.waitFor(mc -> mc.level.isDarkOutside());
		var call = mcp.send("sleep", BlockScene.target(own));
		while (!call.isDone() && !ctx.computeOnClient(mc -> mc.player.isSleeping())) ctx.waitTick();
		alex.liesDown(server, BED);
		waitUntilKnown(ctx);
		mcp.cancelLast();
		mcp.await(ctx, "sleep", call);
		waitUntilKnown(ctx);
		String told = mcp.call(ctx, "get_status");
		if (!told.endsWith("\n- player_to_bed name=Alex sleeping=1 needed=3 hint=\"the night passes as soon as needed= players sleep; to be one of them, call sleep\"")) {
			throw new AssertionError("whoever gets up should hear of the one who still waits in bed, but was <" + told + ">");
		}
		alex.getsUp(server);
		sam.leaves(ctx, server);
		mcp.call(ctx, "get_status");
	}

	/** The skeleton stands on the bank of a river on which the player rows past it when a zombie hits Alex. */
	private static void rowsAwayFromASkeletonFirst(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		alex.goes(server, FRIEND);
		SailScene.draw(ctx, server, SailScene.river(30));
		carry(ctx, server, 0, List.of("stick"));
		MobScene.summon(ctx, server, "zombie", MOB, "NoAI:1b,Silent:1b");
		SailScene.sit(ctx, server, "oak_boat", 7, 5, "");
		BlockPos bank = new BlockPos(0, FEET, 10);
		MobScene.summon(ctx, server, "skeleton", bank, "NoAI:1b,Silent:1b,equipment:{mainhand:{id:bow}}");
		MobScene.anger(ctx, server, bank);
		// The fight of the scene before is over by then, so that this is another one.
		ctx.waitTicks(CombatTracker.RESET_COMBAT_STATUS_TIME);
		var call = mcp.send("sail", GotoDriver.target(7, 34));
		while (!call.isDone() && ctx.computeOnClient(mc -> mc.player.getZ() < 8)) ctx.waitTick();
		alex.isHurt(server, MOB);
		String reply = mcp.await(ctx, "sail", call);
		if (!reply.contains(" riding=oak_boat " + FIRST + "call sail again with the same target to go on from there\"") || !reply.contains("\n- player_attacked name=Alex by=zombie ")) {
			throw new AssertionError("the trip should end on the river, but was <" + reply + ">");
		}
		if (ctx.computeOnClient(mc -> mc.player.position().distanceTo(Vec3.atBottomCenterOf(bank))) < Nearby.RADIUS) {
			throw new AssertionError("the boat should not stop where the skeleton shoots at them, but is at " + text(here(ctx)));
		}
	}

	/** Longer than it takes until it is clear who lies in bed. */
	private static void waitUntilKnown(ClientGameTestContext ctx) {
		ctx.waitTicks(20);
	}

	private static BlockPos here(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> mc.player.blockPosition());
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
