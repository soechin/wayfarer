package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;
import wayfarer.core.attacking.FightProgress;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.inTheInventory;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.standAt;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.MobScene.BEHIND;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.anger;
import static wayfarer.gametest.MobScene.dropLoot;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;
import static wayfarer.gametest.MobScene.widen;

/**
 * The player fights back by themselves when a mob attacks them while the AI does something or thinks. In all but the first scenario the mob has no AI:
 * it does nothing, and the server says when it hurts the player.
 */
public class DefenseGameTest implements FabricClientGameTest {
	/** Beside the player and away from the mobs. It takes a bare hand more than 7 seconds to break stone, so a fight comes in between. */
	private static final BlockPos STONE = new BlockPos(2, FEET + 1, 0);
	private static final String NOT_FOUGHT = "attacked by=iron_golem fought=false hint=\"you do not fight this one now, and what you were doing went on; when it"
		+ " keeps hurting you, go away from it with goto\"";
	private static final String STONE_TEXT = text(STONE);
	/** Where nothing is in reach, but close enough to be waited for. */
	private static final BlockPos AWAY = FLOOR.south(3);
	private static final BlockPos TARGET = new BlockPos(-2, FEET, 0);
	/** What the player takes many minutes to kill, so that the fight goes on. */
	private static final String STURDY = "NoAI:1b,Health:1000f,attributes:[{id:max_health,base:1000}]";
	/** Longer than a fight with these husks takes. */
	private static final int FIGHT_TICKS = 400;
	/** Longer than the AI may think. */
	private static final int THOUGHT_TICKS = 601;
	/** Derived: to slide down half a block and fall 4 takes 15. */
	private static final int SLIDING_TICKS = 40;
	private static final String INTERRUPTED = "ERR ATTACKED | a mob attacked you while breaking stone at " + STONE_TEXT + "; you are fighting it off"
		+ " | hint=call get_status until it no longer says fighting=true or escaping=true, then call get_surroundings and go on";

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
			allowMonsters(server);
			dropLoot(server, false);
			widen(ctx, server);
			// The replies tell the health.
			server.runCommand("gamerule natural_health_regeneration false");
			fightsAndTellsTheAi(ctx, server, mcp);
			// A mob without AI does not follow a player who is pushed away from it.
			server.runCommand("attribute @p knockback_resistance base set 1");
			stopsWhenPaused(ctx, server, mcp);
			goesOnWhenNoMobAttacks(ctx, server, mcp);
			fightsAMobBesideOneThatTheySpare(ctx, server, mcp);
			goesOnAlthoughAnArrowHits(ctx, server, mcp);
			goesOnWithAnAttack(ctx, server, mcp);
			letsTheAiGetAway(ctx, server, mcp);
			for (String kind : List.of("blaze", "ghast")) letsTheAiGetAwayFromWhatShoots(ctx, server, mcp, kind);
			tellsTheHealthThatIsLeft(ctx, server, mcp);
			hitsASlimeBeforeItTouchesThem(ctx, server, mcp);
			leavesASlimeAloneInCreativeMode(ctx, server, mcp);
			leavesAPiglinInPeaceWhenInGold(ctx, server, mcp);
			goesOnUntilItIsOver(ctx, server, mcp);
			stopsWhileTheGameIsFrozen(ctx, server, mcp);
			stepsBackFromTheEdge(ctx, server, mcp);
			fightsWhileTheAiThinks(ctx, server, mcp);
			fightsBehindAScreen(ctx, server, mcp);
			lowersTheShieldBehindAScreen(ctx, server, mcp);
			leavesTheShieldDown(ctx, server, mcp, "vindicator", "equipment:{mainhand:{id:iron_axe}}");
			leavesTheShieldDown(ctx, server, mcp, "slime", "Size:1");
			leavesTheOffHandAloneWithoutAShield(ctx, server, mcp);
			picksUpWhatAMobHasDropped(ctx, server, mcp);
			tellsOfAMobThatDiesByItself(ctx, server, mcp);
			swimsAshoreWhenAttackedInWater(ctx, server, mcp);
			turnsToTheMobOnALadder(ctx, server, mcp);
			letsGoOfALadderOnlyNearAFloor(ctx, server, mcp);
			leavesThePlayerAlone(ctx, server, mcp);
			tellsWithEveryReplyThatTakesNoAction(ctx, server, mcp);
			tellsWhenThePlayerIsInAnotherDimension(ctx, server, mcp);
			tellsWhenThePlayerIsBackToLife(ctx, server, mcp);
		}
	}

	private static void fightsAndTellsTheAi(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var digging = dig(ctx, server, mcp, List.of("cobblestone", "stone_sword"));
		summon(ctx, server, "husk", BEHIND, "IsBaby:0b");
		check(INTERRUPTED, mcp.await(ctx, "break_block", digging), "a call during which a husk comes");
		check("ERR ATTACKED | you are fighting off husk | hint=call get_status until it no longer says fighting=true or escaping=true, then call get_surroundings and go on",
			mcp.call(ctx, "goto", target(TARGET)), "a call during the fight");
		checkEnd("attacked by=husk fighting=true", mcp.call(ctx, "get_surroundings"), "a look during the fight");
		awaitKeyboard(ctx);
		check("ERR ATTACKED | you have been attacked by husk | hint=call get_status to see how it went, then go on", mcp.call(ctx, "goto", target(TARGET)),
			"a call after the fight");
		String told = mcp.call(ctx, "get_status");
		if (!told.matches("(?s).*\n- attacked by=husk killed=husk with=stone_sword health=\\S+")) throw new AssertionError("a look after the fight: " + told);
		check("ERR ATTACKED | you have been attacked by husk, and this call was sent before you knew how that went"
			+ " | hint=read the events in the replies before this one, decide what to do now, and call again what you still need",
			mcp.callNext(ctx, "goto", target(TARGET)), "a call that was sent together with the look");
		check("OK pos=" + text(TARGET), mcp.call(ctx, "goto", target(TARGET)), "a call after that");
		reset(ctx, server);
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var digging = dig(ctx, server, mcp, List.of());
		summon(ctx, server, "husk", AWAY, "NoAI:1b");
		hurt(ctx, server, "husk");
		check(INTERRUPTED, mcp.await(ctx, "break_block", digging), "a call during which a husk hurts the player");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTicks(2);
		GotoDriver.checkKeyboard(ctx, "after pausing during a fight");
		checkEnd("attacked by=husk stopped=paused with=none health=19", mcp.call(ctx, "get_status"), "after pausing during a fight");
		// Without the husk, which has only just hurt the player, so that they would fight on.
		reset(ctx, server);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** Neither a cactus nor a mob that they do not fight keeps the player from what they do. */
	private static void goesOnWhenNoMobAttacks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var digging = dig(ctx, server, mcp, List.of());
		server.runCommand("damage @p 1 cactus");
		ctx.waitTicks(20);
		summon(ctx, server, "iron_golem", AWAY, "NoAI:1b");
		hurt(ctx, server, "iron_golem");
		String broken = mcp.await(ctx, "break_block", digging);
		if (!broken.startsWith("OK broke=stone ")) throw new AssertionError("a call during which a golem attacks: " + broken);
		checkEnd(NOT_FOUGHT, broken, "a call during which a golem attacks");
		reset(ctx, server);
	}

	/** The golem hurts them first, and the husk is about to before a hit of the golem no longer counts as an attack. */
	private static void fightsAMobBesideOneThatTheySpare(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		mcp.call(ctx, "get_status");
		summon(ctx, server, "iron_golem", AWAY, "NoAI:1b");
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		hurt(ctx, server, "iron_golem");
		anger(ctx, server, FLOOR);
		ctx.waitTicks(2);
		if (ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput)) throw new AssertionError("the player should fight the husk although a golem has hurt them");
		awaitKeyboard(ctx);
		checkEnd(NOT_FOUGHT + "\n- attacked by=husk killed=husk with=stone_sword health=19", mcp.call(ctx, "get_status"),
			"a look after a fight beside a golem");
		reset(ctx, server);
	}

	/** The husk is out of reach, but near enough to be waited for, as one that was pushed away. */
	private static void goesOnAlthoughAnArrowHits(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var digging = dig(ctx, server, mcp, List.of());
		summon(ctx, server, "husk", AWAY, "NoAI:1b");
		hurt(ctx, server, "husk");
		check(INTERRUPTED, mcp.await(ctx, "break_block", digging), "a call during which a husk hurts the player");
		server.runCommand("summon arrow 2.5 " + FEET + " 5.5");
		// Vanilla: for half a second after a hit, another one as weak does nothing.
		ctx.waitTicks(20);
		server.runCommand("damage @p 1 arrow by @e[type=arrow,limit=1] from @e[type=husk,limit=1]");
		ctx.waitFor(mc -> mc.player.getHealth() == mc.player.getMaxHealth() - 2);
		ctx.waitTicks(2);
		if (ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput)) throw new AssertionError("the fight should go on although an arrow hits");
		reset(ctx, server);
		awaitKeyboard(ctx);
		mcp.call(ctx, "get_status");
	}

	private static void goesOnWithAnAttack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		var attacking = mcp.send("attack", husk());
		awaitAction(ctx, mcp, "attack", attacking);
		hurt(ctx, server, "husk");
		check("OK killed=husk pos=" + text(FLOOR) + " with=stone_sword health=19\ngot none=true", mcp.await(ctx, "attack", attacking).replaceFirst(" you=\\S+", ""), "an attack during which the husk hits back");
		reset(ctx, server);
	}

	/** Vanilla: slimes never look angry. The smallest ones, into which it splits, hurt nobody. */
	private static void hitsASlimeBeforeItTouchesThem(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		mcp.call(ctx, "get_status");
		summon(ctx, server, "slime", FLOOR, "NoAI:1b,Size:1");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		awaitKeyboard(ctx);
		checkEnd("attacked by=slime killed=slime with=stone_sword health=20", mcp.call(ctx, "get_status"), "a look after a slime");
		awaitSmallestSlimes(ctx);
		ctx.waitTicks(2);
		GotoDriver.checkKeyboard(ctx, "beside the smallest slimes");
		reset(ctx, server);
	}

	/** Back in survival mode they fight the same slime, so it was near enough before, too. */
	private static void leavesASlimeAloneInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		gameMode(ctx, server, GameType.CREATIVE);
		mcp.call(ctx, "get_status");
		summon(ctx, server, "slime", FLOOR, "NoAI:1b,Size:1");
		ctx.waitTicks(20);
		String told = mcp.call(ctx, "get_status");
		if (told.contains("attacked")) throw new AssertionError("a look beside a slime in creative mode: " + told);
		GotoDriver.checkKeyboard(ctx, "beside a slime in creative mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		awaitKeyboard(ctx);
		checkEnd("attacked by=slime killed=slime with=stone_sword health=20", mcp.call(ctx, "get_status"), "a look after a slime in survival mode");
		awaitSmallestSlimes(ctx);
		reset(ctx, server);
	}

	/** It looks angry, as when it hunts a hoglin, and holds a loaded crossbow. Once it has hurt them, it is after them. */
	private static void leavesAPiglinInPeaceWhenInGold(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		server.runCommand("item replace entity @p armor.feet with golden_boots");
		ctx.waitFor(mc -> mc.player.getItemBySlot(EquipmentSlot.FEET).is(Items.GOLDEN_BOOTS));
		mcp.call(ctx, "get_status");
		summon(ctx, server, "piglin", FLOOR, "NoAI:1b,IsImmuneToZombification:1b,equipment:{mainhand:{id:crossbow,components:{charged_projectiles:[{id:arrow}]}}}");
		anger(ctx, server, FLOOR);
		ctx.waitTicks(20);
		GotoDriver.checkKeyboard(ctx, "beside a piglin that hunts, in gold");
		hurt(ctx, server, "piglin");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		awaitKeyboard(ctx);
		checkEnd("attacked by=piglin killed=piglin with=stone_sword health=19.0", mcp.call(ctx, "get_status"), "a look after a piglin that has hurt them");
		reset(ctx, server);
	}

	/** A slime splits when its body is gone, which takes a second. */
	private static void awaitSmallestSlimes(ClientGameTestContext ctx) {
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Slime.class, new AABB(FLOOR).inflate(8)).stream().anyMatch(slime -> slime.getSize() == 1));
	}

	/** Longer than {@code attack} would go on. {@code get_status} waits for the end meanwhile. */
	private static void goesOnUntilItIsOver(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", FLOOR, STURDY);
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		ctx.waitTicks(FightProgress.MAX_TICKS + 1);
		checkEnd("attacked by=husk fighting=true", mcp.call(ctx, "get_surroundings"), "a look after more than a minute");
		var status = mcp.send("get_status", new JsonObject());
		ctx.waitTicks(20);
		if (status.isDone()) throw new AssertionError("get_status should wait for the end of the fight, but answered " + mcp.await(ctx, "get_status", status));
		server.runCommand("kill @e[type=husk]");
		checkEnd("attacked by=husk killed=husk with=none health=19", mcp.await(ctx, "get_status", status), "a status that was asked for during the fight");
		reset(ctx, server);
	}

	/** The husk still looks angry, but does nothing. When the game goes on, so does the fight. */
	private static void stopsWhileTheGameIsFrozen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", FLOOR, STURDY);
		anger(ctx, server, FLOOR);
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		server.runCommand("tick freeze");
		awaitKeyboard(ctx);
		String frozen = mcp.call(ctx, "get_status");
		if (!frozen.contains("\n- attacked by=husk stopped=gone with=none health=20\n- world_frozen ")) throw new AssertionError("after freezing the game: " + frozen);
		check("OK pos=" + text(TARGET), mcp.call(ctx, "goto", target(TARGET)), "a call while the game is frozen");
		server.runCommand("tick unfreeze");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		reset(ctx, server);
		awaitKeyboard(ctx);
		mcp.call(ctx, "get_status");
	}

	private static void letsTheAiGetAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var digging = dig(ctx, server, mcp, List.of());
		summon(ctx, server, "husk", FLOOR, "NoAI:1b,Invulnerable:1b");
		hurt(ctx, server, "husk");
		check(INTERRUPTED, mcp.await(ctx, "break_block", digging), "a call during which an invulnerable husk attacks");
		awaitKeyboard(ctx);
		checkEnd("attacked by=husk stopped=no_effect with=none health=19", mcp.call(ctx, "get_status"), "after hitting it in vain");
		walksAlthoughHurt(ctx, server, mcp, "husk");
		reset(ctx, server);
	}

	/** Both shoot without holding anything, and from farther away than the player looks for mobs. */
	private static void letsTheAiGetAwayFromWhatShoots(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String kind) {
		var digging = dig(ctx, server, mcp, List.of());
		summon(ctx, server, kind, new BlockPos(0, FEET, -20), "NoAI:1b");
		hurt(ctx, server, kind);
		check(INTERRUPTED, mcp.await(ctx, "break_block", digging), "a call during which a " + kind + " hits from afar");
		awaitKeyboard(ctx);
		checkEnd("attacked by=" + kind + " stopped=out_of_reach with=none health=19", mcp.call(ctx, "get_status"), "after a hit of a " + kind + " that is far away");
		walksAlthoughHurt(ctx, server, mcp, kind);
		reset(ctx, server);
	}

	/** The news of the health come a tick after those of the hit, as they can over a slow connection. */
	private static void tellsTheHealthThatIsLeft(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		mcp.call(ctx, "get_status");
		summon(ctx, server, "ghast", new BlockPos(0, FEET, -20), "NoAI:1b");
		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			Mob ghast = s.overworld().getEntitiesOfClass(Ghast.class, player.getBoundingBox().inflate(40)).getFirst();
			player.connection.send(new ClientboundDamageEventPacket(player, s.overworld().damageSources().mobAttack(ghast)));
		});
		ctx.waitFor(mc -> mc.player.hurtTime > 0);
		server.runOnServer(s -> player(s).setHealth(19));
		ctx.waitFor(mc -> mc.player.getHealth() == 19);
		awaitKeyboard(ctx);
		checkEnd("attacked by=ghast stopped=out_of_reach with=none health=19", mcp.call(ctx, "get_status"), "after a hit of which the health is told late");
		reset(ctx, server);
	}

	private static void walksAlthoughHurt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String kind) {
		var walking = mcp.send("goto", target(TARGET));
		awaitAction(ctx, mcp, "goto", walking);
		hurt(ctx, server, kind);
		check("OK pos=" + text(TARGET), mcp.await(ctx, "goto", walking), "getting away from a " + kind);
	}

	/** The floor ends at z=7, and the player leans out over it as when they place a block there. */
	private static void stepsBackFromTheEdge(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos beside = new BlockPos(2, FEET + 1, 6);
		place(ctx, server, beside, "stone");
		carry(ctx, server, 0, List.of());
		standAt(ctx, server, 0.5, FEET, 7.15);
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		var digging = mcp.send("break_block", target(beside));
		awaitAction(ctx, mcp, "break_block", digging);
		hurt(ctx, server, "husk");
		mcp.await(ctx, "break_block", digging);
		ctx.waitTicks(20);
		// From the last block they go on to the husk.
		if (ctx.computeOnClient(mc -> !mc.player.onGround() || mc.player.getZ() > 6.7)) throw new AssertionError("the player should be back on the floor, "
			+ "but is at " + ctx.computeOnClient(mc -> mc.player.position()));
		reset(ctx, server);
	}

	private static void fightsWhileTheAiThinks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		awaitKeyboard(ctx);
		check("ERR ATTACKED | you have been attacked by husk | hint=call get_status to see how it went, then go on", mcp.call(ctx, "goto", target(TARGET)),
			"the next call");
		checkEnd("attacked by=husk killed=husk with=stone_sword health=19", mcp.call(ctx, "get_status"), "a look after that");
		reset(ctx, server);
	}

	/** While the inventory is open, the iron sword outside the hotbar stays there. The chat stands for all that show no items, such as the menu of Esc on a LAN. */
	private static void fightsBehindAScreen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> items = inTheInventory("iron_sword");
		items.set(1, "stone_sword");
		for (boolean inventory : new boolean[] {true, false}) {
			carry(ctx, server, 0, items);
			mcp.call(ctx, "get_status");
			ctx.runOnClient(mc -> mc.gui.setScreen(inventory ? new InventoryScreen(mc.player) : new ChatScreen("", false)));
			summon(ctx, server, "husk", FLOOR, "NoAI:1b");
			hurt(ctx, server, "husk");
			ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
			awaitKeyboard(ctx);
			checkEnd("attacked by=husk killed=husk with=" + (inventory ? "stone" : "iron") + "_sword health=19", mcp.call(ctx, "get_status"),
				"a fight behind " + (inventory ? "the inventory" : "the chat"));
			if (ctx.computeOnClient(mc -> mc.gui.screen() == null)) throw new AssertionError("the screen of the player should stay open");
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
			reset(ctx, server);
		}
	}

	/** Vanilla lets go of nothing while a screen is open. The husk cannot be hurt, so the fight ends while the player still guards against it. */
	private static void lowersTheShieldBehindAScreen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
		mcp.call(ctx, "get_status");
		ctx.runOnClient(mc -> mc.gui.setScreen(new ChatScreen("", false)));
		summon(ctx, server, "husk", FLOOR, "NoAI:1b,Invulnerable:1b");
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> mc.player.isUsingItem());
		awaitKeyboard(ctx);
		ctx.waitTicks(2);
		if (ctx.computeOnClient(mc -> mc.player.isUsingItem())) throw new AssertionError("the shield should be down after the fight");
		checkEnd("attacked by=husk stopped=no_effect with=none health=19", mcp.call(ctx, "get_status"), "a fight with a shield behind the chat");
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
		reset(ctx, server);
	}

	/** Before what would break it or wear it off fast. For a husk in the same place they raise it, see above. */
	private static void leavesTheShieldDown(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String kind, String details) {
		carry(ctx, server, 0, List.of("stone_sword"));
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
		mcp.call(ctx, "get_status");
		summon(ctx, server, kind, FLOOR, "NoAI:1b," + details);
		MobScene.anger(ctx, server, FLOOR);
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		while (!ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput)) {
			if (ctx.computeOnClient(mc -> mc.player.isUsingItem())) throw new AssertionError("the player should leave the shield down before a " + kind);
			ctx.waitTick();
		}
		checkEnd("attacked by=" + kind + " killed=" + kind + " with=stone_sword health=20", mcp.call(ctx, "get_status"), "a fight with a shield against a " + kind);
		if (kind.equals("slime")) awaitSmallestSlimes(ctx);
		reset(ctx, server);
	}

	/** One can eat a golden apple at any time, so whoever took it for a shield would. */
	private static void leavesTheOffHandAloneWithoutAShield(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		server.runCommand("item replace entity @a weapon.offhand with golden_apple");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.GOLDEN_APPLE));
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", FLOOR, "NoAI:1b,Invulnerable:1b");
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		for (int t = 0; !ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput); t++) {
			if (t > FIGHT_TICKS) throw new AssertionError("the fight should end");
			if (ctx.computeOnClient(mc -> mc.player.isUsingItem())) throw new AssertionError("the player should not use what is in the off hand");
			ctx.waitTick();
		}
		checkEnd("attacked by=husk stopped=no_effect with=none health=19", mcp.call(ctx, "get_status"), "a fight with a golden apple in the off hand");
		server.runCommand("item replace entity @a weapon.offhand with air");
		reset(ctx, server);
	}

	/** It drops what it holds, and nothing by chance. The stick has been there before, so it stays. */
	private static void picksUpWhatAMobHasDropped(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		mcp.call(ctx, "get_status");
		server.runCommand("summon item -2.5 " + FEET + " 3.5 {Item:{id:stick}}");
		ctx.waitFor(mc -> !items(mc).isEmpty());
		dropLoot(server, true);
		summon(ctx, server, "husk", AWAY, "NoAI:1b,DeathLootTable:\"minecraft:empty\",equipment:{mainhand:{id:iron_ingot}},drop_chances:{mainhand:2f}");
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		awaitKeyboard(ctx);
		dropLoot(server, false);
		checkEnd("attacked by=husk killed=husk with=stone_sword health=19 got=iron_ingot", mcp.call(ctx, "get_status"), "a look after a husk with an ingot");
		if (ctx.computeOnClient(mc -> items(mc).stream().noneMatch(item -> item.getItem().is(Items.STICK)))) throw new AssertionError("the stick should still lie there");
		reset(ctx, server);
	}

	private static List<ItemEntity> items(Minecraft mc) {
		return mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(AWAY).inflate(8));
	}

	/** The player has not killed it, as when one burns in the sun, unless they have hit it shortly before. */
	private static void tellsOfAMobThatDiesByItself(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", AWAY, "NoAI:1b");
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		server.runCommand("kill @e[type=husk]");
		awaitKeyboard(ctx);
		checkEnd("attacked by=husk died=husk with=none health=19", mcp.call(ctx, "get_status"), "a look after the husk has died");
		removeMobs(ctx, server);
		// It would take the bare hand 20 hits.
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Husk.class, new AABB(FLOOR)).stream().anyMatch(husk -> husk.hurtTime > 0));
		server.runCommand("kill @e[type=husk]");
		awaitKeyboard(ctx);
		checkEnd("attacked by=husk killed=husk with=none health=18", mcp.call(ctx, "get_status"), "a look after a husk has died that the player had hit");
		reset(ctx, server);
	}

	/** Above the ground they do not step anywhere, but a shield stops only what comes from the front. The husk is out of reach behind them. */
	private static void turnsToTheMobOnALadder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		// Whoever does nothing slides down, for about 30 ticks from up there.
		int top = FEET + 5;
		server.runCommand("fill 1 " + FEET + " 0 1 " + top + " 0 stone");
		server.runCommand("fill 0 " + FEET + " 0 0 " + top + " 0 ladder[facing=west]");
		ctx.waitFor(mc -> mc.player.onClimbable());
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", AWAY, "NoAI:1b");
		server.runCommand("tp @a 0.5 " + top + " 0.5 180 0");
		ctx.waitFor(mc -> mc.player.getY() > FEET + 1);
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> Math.abs(Mth.wrapDegrees(mc.player.getYRot())) < 10);
		if (ctx.computeOnClient(mc -> mc.player.onGround())) throw new AssertionError("the player should have turned while they climb");
		reset(ctx, server);
		awaitKeyboard(ctx);
		mcp.call(ctx, "get_status");
	}

	/** They slide down to a floor to fight there, but hold on where the lowest rung is 4 blocks above it. The wall keeps the hit from pushing them off. */
	private static void letsGoOfALadderOnlyNearAFloor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		for (int lowest : new int[] {0, 4}) {
			server.runCommand("fill 1 " + FEET + " -1 1 " + (FEET + 5) + " 0 stone");
			server.runCommand("fill 0 " + FEET + " -1 0 " + (FEET + 5) + " -1 stone");
			server.runCommand("fill 0 " + (FEET + lowest) + " 0 0 " + (FEET + 5) + " 0 ladder[facing=west]");
			ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, FEET + 5, 0)).is(Blocks.LADDER));
			mcp.call(ctx, "get_status");
			server.runCommand("tp @a 0.4 " + (FEET + 4.5) + " 0.5");
			ctx.waitFor(mc -> mc.player.onClimbable() && mc.player.getY() > FEET + 4);
			summon(ctx, server, "husk", AWAY, "NoAI:1b");
			hurt(ctx, server, "husk");
			ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
			if (lowest == 0) {
				ctx.waitFor(mc -> mc.player.onGround() && mc.player.getBlockY() == FEET);
			} else {
				ctx.waitTicks(SLIDING_TICKS);
				double height = ctx.computeOnClient(mc -> mc.player.getY() - FEET);
				if (height < lowest) throw new AssertionError("on a ladder that ends high up, the player should hold on, but is at " + height);
			}
			reset(ctx, server);
			awaitKeyboard(ctx);
			mcp.call(ctx, "get_status");
		}
	}

	/** While the AI is paused, or is not there any more, or somebody uses the keys that move them, the player does nothing by themselves. */
	private static void leavesThePlayerAlone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		checkLeftAlone(ctx, server, "while paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		// The player walks against a block.
		place(ctx, server, new BlockPos(0, FEET, -1), "stone");
		ctx.getInput().holdKey(options -> options.keyDown);
		ctx.waitTicks(2);
		checkLeftAlone(ctx, server, "while a key is held");
		ctx.getInput().releaseKey(options -> options.keyDown);
		ctx.waitTicks(THOUGHT_TICKS);
		checkLeftAlone(ctx, server, "long after the last call");
		reset(ctx, server);
	}

	/** What only looks, or only reads and writes notes, works during a fight and tells of it. Reading at a lectern is an action. */
	private static void tellsWithEveryReplyThatTakesNoAction(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos sign = FLOOR.east();
		place(ctx, server, sign, "oak_sign");
		place(ctx, server, FLOOR, "lectern");
		carry(ctx, server, 0, List.of("writable_book"));
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", FLOOR.west(), STURDY);
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		String fighting = "attacked by=husk fighting=true";
		checkEnd(fighting, mcp.call(ctx, "get_surroundings"), "get_surroundings during a fight");
		checkEnd(fighting, mcp.call(ctx, "find_blocks", texts("blocks", "stone")), "find_blocks during a fight");
		checkEnd(fighting, mcp.call(ctx, "inspect_area", box(sign)), "inspect_area during a fight");
		checkEnd(fighting, mcp.call(ctx, "read_text", target(sign)), "read_text at a sign during a fight");
		checkEnd(fighting, mcp.call(ctx, "read_text"), "read_text in a book during a fight");
		checkEnd(fighting, mcp.call(ctx, "write_note", texts("name", "husk", "text", "It is here.")), "write_note during a fight");
		checkEnd(fighting, mcp.call(ctx, "read_notes"), "read_notes during a fight");
		check("ERR ATTACKED | you are fighting off husk | hint=call get_status until it no longer says fighting=true or escaping=true, then call get_surroundings and go on",
			mcp.call(ctx, "read_text", target(FLOOR)), "read_text at a lectern during a fight");
		removeMobs(ctx, server);
		awaitKeyboard(ctx);
		checkTold(mcp.call(ctx, "inspect_area", box(sign)), "inspect_area after a fight");
		check("OK pos=" + text(TARGET), mcp.call(ctx, "goto", target(TARGET)), "a call after inspect_area has told of the fight");
		reset(ctx, server);
	}

	/** As a portal does in the middle of a fight. The ingot that lies where the zombie has died is not told, because nobody can go there from the nether. */
	private static void tellsWhenThePlayerIsInAnotherDimension(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", FLOOR, STURDY);
		summon(ctx, server, "zombie", AWAY.east(), "NoAI:1b");
		anger(ctx, server, AWAY.east());
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		server.runCommand("summon item -2.5 " + FEET + " 3.5 {Item:{id:iron_ingot}}");
		ctx.waitFor(mc -> !items(mc).isEmpty());
		server.runCommand("kill @e[type=zombie]");
		ctx.waitTicks(5);
		GotoDriver.teleportAboveTheNether(ctx, server, 0, 0);
		awaitKeyboard(ctx);
		checkEnd("attacked by=husk died=zombie stopped=other_dimension with=none health=19", mcp.call(ctx, "get_status"), "a look from the nether");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		reset(ctx, server);
	}

	/** Coming back to life does not wait until the AI has been told of the fight. */
	private static void tellsWhenThePlayerIsBackToLife(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("spawnpoint @a 0 " + FEET + " 0");
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", AWAY, "NoAI:1b");
		hurt(ctx, server, "husk");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		server.runCommand("kill @a");
		ctx.waitFor(mc -> mc.player.isDeadOrDying());
		removeMobs(ctx, server);
		checkTold(mcp.call(ctx, "respawn"), "respawn after a fight");
		check("OK pos=" + text(TARGET), mcp.call(ctx, "goto", target(TARGET)), "a call after respawn has told of the fight");
	}

	/** That the reply is a success that ends with how the fight went, whatever that was. */
	private static void checkTold(String actual, String when) {
		if (!actual.matches("(?s)OK.*\\nevents\\n- attacked by=husk (killed|died|stopped)=[^\\n]*")) throw new AssertionError(when + ": expected how it went but was <" + actual + ">");
	}

	private static JsonObject texts(String... namesAndTexts) {
		JsonObject args = new JsonObject();
		for (int i = 0; i < namesAndTexts.length; i += 2) args.addProperty(namesAndTexts[i], namesAndTexts[i + 1]);
		return args;
	}

	/** The box of this one block. */
	private static JsonObject box(BlockPos pos) {
		JsonObject args = new JsonObject();
		for (int corner = 1; corner <= 2; corner++) {
			args.addProperty("x" + corner, pos.getX());
			args.addProperty("y" + corner, pos.getY());
			args.addProperty("z" + corner, pos.getZ());
		}
		return args;
	}

	private static void checkLeftAlone(ClientGameTestContext ctx, TestServerContext server, String when) {
		hurt(ctx, server, "husk");
		// Longer than a hit counts as an attack.
		for (int i = 0; i < 25; i++) {
			ctx.waitTick();
			GotoDriver.checkKeyboard(ctx, "attacked " + when);
		}
	}

	/** Has the player break the stone, and waits until they have begun. */
	private static CompletableFuture<HttpResponse<String>> dig(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, List<String> items) {
		place(ctx, server, STONE, "stone");
		carry(ctx, server, 0, items);
		var digging = mcp.send("break_block", target(STONE));
		awaitAction(ctx, mcp, "break_block", digging);
		return digging;
	}

	private static JsonObject husk() {
		JsonObject args = new JsonObject();
		args.addProperty("entity", "husk");
		return args;
	}

	/** In the middle of a pool in the floor, with a drowned in reach, which they hit on the way. */
	private static void swimsAshoreWhenAttackedInWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos middle = new BlockPos(0, Y, -16);
		server.runCommand("fill -4 " + (Y - 3) + " -20 4 " + Y + " -12 stone");
		server.runCommand("fill -3 " + (Y - 2) + " -19 3 " + Y + " -13 water");
		server.runCommand("tp @p 0.5 " + Y + " -15.5");
		ctx.waitFor(mc -> mc.player.isInWater() && mc.player.blockPosition().closerThan(middle, 2));
		mcp.call(ctx, "get_status");
		summon(ctx, server, "drowned", middle.west(2), STURDY + ",NoGravity:1b,IsBaby:0b");
		HudFrames.begin(ctx);
		hurt(ctx, server, "drowned");
		ctx.waitFor(mc -> !mc.player.isInWater() && mc.player.onGround(), 100);
		HudFrames.expect(ctx, "AI: swimming ashore (B to stop)");
		float left = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Drowned.class, new AABB(middle).inflate(8)).getFirst().getHealth());
		if (left >= 1000) throw new AssertionError("the player should hit the drowned on the way");
		removeMobs(ctx, server);
		awaitKeyboard(ctx);
		server.runCommand("fill -4 " + (Y - 3) + " -20 4 " + (Y - 1) + " -12 air");
		server.runCommand("fill -4 " + Y + " -20 4 " + Y + " -12 stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(middle));
		mcp.call(ctx, "get_status");
		reset(ctx, server);
	}

	/** Has the server say that the mob has hurt the player. */
	private static void hurt(ClientGameTestContext ctx, TestServerContext server, String kind) {
		server.runCommand("damage @p 1 mob_attack by @e[type=" + kind + ",limit=1]");
		ctx.waitFor(mc -> mc.player.hurtTime > 0);
	}

	/** Waits until the call has begun to move the player. */
	private static void awaitAction(ClientGameTestContext ctx, McpTestClient mcp, String tool, CompletableFuture<HttpResponse<String>> call) {
		ctx.waitFor(mc -> call.isDone() || !(mc.player.input instanceof KeyboardInput));
		if (call.isDone()) throw new AssertionError(tool + " should have begun, but was: " + mcp.await(ctx, tool, call));
	}

	private static void awaitKeyboard(ClientGameTestContext ctx) {
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, FIGHT_TICKS);
	}

	private static void reset(ClientGameTestContext ctx, TestServerContext server) {
		removeMobs(ctx, server);
		clear(ctx, server);
		server.runCommand("effect give @a instant_health 1 5 true");
		ctx.waitFor(mc -> mc.player.getHealth() == mc.player.getMaxHealth());
		standAt(ctx, server, 0.5, FEET, 0.5);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected <" + expected + "> but was <" + actual + ">");
	}

	/** That the reply is a success that ends with this event and no other. */
	private static void checkEnd(String event, String actual, String when) {
		if (!actual.startsWith("OK") || !actual.endsWith("\nevents\n- " + event)) throw new AssertionError(when + ": expected the event <" + event + "> but was <" + actual + ">");
	}
}
