package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.equine.TraderLlama;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;
import wayfarer.client.PauseControls;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/**
 * trade lists what a trader offers, trades all or nothing, and gives everything back whatever happens. The offers are set by command, so that none
 * is random. Where the scene does not need the traders to think, they have no AI and stand still.
 */
public class TradeGameTest implements FabricClientGameTest {
	private static final BlockPos BESIDE = FLOOR.east(2);
	private static final BlockPos FAR = FLOOR.south(3);
	private static final String AT = " at " + text(FLOOR);
	/** How a reply names the farmer that {@link #farmer} brings. */
	private static final String FARMER = "trader=farmer level=2 pos=" + text(FLOOR);
	private static final String SELL_WHEAT = offer("wheat", 20, "id:emerald,count:1", "maxUses:16");
	private static final String SELL_POTATO = offer("potato", 26, "id:emerald,count:1", "maxUses:16");
	/** Vanilla: demand makes it dearer by 4 * 5 * 0.05 = 1 ({@code MerchantOffer.getModifiedCostCount}). */
	private static final String BUY_BREAD = offer("emerald", 4, "id:bread,count:6", "maxUses:12,demand:5,priceMultiplier:0.05f");
	private static final String BUY_SWORD = offer("emerald", 7, "id:iron_sword,count:1", "maxUses:3");

	private static final String LOOK = " | hint=call trade without item to see what is offered";
	private static final String PAUSED = "ERR PAUSED | the user paused you while trading with the farmer" + AT;
	private static final String RESUME = " | hint=call get_status until it no longer says paused=true, then go on";
	private static final String MAYBE = "; you took emerald:3 for wheat:60, so that may be done already; it is not if you still carry 65 wheat";
	private static final String KNOWN = "; before that you made 3 of 3 trades: emerald:3 for wheat:60";
	private static final String DONE = "OK got=emerald n=3 carry=3 paid=wheat:60 left=13 " + FARMER;
	private static final String UNOPENED = "ERR NOT_TRADED | the trade with the farmer did not open; it may be trading with someone else or have nothing to offer, "
		+ "or the server may not allow it" + LOOK;
	private static final String FEWER = " | hint=trade fewer times, or get more first; renamed, enchanted and damaged items do not count";
	private static final String LATER = "go to another trader, or call trade again the next day: a villager that gets to its workstation makes its "
		+ "offers again up to twice a day, a wandering_trader never";
	/** Enough for three emeralds, and five more. */
	private static final List<String> WHEAT = List.of("wheat 64", "wheat 1");
	/** Long enough for the call to end before the trade opens. */
	private static final int LATE = 4;

	/** Whether the server opens a trade only {@link #LATE} ticks after the click. */
	private static volatile boolean opensLate;
	/** In how many ticks it opens the one that was clicked on; negative without one. */
	private static volatile int opensIn = -1;

