package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;
import wayfarer.core.using.BarterProgress;

import java.net.http.HttpResponse;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;

/**
 * barter gives gold to a piglin and tells what comes of it. The piglin has its own mind, but cannot walk, and the overworld does not turn it
 * into a zombified one. The test decides what it throws.
 */
public class BarterGameTest implements FabricClientGameTest {
	private static final BlockPos NEAR = FLOOR;
	private static final String NEAR_TEXT = text(NEAR);
	private static final BlockPos FAR = FLOOR.south(3);
	/** Only one with a mind barters. */
	private static final String STAYS = "IsImmuneToZombification:1b,attributes:[{id:\"minecraft:movement_speed\",base:0.0}]";
	/** For those that are refused before they would do anything. */
	private static final String STATUE = "NoAI:1b";
	private static final String RESUME = " | hint=call get_status until it no longer says paused=true, then go on";
	private static final String NOBODY = " | hint=call find_mobs with piglin to look for one farther away, then go beside it with goto; when it finds none, go somewhere else and call it again";
	private static final String OTHERS = "go on with goto, and call get_surroundings to look for others";
	private static final String ELSE = "; when that fails too, " + OTHERS;
	private static final String LOOKS = "; the piglin still looks at the last one, and can throw something for it within some seconds";
	private static final Pattern COUNTS = Pattern.compile("OK given=(\\d+) left=(\\d+)( for_nothing=\\d+)? stopped=time_up hint=\"call barter again to go on\"\n(?s:.*)");
	/** Whether the server allows no click on a mob, as some do in parts of their world. */
	private static volatile boolean protects;
	/** Whether a piglin dies in the moment in which it takes the gold, before the client can see it with that. */
	private static volatile boolean dies;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		UseEntityCallback.EVENT.register((player, level, hand, mob, hit) -> {
			if (level.isClientSide()) return InteractionResult.PASS;
			if (protects) return InteractionResult.FAIL;
			if (!dies) return InteractionResult.PASS;
			mob.interact(player, hand, hit.getLocation());
			mob.kill((ServerLevel) level);
			return InteractionResult.SUCCESS;
		});
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			MobScene.allowMonsters(server);
			saysWhatIsMissing(ctx, server, mcp);
			needsGoldArmor(ctx, server, mcp);
			saysWhyAPiglinTakesNone(ctx, server, mcp);
			walksToAPiglinFarAway(ctx, server, mcp);
			givesAsManyAsAskedFor(ctx, server, mcp);
			givesAllThatThereAre(ctx, server, mcp);
			tellsWhereItLies(ctx, server, mcp);
			tellsWhereTheRestLies(ctx, server, mcp);
			tellsWhatWasPickedUpLater(ctx, server, mcp);
			usesUpNoneInCreativeMode(ctx, server, mcp);
			doesNotTryAgainWhenItIsNotTaken(ctx, server, mcp);
			tellsWhatIsOpenWhenPaused(ctx, server, mcp);
			tellsWhatIsOnItsWayWhenPaused(ctx, server, mcp);
			tellsWhatADeadPiglinDrops(ctx, server, mcp, false);
			tellsWhatADeadPiglinDrops(ctx, server, mcp, true);
			answersInTime(ctx, server, mcp);
			saysWhatIsOpenWhenThePlayerDies(ctx, server, mcp);
		}
	}

	private static void saysWhatIsMissing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("gold_nugget 9"));
		check("ERR NO_ITEM | you carry no gold_ingot | hint=smelt raw_gold, or craft it from 9 gold_nugget", barter(ctx, mcp, null), "without gold");
		check("ERR INVALID_ARGUMENT | count must be from 1 to 64", barter(ctx, mcp, 65), "for too many");
		carry(ctx, server, 0, List.of("gold_ingot"));
		wear(ctx, server, "golden_boots");
		check("ERR CANNOT_REACH | there is no piglin near you" + NOBODY, barter(ctx, mcp, null), "without a piglin");
		check("ERR INVALID_ARGUMENT | use does not work with gold_ingot, nor with anything else you carry | hint=call barter for it",
			UseDriver.use(ctx, mcp, "gold_ingot", NEAR), "with the tool for buckets and the like");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot barter in spectator mode | hint=ask the user to change that, then call it again", barter(ctx, mcp, null), "in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		expectCarried(ctx, server, "gold_ingot 1", "after refusing");
	}

	private static void needsGoldArmor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		summon(ctx, server, "piglin", NEAR, STATUE);
		wear(ctx, server, "iron_boots");
		String attacked = "ERR NOT_ALLOWED | piglins attack you, because you wear no gold armor | hint=";
		check(attacked + "craft golden_boots from 4 gold_ingot and equip them first", barter(ctx, mcp, null), "without gold armor");
		carry(ctx, server, 0, List.of("gold_ingot", "golden_helmet"));
		wear(ctx, server, "iron_boots");
		check(attacked + "equip golden_helmet first", barter(ctx, mcp, null), "with gold armor that is not worn");
		expectCarried(ctx, server, "gold_ingot 1, golden_helmet 1", "without gold armor");
		removeMobs(ctx, server);
	}

	private static void saysWhyAPiglinTakesNone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("gold_ingot"));
		wear(ctx, server, "golden_boots");
		refuses(ctx, server, mcp, "piglin", STATUE + ",IsBaby:1b", "too young: 1", OTHERS);
		refuses(ctx, server, mcp, "piglin_brute", STATUE, "a piglin_brute: 1", OTHERS + "; a piglin_brute never barters, and attacks everybody");
		refuses(ctx, server, mcp, "piglin", STATUE + ",equipment:{offhand:{id:\"minecraft:gold_ingot\",count:1}}", "busy with other gold: 1",
			"a piglin looks at gold for 6 seconds: call barter again after that" + ELSE);

		// The player would fight off one without a name.
		summon(ctx, server, "piglin", NEAR, STATUE + ",CustomName:\"Pig\"");
		server.runOnServer(s -> piglins(s.overworld()).getFirst().setAggressive(true));
		ctx.waitFor(mc -> piglins(mc.level).getFirst().isAggressive());
		check(unfit("attacking somebody: 1", "a piglin that a player has made angry is calm again after 30 seconds: call barter again then" + ELSE), barter(ctx, mcp, null), "with an angry one");
		removeMobs(ctx, server);

		expectCarried(ctx, server, "gold_ingot 1", "after refusing");
	}

	private static void walksToAPiglinFarAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("gold_ingot"));
		wear(ctx, server, "golden_boots");
		NextLoot.set(new ItemStack(Items.STRING, 4));
		summon(ctx, server, "piglin", FAR, STAYS);
		expectWalked(ctx, server, "OK given=1 left=0 ", barter(ctx, mcp, null), "barter from afar");
		expectCarried(ctx, server, "string 4", "after bartering from afar");
		removeMobs(ctx, server);
	}

	private static void refuses(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String kind, String details, String why, String hint) {
		summon(ctx, server, kind, NEAR, details);
		check(unfit(why, hint), barter(ctx, mcp, null), "with one that is " + why);
		removeMobs(ctx, server);
	}

	private static String unfit(String why, String hint) {
		return "ERR NOT_ALLOWED | gold_ingot does nothing now to the piglin near you (" + why + "); the nearest is at " + NEAR_TEXT
			+ " | hint=" + hint;
	}

	/** The gold is outside the hotbar. */
	private static void givesAsManyAsAskedFor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		prepare(ctx, server, Stream.concat(Collections.nCopies(9, "dirt").stream(), Stream.of("gold_ingot 5")).toList());
		NextLoot.set(new ItemStack(Items.IRON_NUGGET, 12), new ItemStack(Items.STRING, 4), new ItemStack(Items.IRON_NUGGET, 20));
		check("OK given=3 left=2\n- iron_nugget n=32\n- string n=4", barter(ctx, mcp, 3), "for three");
		expectCarried(ctx, server, "dirt 9, gold_ingot 2, iron_nugget 32, string 4", "after bartering for three");
		checkKeyboard(ctx, "after bartering");
		// It would take another one, but gets none.
		ctx.waitTicks(20);
		if (server.computeOnServer(s -> piglins(s.overworld()).getFirst().getOffhandItem().is(Items.GOLD_INGOT))) throw new AssertionError("the piglin got one too many");
		removeMobs(ctx, server);
	}

	private static void givesAllThatThereAre(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		prepare(ctx, server, List.of("gold_ingot 2"));
		NextLoot.set(new ItemStack(Items.OBSIDIAN), new ItemStack(Items.ENDER_PEARL, 3));
		check("OK given=2 left=0 stopped=no_gold hint=\"smelt raw_gold, or craft it from 9 gold_nugget, then call barter again\"\n- obsidian\n- ender_pearl n=3", barter(ctx, mcp, 5), "with too few ingots");
		expectCarried(ctx, server, "ender_pearl 3, obsidian 1", "with too few ingots");
		removeMobs(ctx, server);
	}

	/** There is no room for it in the inventory. */
	private static void tellsWhereItLies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		prepare(ctx, server, Stream.concat(Stream.of("gold_ingot 2"), Collections.nCopies(35, "dirt").stream()).toList());
		NextLoot.set(new ItemStack(Items.OBSIDIAN));
		String reply = barter(ctx, mcp, null);
		check("OK given=1 left=1\n- obsidian" + lies(server, "obsidian", 1), withoutEvents(reply), "without room for it");
		removeMobs(ctx, server);
	}

	/** Vanilla does not tell the client that some of a stack is still there. */
	private static void tellsWhereTheRestLies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		prepare(ctx, server, Stream.concat(Stream.of("gold_ingot 2", "iron_nugget 60"), Collections.nCopies(34, "dirt").stream()).toList());
		NextLoot.set(new ItemStack(Items.IRON_NUGGET, 12));
		String reply = barter(ctx, mcp, null);
		check("OK given=1 left=1\n- iron_nugget n=4\n- iron_nugget n=8" + lies(server, "iron_nugget", 8), withoutEvents(reply), "with room for a part of it");
		removeMobs(ctx, server);
	}

	/** The last ingot leaves an empty slot, into which the player picks up what lay there until then. The block behind them keeps it in their reach. */
	private static void tellsWhatWasPickedUpLater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, NEAR.north(3), "stone");
		prepare(ctx, server, Stream.concat(Stream.of("gold_ingot 3"), Collections.nCopies(35, "dirt").stream()).toList());
		NextLoot.set(new ItemStack(Items.OBSIDIAN), new ItemStack(Items.STRING, 4), new ItemStack(Items.GRAVEL, 8));
		String reply = barter(ctx, mcp, 3);
		check("OK given=3 left=0\n- obsidian\n- string n=4" + lies(server, "string", 4) + "\n- gravel n=8" + lies(server, "gravel", 8), withoutEvents(reply),
			"when the gold leaves an empty slot");
		expectCarried(ctx, server, "dirt 35, obsidian 1", "when the gold leaves an empty slot");
		removeMobs(ctx, server);
		clear(ctx, server);
	}

	/** Where so many of an item lie on the server, as in a reply. */
	private static String lies(TestServerContext server, String item, int count) {
		return server.computeOnServer(s -> {
			List<ItemEntity> all = s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(NEAR).inflate(10));
			List<ItemEntity> such = all.stream().filter(one -> BlockScene.isItem(one.getItem(), item) && one.getItem().getCount() == count).toList();
			if (such.size() != 1) throw new AssertionError("there should be " + count + " " + item + " on the ground, but there are " + all);
			return " pos=" + text(such.getFirst().blockPosition());
		});
	}

	private static void usesUpNoneInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gameMode(ctx, server, GameType.CREATIVE);
		prepare(ctx, server, List.of("gold_ingot"));
		wear(ctx, server, "iron_boots");
		NextLoot.set(new ItemStack(Items.STRING, 4), new ItemStack(Items.STRING, 5));
		check("OK given=2 left=1\n- string n=9", barter(ctx, mcp, 2), "in creative mode");
		expectCarried(ctx, server, "gold_ingot 1, string 9", "in creative mode");
		// Before the player can be attacked: without gold armor, the piglin would sometimes hit them at once.
		removeMobs(ctx, server);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	private static void doesNotTryAgainWhenItIsNotTaken(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		prepare(ctx, server, List.of("gold_ingot 3"));
		protects = true;
		check("ERR NOT_BARTERED | the piglin at " + NEAR_TEXT + " did not take the gold_ingot | hint=go to another piglin; when there is no other,"
			+ " call barter again after 20 seconds: a piglin takes no gold for 20 seconds after a player has hit it, or while it goes for gold on the ground", barter(ctx, mcp, 2), "when the server does not allow it");
		protects = false;
		expectCarried(ctx, server, "gold_ingot 3", "when the server does not allow it");
		removeMobs(ctx, server);
	}

	/** Two of three ingots stay with the player, and what the first one brings comes after the answer. */
	private static void tellsWhatIsOpenWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		prepare(ctx, server, List.of("gold_ingot 3"));
		NextLoot.set(new ItemStack(Items.STRING, 4));
		var bartering = send(mcp, 3);
		awaitLooking(ctx, true);
		ctx.waitTicks(20);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while bartering with a piglin; given so far: 1 gold_ingot, for nothing" + LOOKS + RESUME,
			mcp.await(ctx, "barter", bartering), "when paused while the piglin looks");
		checkKeyboard(ctx, "after pausing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		check(unfit("busy with other gold: 1", "a piglin looks at gold for 6 seconds: call barter again after that" + ELSE), barter(ctx, mcp, null), "right after a pause");
		ctx.waitFor(mc -> BlockScene.count(mc.player, "string") == 4);
		expectCarried(ctx, server, "gold_ingot 2, string 4", "after a pause");
		removeMobs(ctx, server);
	}

	private static void tellsWhatIsOnItsWayWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		prepare(ctx, server, List.of("gold_ingot 2"));
		NextLoot.set(new ItemStack(Items.STRING, 4));
		var bartering = send(mcp, 1);
		awaitLooking(ctx, true);
		awaitLooking(ctx, false);
		// So that the tool has seen it, too. The player cannot pick it up yet.
		ctx.waitTicks(2);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while bartering with a piglin; given so far: 1 gold_ingot, for string n=4 coming=true" + RESUME,
			mcp.await(ctx, "barter", bartering), "when paused while something flies");
		ctx.waitFor(mc -> BlockScene.count(mc.player, "string") == 4);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		removeMobs(ctx, server);
	}

	/**
	 * Vanilla: it drops the gold that it was looking at, and chance decides where to. Here blocks around the piglin keep it there.
	 *
	 * @param atOnce whether it dies before the client can see it with the gold
	 */
	private static void tellsWhatADeadPiglinDrops(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean atOnce) {
		server.runCommand("fill -1 " + NEAR.getY() + " 1 1 " + NEAR.getY() + " 3 stone");
		place(ctx, server, NEAR, "air");
		prepare(ctx, server, List.of("gold_ingot 2"));
		dies = atOnce;
		var bartering = send(mcp, 2);
		if (!atOnce) {
			awaitLooking(ctx, true);
			server.runCommand("kill @e[type=piglin]");
		}
		check("ERR CANNOT_REACH | there is no piglin near you; given so far: 1 gold_ingot, for gold_ingot pos=" + NEAR_TEXT + NOBODY,
			mcp.await(ctx, "barter", bartering), "when the piglin dies" + (atOnce ? " at once" : ""));
		dies = false;
		expectCarried(ctx, server, "gold_ingot 1", "when the piglin dies");
		removeMobs(ctx, server);
		clear(ctx, server);
	}

	/** They lose all that they carry, but the piglin has not taken any of it. */
	private static void saysWhatIsOpenWhenThePlayerDies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		prepare(ctx, server, List.of("gold_ingot 3"));
		protects = true;
		var bartering = send(mcp, 2);
		ctx.waitFor(mc -> BlockScene.isItem(mc.player.getMainHandItem(), "gold_ingot"));
		ctx.waitTicks(20);
		server.runCommand("kill @a");
		check("ERR DEAD | you died while bartering with a piglin; the piglin may have taken one gold_ingot | hint=call respawn",
			mcp.await(ctx, "barter", bartering), "when the player dies");
		protects = false;
	}

	/** Chance decides what the piglin throws. Every ingot that is gone is one that the reply tells of. */
	private static void answersInTime(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		prepare(ctx, server, List.of("gold_ingot 64"));
		NextLoot.set();
		var bartering = send(mcp, 64);
		int ticks = 0;
		for (; !bartering.isDone(); ticks++) ctx.waitTick();
		String reply = withoutEvents(mcp.await(ctx, "barter", bartering));
		Matcher counts = COUNTS.matcher(reply);
		if (!counts.matches()) throw new AssertionError("barter for a stack: " + reply);
		int left = server.computeOnServer(s -> BlockScene.count(player(s), "gold_ingot"));
		if (Integer.parseInt(counts.group(2)) != left || Integer.parseInt(counts.group(1)) != 64 - left) {
			throw new AssertionError("barter for a stack: " + left + " ingots are left, but the reply was " + reply);
		}
		if (ticks > BarterProgress.MAX_TICKS) throw new AssertionError("the answer took " + ticks + " ticks");
		removeMobs(ctx, server);
	}

	/** A piglin that takes gold, and a player who wears some and carries exactly these items. */
	private static void prepare(ClientGameTestContext ctx, TestServerContext server, List<String> items) {
		carry(ctx, server, 0, items);
		wear(ctx, server, "golden_boots");
		summon(ctx, server, "piglin", NEAR, STAYS);
	}

	/** After {@link BlockScene#carry}, which takes everything from the player. */
	private static void wear(ClientGameTestContext ctx, TestServerContext server, String boots) {
		server.runCommand("item replace entity @a armor.feet with " + boots);
		ctx.waitFor(mc -> BlockScene.isItem(mc.player.getItemBySlot(EquipmentSlot.FEET), boots));
	}

	private static void awaitLooking(ClientGameTestContext ctx, boolean looks) {
		ctx.waitFor(mc -> piglins(mc.level).getFirst().getOffhandItem().is(Items.GOLD_INGOT) == looks);
	}

	private static List<Piglin> piglins(Level level) {
		return level.getEntitiesOfClass(Piglin.class, new AABB(NEAR).inflate(8));
	}

	private static String barter(ClientGameTestContext ctx, McpTestClient mcp, Integer count) {
		return mcp.await(ctx, "barter", send(mcp, count));
	}

	private static String withoutEvents(String reply) {
		return reply.split("\nevents\n")[0];
	}

	private static CompletableFuture<HttpResponse<String>> send(McpTestClient mcp, Integer count) {
		JsonObject o = new JsonObject();
		if (count != null) o.addProperty("count", count);
		return mcp.send("barter", o);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("barter " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
