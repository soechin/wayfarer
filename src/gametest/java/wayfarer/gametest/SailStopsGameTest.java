package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Items;
import wayfarer.client.PauseControls;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.SailScene.check;
import static wayfarer.gametest.SailScene.checkAshore;
import static wayfarer.gametest.SailScene.checkRides;
import static wayfarer.gametest.SailScene.draw;
import static wayfarer.gametest.SailScene.river;
import static wayfarer.gametest.SailScene.sails;
import static wayfarer.gametest.SailScene.sit;

/** When {@code sail} refuses or ends on the way, what a player in a boat does against a mob, and what other tools say to them. */
public class SailStopsGameTest implements FabricClientGameTest {
	private static final String IN_A_BOAT = "you sit in a boat | hint=call sail with x and z of a place on land, which takes you ashore, then call it again";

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
			MobScene.allowMonsters(server);
			MobScene.dropLoot(server, false);
			server.runCommand("gamerule natural_health_regeneration false");
			refusesWithoutABoatOrWater(ctx, server, mcp);
			refusesWithoutAShore(ctx, server, mcp);
			saysWhatIsInTheWayOfTheBoat(ctx, server, mcp);
			saysThatTheyNeedAnotherBoat(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			staysInTheBoatWhenTheTimeIsUp(ctx, server, mcp);
			takesItsBoatAlongLater(ctx, server, mcp);
			saysWhereItsBoatIs(ctx, server, mcp);
			opensNoChestOfABoat(ctx, server, mcp);
			stopsWhenTheBoatIsGone(ctx, server, mcp);
			rowsOnWhenAMobHits(ctx, server, mcp);
			fightsBackInTheBoat(ctx, server, mcp);
			raisesTheShieldInTheBoat(ctx, server, mcp);
		}
	}

	private static void refusesWithoutABoatOrWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(12));
		teleport(ctx, server, 7, FEET, 0);
		carry(ctx, server, 0, List.of("stick"));
		check("ERR NO_ITEM | you carry no boat | hint=call craft for one, such as oak_boat, then call it again", mcp.call(ctx, "sail", target(7, 19)), "without a boat");
		// Somebody else's.
		server.runCommand("summon oak_boat 7 " + (Y + 0.6) + " 5");
		ctx.waitFor(mc -> !SailScene.boats(mc.level.entitiesForRendering()).isEmpty());
		check("ERR NO_ITEM | you carry no boat | hint=call craft for one, such as oak_boat, then call it again", mcp.call(ctx, "sail", target(7, 19)),
			"with a boat that is not the player's");
		draw(ctx, server, Collections.nCopies(8, "########"));
		teleport(ctx, server, 2, FEET, 2);
		carry(ctx, server, 0, List.of("oak_boat"));
		check("ERR NO_PATH | no water was found that you can walk to and that carries a boat: it needs still water 2 blocks wide with nothing on it such as a"
			+ " lily_pad or a mob, and a place to stand beside it that is at most 1 block higher and where nothing such as sugar_cane is in front of you | hint=call goto to a place beside such"
			+ " water, then call it again; when there is none, call make_path with the same target, which digs and places blocks", mcp.call(ctx, "sail", target(7, 7)), "without water");
	}

	private static void refusesWithoutAShore(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> rows = new ArrayList<>(Collections.nCopies(12, "W~~~~~~~~~W"));
		rows.addFirst(" HHHHHHHHH ");
		rows.addLast("WWWWWWWWWWW");
		draw(ctx, server, rows);
		teleport(ctx, server, 5, FEET + 1, 0);
		carry(ctx, server, 0, List.of("oak_boat", "stone_pickaxe"));
		check("ERR NO_PATH | no shore was found where you can get out of a boat nearer to x=5 z=13 than you are: the ground there has to be at most 1 block higher than the water,"
			+ " with 2 blocks of room above it | hint=call goto with the same target, and make_path when goto finds no way", mcp.call(ctx, "sail", target(5, 13)), "to a bank that is too high");
		rows.set(0, "WWWWWWWWWWW");
		draw(ctx, server, rows);
		sit(ctx, server, "oak_boat", 5, 11, "");
		check("ERR NO_PATH | no shore was found where you can get out of the boat: the ground there has to be at most 1 block higher than the water, with 2 blocks of"
			+ " room above it | hint=break_block the top of a bank within your reach, down to the height of the water, then call it again; when none is within your reach, call it with x and z"
			+ " of water beside one first", mcp.call(ctx, "sail", target(5, 13)),
			"in a basin");
		for (int y = FEET + 1; y >= FEET; y--) {
			String broken = mcp.call(ctx, "break_block", BlockScene.target(new BlockPos(5, y, 13)));
			if (!broken.startsWith("OK broke=stone")) throw new AssertionError("the top of the bank should break from the boat: " + broken);
		}
		check("OK pos=5," + FEET + ",13\ngot\n- oak_boat n=1", mcp.call(ctx, "sail", target(5, 13)), "after lowering the bank");
	}

	/** River with more land in front of it and a wall along the bank, so that there is a way to walk to the only place from which they get to the water, at x=7 and z=7. */
	private static List<String> behindAWall() {
		List<String> rows = new ArrayList<>(Collections.nCopies(7, "#".repeat(15)));
		rows.add("WWWWWWW#WWWWWWW");
		rows.addAll(river(12).subList(3, 21));
		return rows;
	}

	/** It gets there once they are on the way already. */
	private static void saysWhatIsInTheWayOfTheBoat(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, behindAWall());
		teleport(ctx, server, 7, FEET, 0);
		carry(ctx, server, 0, List.of("oak_boat"));
		var sailing = mcp.send("sail", target(7, 24));
		ctx.waitFor(mc -> mc.player.getZ() > 2);
		BlockPos cow = new BlockPos(7, Y, 9);
		MobScene.summon(ctx, server, "cow", cow, "NoAI:1b");
		check("ERR STUCK | cow at " + BlockScene.text(cow) + " is in the way of putting your oak_boat onto the water | hint=call it again with the same target; when that fails"
			+ " too, pick another target", mcp.await(ctx, "sail", sailing), "with a cow where the boat would come");
	}

	private static void saysThatTheyNeedAnotherBoat(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, behindAWall());
		teleport(ctx, server, 7, FEET, 0);
		carry(ctx, server, 0, List.of("oak_boat"));
		var sailing = mcp.send("sail", target(7, 24));
		ctx.waitFor(mc -> mc.player.getZ() > 2);
		server.runCommand("clear @a");
		check("ERR NO_ITEM | you no longer carry the oak_boat | hint=call craft for one, such as oak_boat, then call it again", mcp.await(ctx, "sail", sailing),
			"when the boat is gone on the way to the water");
	}

	/** Something takes the boat back all the time, so that it gets on just enough not to count as held up, see {@code RowProgress}. */
	private static void staysInTheBoatWhenTheTimeIsUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(30));
		carry(ctx, server, 0, List.of("stick"));
		sit(ctx, server, "oak_boat", 7, 5, "");
		var sailing = mcp.send("sail", target(7, 37));
		for (int t = 0; !sailing.isDone(); t++) {
			double z = 5 + t / 90.0;
			if (t % 10 == 0) ctx.runOnClient(mc -> SailScene.boats(mc.level.entitiesForRendering()).forEach(boat -> boat.setPos(7, boat.getY(), z)));
			ctx.waitTick();
		}
		String reply = mcp.await(ctx, "sail", sailing);
		checkRides(ctx, true, "when the time is up: " + reply);
		BlockPos at = ctx.computeOnClient(mc -> mc.player.blockPosition());
		int left = 7 - at.getX() + 37 - at.getZ();
		check("OK pos=" + BlockScene.text(at) + " left=" + left + " riding=oak_boat hint=\"call sail again with the same target to go on from there\"", reply, "when the time is up");
		sails(ctx, mcp, target(7, 37), 33, "oak_boat", "after the time was up");
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(25));
		teleport(ctx, server, 7, FEET, 2);
		carry(ctx, server, 0, List.of("oak_boat"));
		var sailing = mcp.send("sail", target(7, 32));
		ctx.waitFor(mc -> mc.player.isPassenger() && mc.player.getZ() > 8);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "sail", sailing);
		GotoDriver.checkKeyboard(ctx, "after a pause in a boat");
		// The boat goes along the edge between two rows of blocks.
		if (!reply.matches("ERR PAUSED \\| the user paused you while sailing to x=7 z=32; you are at [67]," + Y + ",\\d+, in the oak_boat \\| hint=call get_status until .*")) {
			throw new AssertionError("a pause on the way: " + reply);
		}
		checkRides(ctx, true, "after a pause");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		check("ERR NO_PATH | " + IN_A_BOAT, mcp.call(ctx, "goto", target(7, 32)), "goto from the boat");
		check("ERR NOT_ALLOWED | " + IN_A_BOAT.replace(" |", ", and would get off to place a block |"),
			mcp.call(ctx, "place_block", placing(ctx)), "place_block from the boat");
		sails(ctx, mcp, target(7, 32), 28, "oak_boat", "after a pause");
	}

	private static JsonObject placing(ClientGameTestContext ctx) {
		BlockPos beside = ctx.computeOnClient(mc -> mc.player.blockPosition()).offset(2, 0, 0);
		var args = BlockScene.target(beside);
		args.addProperty("block", "oak_planks");
		return args;
	}

	/** A pause right after they have got out, of a boat that they have put there and of one in which they sat already. */
	private static void takesItsBoatAlongLater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (boolean sat : new boolean[] {false, true}) {
			draw(ctx, server, river(12));
			teleport(ctx, server, 7, FEET, 2);
			carry(ctx, server, 0, List.of(sat ? "stick" : "oak_boat"));
			if (sat) sit(ctx, server, "oak_boat", 7, 5, "");
			String reply = pausedOnTheShore(ctx, mcp);
			// Its middle is where two rows of blocks of water meet.
			if (!reply.matches("ERR PAUSED \\| .*, and your oak_boat at \\d,\\d+,1[34] stays on the water until you call sail again \\| hint=.*")) throw new AssertionError("a pause on the shore: " + reply);
			sails(ctx, mcp, target(7, 19), 15, "oak_boat", "after a pause on the shore, sat=" + sat);
		}
		draw(ctx, server, river(12));
		carry(ctx, server, 0, List.of("stick"));
		sit(ctx, server, "oak_chest_boat", 7, 5, "");
		String reply = pausedOnTheShore(ctx, mcp);
		if (!reply.matches("ERR PAUSED \\| .*, and the oak_chest_boat at \\d,\\d+,1[34] stays there: there may be something in its chest \\| hint=.*")) {
			throw new AssertionError("a pause beside a boat that they leave there: " + reply);
		}
	}

	/** Over a river 12 blocks wide. */
	private static String pausedOnTheShore(ClientGameTestContext ctx, McpTestClient mcp) {
		var sailing = mcp.send("sail", target(7, 19));
		ctx.waitFor(mc -> mc.player.isPassenger());
		ctx.waitFor(mc -> !mc.player.isPassenger());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "sail", sailing);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		return reply;
	}

	/** Broken but not picked up yet when the pause comes, and out of reach in the middle of the river. */
	private static void saysWhereItsBoatIs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(12));
		teleport(ctx, server, 7, FEET, 2);
		carry(ctx, server, 0, List.of("oak_boat"));
		var sailing = mcp.send("sail", target(7, 19));
		ctx.waitFor(mc -> mc.player.isPassenger());
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(ItemEntity.class, mc.player.getBoundingBox().inflate(8)).isEmpty());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "sail", sailing);
		if (!reply.matches("ERR PAUSED \\| .*, and your oak_boat is an item at \\d,\\d+,1[2-5] that you have not picked up yet; when that is on land, call goto there to pick it up, otherwise call craft for another one \\| hint=.*")) throw new AssertionError("a pause before the boat is picked up: " + reply);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();

		draw(ctx, server, river(25));
		teleport(ctx, server, 7, FEET, 2);
		carry(ctx, server, 0, List.of("oak_boat"));
		sailing = mcp.send("sail", target(7, 32));
		ctx.waitFor(mc -> mc.player.isPassenger() && mc.player.getZ() > 8);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		mcp.await(ctx, "sail", sailing);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		server.runCommand("ride @p dismount");
		teleport(ctx, server, 7, FEET, 0);
		String at = ctx.computeOnClient(mc -> BlockScene.text(SailScene.boats(mc.level.entitiesForRendering()).getFirst().blockPosition()));
		check("ERR NO_ITEM | you carry no boat, and your oak_boat at " + at + " is of no use: you do not get to it from here | hint=when there is land right beside that boat, call goto"
			+ " there, then call it again; when there is none, call craft for one, such as oak_boat, then call it again", mcp.call(ctx, "sail", target(7, 32)), "with the boat in the middle of the river");
	}

	/** Vanilla: a click on a chest boat in which somebody sits opens its chest ({@code AbstractChestBoat.interact}). */
	private static void opensNoChestOfABoat(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, behindAWall());
		teleport(ctx, server, 7, FEET, 7);
		carry(ctx, server, 0, List.of("oak_chest_boat"));
		var sailing = mcp.send("sail", target(7, 24));
		ctx.waitFor(mc -> mc.player.isPassenger());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		mcp.await(ctx, "sail", sailing);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		server.runCommand("ride @p dismount");
		server.runCommand("tp @e[type=oak_chest_boat] 7.5 " + (Y + 0.6) + " 9.3");
		server.runCommand("summon pig 1 " + FEET + " 1 {NoAI:1b}");
		teleport(ctx, server, 7, FEET, 0);
		sailing = mcp.send("sail", target(7, 24));
		ctx.waitFor(mc -> mc.player.getZ() > 2);
		server.runCommand("ride @e[type=pig,limit=1] mount @e[type=oak_chest_boat,limit=1]");
		check("ERR STUCK | you did not get into the oak_chest_boat at 7," + Y + ",9, because somebody else sits in it | hint=call it again with the same target; when that fails too,"
			+ " pick another target", mcp.await(ctx, "sail", sailing), "with a pig that was quicker");
		checkNoScreen(ctx, "with a pig that was quicker");
		check("ERR NO_ITEM | you carry no boat, and your oak_chest_boat at 7," + Y + ",9 is of no use: somebody else sits in it | hint=call craft for one, such as oak_boat, then call it"
			+ " again", mcp.call(ctx, "sail", target(7, 24)), "with a pig in the boat");
		checkNoScreen(ctx, "with a pig in the boat");
	}

	private static void checkNoScreen(ClientGameTestContext ctx, String when) {
		if (ctx.computeOnClient(mc -> mc.gui.screen() != null)) throw new AssertionError(when + ": no screen should be open");
	}

	private static void stopsWhenTheBoatIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(25));
		teleport(ctx, server, 7, FEET, 2);
		carry(ctx, server, 0, List.of("oak_boat"));
		var sailing = mcp.send("sail", target(7, 32));
		ctx.waitFor(mc -> mc.player.isPassenger() && mc.player.getZ() > 8);
		server.runCommand("kill @e[type=oak_boat]");
		String reply = mcp.await(ctx, "sail", sailing);
		if (!reply.matches("ERR STUCK \\| your boat is gone, such as broken; you are at [67]," + Y + ",\\d+ \\| hint=call goto, which swims to the shore when you are in the water")) {
			throw new AssertionError("without the boat: " + reply);
		}
	}

	private static void rowsOnWhenAMobHits(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(25));
		teleport(ctx, server, 7, FEET, 2);
		carry(ctx, server, 0, List.of("oak_boat"));
		var sailing = mcp.send("sail", target(7, 32));
		ctx.waitFor(mc -> mc.player.isPassenger() && mc.player.getZ() > 8);
		MobScene.summon(ctx, server, "husk", new BlockPos(1, Y, 9), "NoAI:1b");
		server.runCommand("damage @p 1 mob_attack by @e[type=husk,limit=1]");
		checkAshore(ctx, "oak_boat", 28, target(7, 32), mcp.await(ctx, "sail", sailing), "with a mob on the way");
	}

	/** While the AI thinks. */
	private static void fightsBackInTheBoat(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(12));
		carry(ctx, server, 0, List.of("stick", "stone_sword"));
		sit(ctx, server, "oak_boat", 7, 5, "");
		MobScene.summon(ctx, server, "husk", new BlockPos(7, Y, 6), "NoAI:1b");
		server.runCommand("damage @p 1 mob_attack by @e[type=husk,limit=1]");
		ctx.waitFor(mc -> mc.player.hurtTime > 0);
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(8)).isEmpty(), 400);
		String told = mcp.call(ctx, "get_status");
		if (!told.contains("\n- attacked by=husk killed=husk with=stone_sword ")) throw new AssertionError("they should have killed the husk from the boat: " + told);
		checkRides(ctx, true, "after a fight");
	}

	/** Against the arrows of a skeleton on the shore, which has no will of its own. */
	private static void raisesTheShieldInTheBoat(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(12));
		carry(ctx, server, 0, List.of("stick"));
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
		sit(ctx, server, "oak_boat", 7, 5, "");
		BlockPos shore = new BlockPos(7, FEET, 16);
		MobScene.summon(ctx, server, "skeleton", shore, "NoAI:1b,equipment:{mainhand:{id:bow}}");
		float before = ctx.computeOnClient(mc -> mc.player.getHealth());
		for (int t = 1; t <= 3 * 40; t++) {
			int now = t % 40;
			server.runOnServer(s -> MobScene.archers(s, shore).forEach(archer -> {
				if (now == 20) {
					archer.setAggressive(true);
					archer.startUsingItem(InteractionHand.MAIN_HAND);
				} else if (now == 0) {
					MobScene.loose(archer, BlockScene.player(s));
				}
			}));
			ctx.waitTick();
		}
		ctx.waitTicks(20);
		float after = ctx.computeOnClient(mc -> mc.player.getHealth());
		int hits = ctx.computeOnClient(mc -> mc.player.getOffhandItem().getDamageValue());
		if (after != before || hits == 0) throw new AssertionError("the shield should have taken the arrows, but its damage is " + hits + ", and the health went from " + before + " to " + after);
		checkRides(ctx, true, "behind the shield");
		String told = mcp.call(ctx, "get_status");
		if (!told.contains("\n- attacked by=skeleton fought=false hint=\"you do not fight this one now, and what you were doing went on; when it keeps hurting you, go away from it"
			+ " with sail\"") || told.contains("fighting=")) throw new AssertionError("no fight begins with one that they cannot hit from the boat: " + told);
	}
}