	static {
		// Once, also when the test runs again in the same game: they cannot be taken back, and the villager would answer in half the time.
		UseEntityCallback.EVENT.register((_, level, _, _, _) -> {
			if (level.isClientSide() || !opensLate) return InteractionResult.PASS;
			opensIn = LATE;
			return InteractionResult.SUCCESS;
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (opensIn >= 0 && opensIn-- == 0) trader(s).interact(player(s), InteractionHand.MAIN_HAND, trader(s).position());
		});
	}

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
			listsWhatIsOffered(ctx, server, mcp);
			sellsAndBuys(ctx, server, mcp);
			tradesInSeveralRounds(ctx, server, mcp);
			paysLessWhenThePriceFalls(ctx, server, mcp);
			tellsOffersApart(ctx, server, mcp);
			tradesWithAWanderingTrader(ctx, server, mcp);
			saysWhatIsMissing(ctx, server, mcp);
			needsRoomForEverything(ctx, server, mcp);
			saysWhatItCannotDo(ctx, server, mcp);
			tradesOnlyWithThoseWhoDo(ctx, server, mcp);
			choosesTheNearest(ctx, server, mcp);
			professionsAreAmongTheSurroundings(ctx, server, mcp);
			doesNotNameTheVillager(ctx, server, mcp);
			doesNotCutTheLeadsOfLlamas(ctx, server, mcp);
			waitsForASlowServer(ctx, server, mcp);
			saysWhenTheRoomIsGone(ctx, server, mcp);
			saysWhenTheOfferIsGone(ctx, server, mcp);
			saysWhenTheServerIsSilentOrRefuses(ctx, server, mcp);
			for (int ticks = 0; ticks <= 8; ticks++) saysWhatIsKnownWhenPaused(ctx, server, mcp, ticks);
			saysThatItMayBeDoneRightAfterTaking(ctx, server, mcp);
			closesATradeThatOpensTooLate(ctx, server, mcp);
		}
	}

	private static void listsWhatIsOffered(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		farmer(ctx, server, SELL_WHEAT, SELL_POTATO, BUY_BREAD, offer("emerald", 1, "id:apple,count:4", "maxUses:12,uses:12"), book("mending", 5));
		carry(ctx, server, 0, List.of("wheat 45", "wheat[custom_name=\"mine\"] 30", "emerald 9"));
		holdMouse(ctx, false);
		String offers = "OK " + FARMER + "\noffers\n- emerald n=1 price=wheat:%s left=16 can_pay=%s\n- emerald n=1 price=potato:%s left=16 can_pay=0"
			+ "\n- bread n=6 price=emerald:%s left=12 can_pay=%s\n- apple n=4 price=emerald:1 left=0 can_pay=9"
			+ "\n- enchanted_book n=1 enchantments=mending:1 price=emerald:%s,book:1 left=12 can_pay=0";
		check(offers.formatted(20, 2, 26, 5, 1, 5), trade(ctx, mcp, null, null, null), "without an item");
		checkKeyboard(ctx, "after looking at the offers");
		checkNoScreen(ctx, false, "looking at the offers");
		// Vanilla (Villager.updateSpecialPrices): 0.3 of the usual price less, rounded down, but at least one.
		server.runCommand("effect give @a hero_of_the_village infinite");
		check(offers.formatted(14, 3, 19, 4, 2, 4), trade(ctx, mcp, null, null, null), "for a hero of the village");
		server.runCommand("effect clear @a");
		expectCarried(ctx, server, "emerald 9, wheat 75", "after looking at the offers");
		clean(ctx, server);
	}

	private static void sellsAndBuys(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		farmer(ctx, server, SELL_WHEAT, BUY_BREAD);
		carry(ctx, server, 0, List.of("wheat 64", "wheat[custom_name=\"mine\"] 30", "wheat 3", "emerald 9"));
		holdMouse(ctx, false);
		check("OK got=emerald n=2 carry=11 paid=wheat:40 left=14 " + FARMER, trade(ctx, mcp, "minecraft:emerald", null, 2), "when selling wheat");
		expectCarried(ctx, server, "emerald 11, wheat 57", "after selling wheat");
		check("30", server.computeOnServer(s -> String.valueOf(player(s).getInventory().getNonEquipmentItems().stream()
			.filter(stack -> stack.getCustomName() != null).mapToInt(ItemStack::getCount).sum())), "the wheat with a name");
		checkKeyboard(ctx, "after selling");
		checkNoScreen(ctx, false, "selling");
		check("OK got=bread n=6 carry=6 paid=emerald:5 left=11 " + FARMER, trade(ctx, mcp, "bread", null, null), "without a count");
		expectCarried(ctx, server, "bread 6, emerald 6, wheat 57", "after buying bread");
		check("2 1", server.computeOnServer(s -> trader(s).getOffers().stream().map(offer -> String.valueOf(offer.getUses())).collect(Collectors.joining(" "))),
			"how often the server has counted each offer");
		clean(ctx, server);
	}

	/** One slot holds wheat for three trades, and swords do not stack. */
	private static void tradesInSeveralRounds(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		farmer(ctx, server, SELL_WHEAT, BUY_SWORD);
		carry(ctx, server, 0, List.of("wheat 64", "wheat 64", "wheat 64", "wheat 9", "emerald 20"));
		check("OK got=emerald n=10 carry=30 paid=wheat:200 left=6 " + FARMER, trade(ctx, mcp, "emerald", null, 10), "with more than one slot holds");
		check("OK got=iron_sword n=3 carry=3 paid=emerald:21 left=0 " + FARMER, trade(ctx, mcp, "iron_sword", null, 3), "with what does not stack");
		expectCarried(ctx, server, "emerald 9, iron_sword 3, wheat 1", "after thirteen trades");
		clean(ctx, server);
	}

	/**
	 * A villager that thinks lowers its prices while the player trades with it. Vanilla: each time the player's reputation rises by 2
	 * ({@code Villager.onReputationEventFrom}), and the price falls by the reputation * 0.2, rounded down: 7, 7, 7, 6 and 6. The first trade also gives
	 * it the experience for level 3. It stands between blocks, so that it cannot walk away.
	 */
	private static void paysLessWhenThePriceFalls(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (BlockPos wall : List.of(FLOOR.north(), FLOOR.south(), FLOOR.east(), FLOOR.west())) place(ctx, server, wall, "stone");
		for (BlockPos wall : List.of(FLOOR.south(), FLOOR.east(), FLOOR.west())) place(ctx, server, wall.above(), "stone");
		MobScene.summon(ctx, server, "villager", FLOOR, "VillagerData:{profession:weaponsmith,level:2,type:plains},Xp:69,"
			+ offers(offer("emerald", 7, "id:iron_sword,count:1", "maxUses:12,priceMultiplier:0.2f,xp:1")));
		carry(ctx, server, 0, List.of("emerald 40"));
		check("OK got=iron_sword n=5 carry=5 paid=emerald:33 left=7 trader=weaponsmith level=3 pos=" + text(FLOOR), trade(ctx, mcp, "iron_sword", null, 5),
			"when the price falls in between");
		expectCarried(ctx, server, "emerald 7, iron_sword 5", "when the price falls in between");
		clean(ctx, server);
	}

	private static void tellsOffersApart(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		farmer(ctx, server, SELL_POTATO, SELL_WHEAT, book("unbreaking", 2), book("mending", 5));
		carry(ctx, server, 0, List.of("wheat 40", "potato 30", "emerald 9", "book 2"));
		String farmer = "the farmer" + AT;
		check("ERR INVALID_ARGUMENT | " + farmer + " has several such offers: emerald:1 for potato:26 or emerald:1 for wheat:20"
			+ " | hint=say with pay what you give for it, such as pay=potato", trade(ctx, mcp, "emerald", null, 1), "with two ways to get it");
		check("ERR INVALID_ARGUMENT | " + farmer + " has several such offers: enchanted_book[unbreaking:1]:1 for emerald:2,book:1 or "
			+ "enchanted_book[mending:1]:1 for emerald:5,book:1 | hint=say which, such as item=enchanted_book[unbreaking:1]",
			trade(ctx, mcp, "enchanted_book", null, 1), "with two books");
		check("ERR NO_ITEM | " + farmer + " does not take carrot for that; it gives emerald:1 for potato:26 or emerald:1 for wheat:20"
			+ " | hint=leave out pay, or name what it takes", trade(ctx, mcp, "emerald", "carrot", 1), "with something else to pay");
		check("ERR NO_ITEM | " + farmer + " does not give apple; it gives emerald, enchanted_book[unbreaking:1], enchanted_book[mending:1]"
			+ " | hint=name one of these, or with trader another one that get_surroundings lists, such as trader=librarian; when you mean another farmer, go beside them with"
			+ " goto first", trade(ctx, mcp, "apple", null, 1), "with what is not offered");
		expectCarried(ctx, server, "book 2, emerald 9, potato 30, wheat 40", "after refusing to choose");
		check("OK got=emerald n=2 carry=11 paid=wheat:40 left=14 " + FARMER, trade(ctx, mcp, "emerald", "wheat", 2), "with what to pay");
		check("OK got=enchanted_book n=1 enchantments=mending:1 carry=1 paid=emerald:5,book:1 left=11 " + FARMER,
			trade(ctx, mcp, "enchanted_book[mending]", null, null), "with the name of a book");
		expectCarried(ctx, server, "book 1, emerald 6, enchanted_book 1, potato 30", "after choosing");
		clean(ctx, server);
	}

	private static void tradesWithAWanderingTrader(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		MobScene.summon(ctx, server, "wandering_trader", FLOOR, "NoAI:1b," + offers(
			"{buy:{id:potion,count:1,components:{potion_contents:{potion:water}}},sell:{id:emerald,count:1},maxUses:2}",
			offer("emerald", 2, "id:tipped_arrow,count:5,components:{potion_contents:{potion:healing}}", "maxUses:3")));
		carry(ctx, server, 0, List.of("potion[potion_contents={potion:healing}]", "potion[potion_contents={potion:water}]", "potion[potion_contents={potion:water}]"));
		String trader = "trader=wandering_trader pos=" + text(FLOOR);
		check("OK " + trader + "\noffers\n- emerald n=1 price=potion[water]:1 left=2 can_pay=2\n- tipped_arrow n=5 kind=healing price=emerald:2 left=3 can_pay=0",
			trade(ctx, mcp, null, null, null), "with a wandering trader");
		check("OK got=emerald n=2 carry=2 paid=potion[water]:2 left=0 " + trader, trade(ctx, mcp, "emerald", null, 2), "with bottles of water");
		check("OK got=tipped_arrow n=5 kind=healing carry=5 paid=emerald:2 left=2 " + trader, trade(ctx, mcp, "tipped_arrow[healing]", null, 1), "with arrows");
		expectCarried(ctx, server, "potion 1, tipped_arrow 5", "after trading with a wandering trader");
		clean(ctx, server);
	}

	private static void saysWhatIsMissing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		farmer(ctx, server, SELL_WHEAT, offer("emerald", 1, "id:apple,count:4", "maxUses:12,uses:12"), offer("emerald", 1, "id:cookie,count:9", "maxUses:12,uses:10"),
			offer("iron_sword", 1, "id:diamond,count:1", "maxUses:12"));
		carry(ctx, server, 0, List.of("wheat 45", "wheat[custom_name=\"mine\"] 30", "emerald 9", "iron_sword[damage=5]", "iron_sword[enchantments={sharpness:1}]"));
		server.runCommand("item replace entity @a weapon.offhand with wheat 20");
		ctx.waitFor(mc -> !mc.player.getOffhandItem().isEmpty());
		check("ERR NO_ITEM | you can pay for only 2 of 3 trades, emerald:1 for wheat:20 each: you carry 45 of 60 wheat" + FEWER,
			trade(ctx, mcp, "emerald", null, 3), "with too little wheat that may be given away");
		check("ERR NO_ITEM | you can pay for only 0 of 1 trades, diamond:1 for iron_sword:1 each: you carry 0 of 1 iron_sword" + FEWER,
			trade(ctx, mcp, "diamond", null, 1), "with a damaged and an enchanted sword");
		check("ERR NO_ITEM | the farmer" + AT + " is sold out of apple:4 for emerald:1 | hint=" + LATER, trade(ctx, mcp, "apple", null, 1), "with what is sold out");
		check("ERR NO_ITEM | the farmer" + AT + " makes only 2 of 3 trades now: cookie:9 for emerald:1 | hint=trade fewer times, or " + LATER,
			trade(ctx, mcp, "cookie", null, 3), "with what is nearly sold out");
		expectCarried(ctx, server, "emerald 9, iron_sword 2, wheat 75", "after saying what is missing");
		server.runCommand("item replace entity @a weapon.offhand with air");
		ctx.waitFor(mc -> mc.player.getOffhandItem().isEmpty());
		clean(ctx, server);
	}

	private static void needsRoomForEverything(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String full = " | hint=trade fewer times, or make room with drop, then call it again";
		farmer(ctx, server, BUY_BREAD);
		// Every slot is taken, and six more loaves find room, or twelve once all emeralds are paid.
		carry(ctx, server, 0, Stream.concat(Stream.of("emerald 11", "bread 57"), Collections.nCopies(34, "dirt 64").stream()).toList());
		check("ERR NOT_ALLOWED | you have room for only 1 of 2 trades, bread:6 each" + full, trade(ctx, mcp, "bread", null, 2), "with room for one trade");
		expectCarried(ctx, server, "bread 57, dirt 2176, emerald 11", "after refusing for want of room");
		carry(ctx, server, 0, Stream.concat(Stream.of("emerald 10", "bread 57"), Collections.nCopies(34, "dirt 64").stream()).toList());
		check("OK got=bread n=12 carry=69 paid=emerald:10 left=10 " + FARMER + InventoryFullGameTest.FULL, trade(ctx, mcp, "bread", null, 2),
			"when what is paid makes room");
		expectCarried(ctx, server, "bread 69, dirt 2176", "when what is paid makes room");
		clean(ctx, server);
	}

	private static void saysWhatItCannotDo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		farmer(ctx, server, SELL_WHEAT);
		carry(ctx, server, 0, List.of("wheat 45"));
		check("ERR INVALID_ARGUMENT | there is no item emeralds" + BlockScene.NO_SUCH_ITEM, trade(ctx, mcp, "emeralds", null, null), "with a wrong item");
		check("ERR INVALID_ARGUMENT | there is no item corn" + BlockScene.NO_SUCH_ITEM, trade(ctx, mcp, "emerald", "corn", null), "with a wrong thing to pay");
		check("ERR INVALID_ARGUMENT | count needs item, which says what to get", trade(ctx, mcp, null, null, 1), "with a count alone");
		check("ERR INVALID_ARGUMENT | pay needs item, which says what to get", trade(ctx, mcp, null, "wheat", null), "with pay alone");
		for (int count : new int[]{0, 65}) check("ERR INVALID_ARGUMENT | count must be from 1 to 64", trade(ctx, mcp, "emerald", null, count), "with " + count);
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot trade in spectator mode"
				+ " | hint=ask the user to change that, then call it again", trade(ctx, mcp, null, null, null), "in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		// As while another player trades with it.
		server.runOnServer(s -> trader(s).setTradingPlayer(player(s)));
		check(UNOPENED, trade(ctx, mcp, null, null, null), "with one that trades with someone else");
		server.runOnServer(s -> trader(s).setTradingPlayer(null));
		check("OK " + FARMER + "\noffers\n- emerald n=1 price=wheat:20 left=16 can_pay=2", trade(ctx, mcp, null, null, null), "right after one that did not open");
		expectCarried(ctx, server, "wheat 45", "after what it cannot do");
		clean(ctx, server);
	}

	private static void tradesOnlyWithThoseWhoDo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String others = "go on with goto, and call get_surroundings to look for others";
		String orElse = "; when that fails too, " + others;
		check("ERR CANNOT_REACH | there is no villager near you"
				+ " | hint=call find_mobs with villager to look for one farther away, then go beside it with goto; when it finds none, go somewhere else and call it again", trade(ctx, mcp, null, null, null), "without a villager");
		Map<String, String> unfit = Map.of("Age:-24000,VillagerData:{profession:farmer,level:1,type:plains}", "too young: 1); the nearest is at " + text(FLOOR) + " | hint=" + others,
			"VillagerData:{profession:nitwit,level:1,type:plains}", "nitwit: 1); the nearest is at " + text(FLOOR) + " | hint=" + others + "; a nitwit never trades",
			"VillagerData:{profession:none,level:1,type:plains}", "without a profession: 1); the nearest is at " + text(FLOOR)
				+ " | hint=a villager without a profession takes one from a block for it that nobody uses, such as a composter or a lectern: when there is none near it, place"
				+ " one; by day it notices the block within 2 seconds, walks there and has the profession then, so call trade again when get_surroundings lists it with one,"
				+ " such as villager[librarian]" + orElse);
		unfit.forEach((details, why) -> {
			MobScene.summon(ctx, server, "villager", FLOOR, "NoAI:1b," + details);
			check("ERR NOT_ALLOWED | no villager near you trades now (" + why, trade(ctx, mcp, null, null, null), "with " + details);
			MobScene.removeMobs(ctx, server);
		});
		farmer(ctx, server, SELL_WHEAT);
		// Without a bed it wakes up.
		place(ctx, server, FLOOR, "red_bed");
		server.runOnServer(s -> trader(s).startSleeping(FLOOR));
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(AbstractVillager.class, mc.player.getBoundingBox().inflate(8)).stream().allMatch(AbstractVillager::isSleeping));
		// The client has it half a block higher than the server here, because it is told of the bed and of the way up there.
		ctx.waitTicks(2);
		String above = text(FLOOR.above());
		check("ERR NOT_ALLOWED | no villager near you trades now (asleep: 1); the nearest is at " + above
			+ " | hint=a villager sleeps at night: call trade again in the morning" + orElse, trade(ctx, mcp, null, null, null), "with one that sleeps");
		clean(ctx, server);
	}

	private static void choosesTheNearest(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String librarian = "NoAI:1b,VillagerData:{profession:librarian,level:1,type:plains}," + offers(book("mending", 5));
		MobScene.summon(ctx, server, "villager", FAR, librarian);
		carry(ctx, server, 0, List.of("wheat 20"));
		expectWalked(ctx, server, "OK trader=librarian ", trade(ctx, mcp, null, null, null), "trade with one that is too far away");
		MobScene.summon(ctx, server, "villager", BESIDE, librarian);
		farmer(ctx, server, SELL_WHEAT);
		check("OK " + FARMER + "\noffers\n- emerald n=1 price=wheat:20 left=16 can_pay=1", trade(ctx, mcp, null, null, null), "with two in reach");
		String other = "OK trader=librarian level=1 pos=" + text(BESIDE) + "\noffers\n- enchanted_book n=1 enchantments=mending:1 price=emerald:5,book:1 left=12 can_pay=0";
		for (String whom : List.of("librarian", "minecraft:librarian")) check(other, tradeWith(ctx, mcp, whom), "with the farther one of two in reach");
		check("ERR CANNOT_REACH | there is no wandering_trader near you | hint=call find_mobs with wandering_trader to look for one farther away, then go beside it with goto;"
			+ " when it finds none, go somewhere else and call it again", tradeWith(ctx, mcp, "wandering_trader"), "with nobody of that kind");
		for (String nobody : List.of("none", "villager", "Lib rarian")) {
			check("ERR INVALID_ARGUMENT | there is no trader " + nobody + " | hint=give trader: the profession that get_surroundings has in brackets, such as librarian for"
				+ " villager[librarian], or wandering_trader", tradeWith(ctx, mcp, nobody), "with what is no profession");
		}
		clean(ctx, server);
		farmer(ctx, server, SELL_WHEAT);
		server.runCommand("fill -1 " + FEET + " 1 1 " + (FEET + 2) + " 1 glass");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(1, FEET + 2, 1)));
		expectWalked(ctx, server, "OK trader=farmer ", trade(ctx, mcp, null, null, null), "trade with one behind glass");
		clean(ctx, server);
		MobScene.summon(ctx, server, "villager", FLOOR.south(), librarian);
		MobScene.summon(ctx, server, "iron_golem", FLOOR, "NoAI:1b");
		expectWalked(ctx, server, "OK trader=librarian ", trade(ctx, mcp, null, null, null), "trade with one behind a mob");
		clean(ctx, server);
	}

	/** So that the AI knows to whom to go. */
	private static void professionsAreAmongTheSurroundings(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		farmer(ctx, server, SELL_WHEAT);
		MobScene.summon(ctx, server, "villager", BESIDE, "NoAI:1b,VillagerData:{profession:none,level:1,type:plains}");
		MobScene.summon(ctx, server, "wandering_trader", FAR, "NoAI:1b");
		String around = mcp.call(ctx, "get_surroundings");
		String mobs = around.substring(around.indexOf("mobs"), around.indexOf("animals"));
		check("mobs r=16\n- villager[farmer] pos=" + text(FLOOR) + " dir=s dist=2\n- villager pos=" + text(BESIDE) + " dir=se dist=3\n- wandering_trader pos="
			+ text(FAR) + " dir=s dist=5\n", mobs, "and get_surroundings");
		clean(ctx, server);
	}

	/** A name tag in hand would be used on the villager instead. */
	private static void doesNotNameTheVillager(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		farmer(ctx, server, SELL_WHEAT);
		carry(ctx, server, 0, List.of("name_tag[custom_name=\"Bob\"]", "wheat 20"));
		check("OK got=emerald n=1 carry=1 paid=wheat:20 left=15 " + FARMER, trade(ctx, mcp, "emerald", null, null), "with a name tag in hand");
		expectCarried(ctx, server, "emerald 1, name_tag 1", "with a name tag in hand");
		clean(ctx, server);
	}

	/** Shears in hand would cut the leads of the llamas that a wandering trader brings along. Without a time to leave, the trader takes them away at once. */
	private static void doesNotCutTheLeadsOfLlamas(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		MobScene.summon(ctx, server, "wandering_trader", FLOOR, "NoAI:1b,DespawnDelay:48000," + offers(SELL_WHEAT));
		MobScene.summon(ctx, server, "trader_llama", BESIDE, "NoAI:1b");
		server.runOnServer(s -> llama(s).setLeashedTo(trader(s), true));
		carry(ctx, server, 0, List.of("shears", "wheat 20"));
		check("OK got=emerald n=1 carry=1 paid=wheat:20 left=15 trader=wandering_trader pos=" + text(FLOOR), trade(ctx, mcp, "emerald", null, null),
			"with shears in hand");
		expectCarried(ctx, server, "emerald 1, shears 1", "with shears in hand");
		check("true", server.computeOnServer(s -> String.valueOf(llama(s).getLeashHolder() == trader(s))), "whether the llama is still on its lead");
		clean(ctx, server);
	}

	private static TraderLlama llama(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(TraderLlama.class, player(server).getBoundingBox().inflate(8)).getFirst();
	}

	/** Over a slow connection, the client hears of dirt that the player picks up before the server has traded. That is no answer. */
	private static void waitsForASlowServer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String reply = meanwhile(ctx, server, mcp, WHEAT, new Event(TAKING, s -> player(s).getInventory().add(Items.DIRT.getDefaultInstance())));
		check(DONE, reply, "when it takes long to trade");
		expectCarried(ctx, server, "dirt 1, emerald 3, wheat 5", "when it takes long to trade");
		clean(ctx, server);
	}

	private static void saysWhenTheRoomIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> full = Stream.concat(Stream.of("wheat 60"), Collections.nCopies(35, "dirt 64").stream()).toList();
		Consumer<MinecraftServer> dirt = s -> player(s).getInventory().add(new ItemStack(Items.DIRT, 64));
		String fall = "ERR NOT_TRADED | you picked up something, and there is no room any more for everything, so a part of it falls on the ground";
		// The dirt takes the slot of the wheat, before the player takes the emeralds, or after that.
		check(fall
				+ " | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up", meanwhile(ctx, server, mcp, full, new Event(PAYING, dirt)), "when the room is gone before trading");
		expectOnTheGround(ctx, server, "dirt 2304", "60 minecraft:wheat", "when the room is gone before trading");
		check(fall + KNOWN
				+ " | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up", meanwhile(ctx, server, mcp, full, new Event(TAKING, dirt)), "when the room is gone while trading");
		expectOnTheGround(ctx, server, "dirt 2304", "3 minecraft:emerald", "when the room is gone while trading");
		// It takes the slot after the client has heard of the emeralds, and before the server puts them there.
		check(fall + KNOWN
				+ " | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up", meanwhile(ctx, server, mcp, full, new Event(TAKING, _ -> {
		}), new Event(NEXT, dirt)), "when the room is gone after trading");
		expectOnTheGround(ctx, server, "dirt 2304", "3 minecraft:emerald", "when the room is gone after trading");
		// The same with the wheat, which comes back because the price has risen.
		check(fall
				+ " | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up", meanwhile(ctx, server, mcp, full, new Event(PAYING, TradeGameTest::raisePrice), new Event(NEXT, dirt)),
			"when the room is gone before the wheat comes back");
		expectOnTheGround(ctx, server, "dirt 2304", "60 minecraft:wheat", "when the room is gone before the wheat comes back");
		// Now there is room for the wheat, but not for the emeralds.
		check("ERR NOT_TRADED | you picked up something, and there is no room any more, so nothing is traded | hint=make room with drop, then call trade for the rest",
			meanwhile(ctx, server, mcp, wheatAfterDirt(34), new Event(PAYING, dirt)), "when there is no room for the emeralds");
		expectCarried(ctx, server, "dirt 2240, wheat 64", "when there is no room for the emeralds");
		clean(ctx, server);
	}

	/**
	 * With nine or more, the wheat lies in the first slot into which vanilla moves it back. The server would answer earlier if it came back to another
	 * one, because the client had not said so.
	 */
	private static List<String> wheatAfterDirt(int stacks) {
		return Stream.concat(Collections.nCopies(stacks, "dirt 64").stream(), Stream.of("wheat 64")).toList();
	}

	private static void expectOnTheGround(ClientGameTestContext ctx, TestServerContext server, String carried, String ground, String when) {
		expectCarried(ctx, server, carried, when);
		check(ground, server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, player(s).getBoundingBox().inflate(5)).stream()
			.map(item -> item.getItem().toString()).collect(Collectors.joining(", "))), "what lies on the ground " + when);
		clean(ctx, server);
	}

	private static void saysWhenTheOfferIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String dearer = meanwhile(ctx, server, mcp, wheatAfterDirt(9), new Event(PAYING, TradeGameTest::raisePrice));
		check("ERR NOT_TRADED | the trader has changed its offers meanwhile, so nothing is traded | hint=call trade without item to see the offers now", dearer,
			"when the price rises meanwhile");
		expectCarried(ctx, server, "dirt 576, wheat 64", "when the price rises meanwhile");
		clean(ctx, server);
		String soldOut = meanwhile(ctx, server, mcp, WHEAT, new Event(TAKING, s -> uses(trader(s).getOffers().getFirst(), 14)));
		check("ERR NOT_TRADED | the server did not do more; it may not allow it, so you made only 2 of 3 trades: emerald:2 for wheat:40" + LOOK, soldOut,
			"when the offer is nearly sold out meanwhile");
		expectCarried(ctx, server, "emerald 2, wheat 25", "when the offer is nearly sold out meanwhile");
		clean(ctx, server);
	}

	private static void raisePrice(MinecraftServer server) {
		trader(server).getOffers().getFirst().setSpecialPriceDiff(1);
		player(server).sendMerchantOffers(player(server).containerMenu.containerId, trader(server).getOffers(), 2, 0, true, true);
	}

	private static void uses(MerchantOffer offer, int uses) {
		for (int i = 0; i < uses; i++) offer.increaseUses();
	}

	/** With which click the server becomes slow: the one that asks what lies there to pay, the one that takes what comes out, or the next, whichever that is. */
	private static final IntPredicate PAYING = slot -> slot == -1;
	private static final IntPredicate TAKING = slot -> slot == 2;
	private static final IntPredicate NEXT = _ -> true;

	/** What happens on the server before it hears of such a click and of those after it. */
	private record Event(IntPredicate click, Consumer<MinecraftServer> what) {
	}

	/** The reply for three emeralds out of wheat when this happens meanwhile, one after the other. */
	private static String meanwhile(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, List<String> items, Event... events) {
		farmer(ctx, server, SELL_WHEAT);
		carry(ctx, server, 0, items);
		server.runOnServer(_ -> SlowServer.holdFrom(events[0].click));
		var trading = mcp.send("trade", arguments("emerald", null, 3));
		boolean early = false;
		for (int i = 0; i < events.length; i++) {
			Event event = events[i];
			IntPredicate next = i + 1 < events.length ? events[i + 1].click : null;
			while (!server.computeOnServer(_ -> SlowServer.holds())) ctx.waitTick();
			server.runOnServer(event.what::accept);
			// Half a second. The client knows of it after a tick.
			ctx.waitTicks(10);
			early |= trading.isDone();
			server.runOnServer(_ -> {
				SlowServer.goOn();
				if (next != null) SlowServer.holdFrom(next);
			});
		}
		String reply = mcp.await(ctx, "trade", trading);
		if (early) throw new AssertionError("trade should not have answered before the server, but did with <" + reply + ">");
		return reply;
	}

	private static void saysWhenTheServerIsSilentOrRefuses(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String silent = "ERR NOT_TRADED | the server did not answer, or put the items back; it may not allow trading here";
		Map<Runnable, String> servers = Map.of(() -> SlowServer.holdFrom(_ -> true), silent + LOOK, () -> SlowServer.holdFrom(TAKING), silent + MAYBE + LOOK,
			SlowServer::refuseAll, silent + LOOK);
		servers.forEach((strict, expected) -> {
			farmer(ctx, server, SELL_WHEAT);
			carry(ctx, server, 0, WHEAT);
			server.runOnServer(_ -> strict.run());
			String reply = trade(ctx, mcp, "emerald", null, 3);
			// Vanilla ignores clicks into a menu that is closed by now.
			server.runOnServer(_ -> SlowServer.goOn());
			check(expected, reply, "when the server is silent or refuses");
			expectTraded(ctx, server, false, "after <" + expected + ">");
			clean(ctx, server);
		});
	}

	/** B works while the trade is open. Whenever that is, nothing is lost, and the reply says so if the wheat can be sold already. */
	private static void saysWhatIsKnownWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		farmer(ctx, server, SELL_WHEAT);
		carry(ctx, server, 0, WHEAT);
		var trading = mcp.send("trade", arguments("emerald", null, 3));
		ctx.waitForScreen(MerchantScreen.class);
		ctx.waitTicks(ticks);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "trade", trading);
		String when = "when paused " + ticks + " ticks after the trade opened";
		checkKeyboard(ctx, when);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.waitTicks(2);
		boolean traded = server.computeOnServer(s -> count(player(s), "emerald")) > 0;
		expectOneOf(traded ? List.of(PAUSED + MAYBE + RESUME, PAUSED + KNOWN + RESUME, DONE) : List.of(PAUSED + RESUME, PAUSED + MAYBE + RESUME), reply, when);
		expectTraded(ctx, server, traded, when);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clean(ctx, server);
	}

	private static void saysThatItMayBeDoneRightAfterTaking(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		farmer(ctx, server, SELL_WHEAT);
		carry(ctx, server, 0, WHEAT);
		var trading = mcp.send("trade", arguments("emerald", null, 3));
		// The client closes the trade before it hears of the emeralds.
		while (!trading.isDone() && server.computeOnServer(s -> trader(s).getOffers().getFirst().getUses()) == 0) ctx.waitTick();
		ctx.runOnClient(mc -> mc.player.closeContainer());
		String reply = mcp.await(ctx, "trade", trading);
		String closed = "ERR NOT_TRADED | the trade with the farmer was closed; the user did it, or it is out of reach or gone";
		String when = "when closed right after taking the emeralds";
		expectOneOf(List.of(closed + MAYBE + LOOK, closed + KNOWN + LOOK, DONE), reply, when);
		ctx.waitTicks(2);
		expectTraded(ctx, server, true, when);
		clean(ctx, server);
	}

	/** The AI cancels the call when the server has got the click but has not opened the trade. */
	private static void closesATradeThatOpensTooLate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		farmer(ctx, server, SELL_WHEAT);
		carry(ctx, server, 0, List.of("wheat 20"));
		holdMouse(ctx, false);
		opensLate = true;
		mcp.send("trade", new JsonObject());
		while (opensIn < 0) ctx.waitTick();
		opensLate = false;
		mcp.cancelLast();
		while (server.computeOnServer(s -> !trader(s).isTrading())) ctx.waitTick();
		ctx.waitTicks(5);
		checkNoScreen(ctx, false, "a trade that opened after the call was cancelled");
		check("OK " + FARMER + "\noffers\n- emerald n=1 price=wheat:20 left=16 can_pay=1", trade(ctx, mcp, null, null, null), "after one that opened too late");
		clean(ctx, server);
	}

	private static void expectOneOf(List<String> possible, String reply, String when) {
		if (!possible.contains(reply)) throw new AssertionError("trade " + when + ": expected one of " + possible + " but was <" + reply + ">");
	}

	/** That the wheat is as before, or three emeralds were bought with it. */
	private static void expectTraded(ClientGameTestContext ctx, TestServerContext server, boolean traded, String when) {
		expectCarried(ctx, server, traded ? "emerald 3, wheat 5" : "wheat 65", when);
	}

	/** Puts a farmer of level 2 with these offers, who stands still, in front of the player. */
	private static void farmer(ClientGameTestContext ctx, TestServerContext server, String... offers) {
		MobScene.summon(ctx, server, "villager", FLOOR, "NoAI:1b,VillagerData:{profession:farmer,level:2,type:plains}," + offers(offers));
	}

	private static String offers(String... offers) {
		return "Offers:{Recipes:[" + String.join(",", offers) + "]}";
	}

	/** @param rest at least how often it can be taken, such as {@code maxUses:12} */
	private static String offer(String buy, int count, String sell, String rest) {
		return "{buy:{id:" + buy + ",count:" + count + "},sell:{" + sell + "},rewardExp:0b," + rest + "}";
	}

	private static String book(String enchantment, int emeralds) {
		return "{buy:{id:emerald,count:" + emeralds + "},buyB:{id:book,count:1},sell:{id:enchanted_book,count:1,components:{stored_enchantments:{"
			+ enchantment + ":1}}},rewardExp:0b,maxUses:12}";
	}

	/** The only trader there is, as the server has it. */
	private static AbstractVillager trader(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(AbstractVillager.class, player(server).getBoundingBox().inflate(8)).getFirst();
	}

	private static void clean(ClientGameTestContext ctx, TestServerContext server) {
		MobScene.removeMobs(ctx, server);
		clear(ctx, server);
	}

	private static String trade(ClientGameTestContext ctx, McpTestClient mcp, String item, String pay, Integer count) {
		String reply = mcp.call(ctx, "trade", arguments(item, pay, count));
		// Until the server has closed the trade, it sends what changes in the inventory to a screen that the client no longer has.
		ctx.waitTicks(2);
		return reply;
	}

	/** Looks at the offers of this one. */
	private static String tradeWith(ClientGameTestContext ctx, McpTestClient mcp, String whom) {
		JsonObject o = new JsonObject();
		o.addProperty("trader", whom);
		String reply = mcp.call(ctx, "trade", o);
		ctx.waitTicks(2);
		return reply;
	}

	private static JsonObject arguments(String item, String pay, Integer count) {
		JsonObject o = new JsonObject();
		if (item != null) o.addProperty("item", item);
		if (pay != null) o.addProperty("pay", pay);
		if (count != null) o.addProperty("count", count);
		return o;
	}

	private static void check(Object expected, Object actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("trade " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
