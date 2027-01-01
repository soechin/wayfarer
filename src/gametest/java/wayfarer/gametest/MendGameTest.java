package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;
import wayfarer.core.control.WaitLimits;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.inTheInventory;
import static wayfarer.gametest.BlockScene.isItem;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.MobScene.BEHIND;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.anger;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;
import static wayfarer.gametest.MobScene.widen;

/**
 * While experience comes, the player holds something worn with the mending enchantment in the off hand, and it is repaired there. What was there is back right
 * after it, and at once when a mob is after them, when the AI calls the next tool and when it is paused.
 */
public class MendGameTest implements FabricClientGameTest {
	private static final int WORN = 500;
	private static final String PICKAXE = "diamond_pickaxe[enchantments={mending:1},damage=" + WORN + "]";
	private static final String HELMET = "diamond_helmet[enchantments={mending:1},damage=300]";
	/** What the player carries, with the pickaxe outside the hotbar. */
	private static final List<String> THINGS = inTheInventory(PICKAXE);
	private static final int SLOT = THINGS.size() - 1;
	/** Closed in by glass, so that what is there does not get to the player. */
	private static final BlockPos CAGE = new BlockPos(2, FEET + 1, 3);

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
			widen(ctx, server);
			server.runCommand("fill " + cage(-1) + " " + cage(1) + " glass");
			place(ctx, server, CAGE, "air");
			repairsWhileTheAiThinks(ctx, server, mcp);
			repairsAfterAFight(ctx, server, mcp);
			repairsArmorWhileDigging(ctx, server, mcp);
			repairsWithWhatAFurnaceGives(ctx, server, mcp);
			repairsWithWhatATradeGives(ctx, server, mcp);
			leavesATotemInTheOffHand(ctx, server, mcp);
			leavesItWhereItIsInAFullInventory(ctx, server, mcp);
			putsItBackBeforeTheInventoryIsFull(ctx, server, mcp);
			raisesTheShieldAgainstAMob(ctx, server, mcp);
			raisesTheShieldAgainstAShotFromAfar(ctx, server, mcp);
			keepsTheShieldWhileThereIsADragon(ctx, server, mcp);
			hasThePickaxeForTheNextCall(ctx, server, mcp);
			putsItBackWhenPaused(ctx, server, mcp);
			putsItBackInAnOpenInventory(ctx, server, mcp);
			putsItBackOnceMoreWhenTheServerSaysOtherwise(ctx, server, mcp);
			putsItBackAfterDying(ctx, server, mcp);
			givesUpWhatDoesNotCome(ctx, server, mcp);
		}
	}

	private static String cage(int farther) {
		return CAGE.getX() + farther + " " + (CAGE.getY() + farther) + " " + (CAGE.getZ() + farther);
	}

	private static void repairsWhileTheAiThinks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "shield");
		fly(server, 10);
		awaitDamage(ctx, "diamond_pickaxe", WORN - 20, "with experience near");
		expectBack(ctx, server, SLOT, "diamond_pickaxe", "shield", "with experience near");
		expectNoLevel(server, "with experience near");
	}

	private static void repairsAfterAFight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> things = new ArrayList<>(THINGS);
		things.set(0, "iron_sword");
		begin(ctx, server, mcp, things, "shield");
		// Vanilla: a husk gives 5 points, in three orbs that fly apart. One that flies right at the player can be there before the pickaxe is.
		summon(ctx, server, "husk", FLOOR, "NoAI:1b,IsBaby:0b,Health:1f,DeathLootTable:\"empty\"");
		JsonObject husk = new JsonObject();
		husk.addProperty("entity", "husk");
		String reply = mcp.call(ctx, "attack", husk);
		if (!reply.startsWith("OK killed=husk")) throw new AssertionError("attack on a husk: " + reply);
		ctx.waitFor(mc -> damage(mc.player, "diamond_pickaxe") < WORN);
		expectBack(ctx, server, SLOT, "diamond_pickaxe", "shield", "after a fight");
	}

	/** The pickaxe that the player does not use stays where it is meanwhile, as they could need it. */
	private static void repairsArmorWhileDigging(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_pickaxe", "stick", HELMET), "shield");
		place(ctx, server, FRONT, "diamond_ore");
		String reply = mcp.call(ctx, "break_block", target(FRONT));
		if (!reply.startsWith("OK broke=diamond_ore")) throw new AssertionError("break_block on ore: " + reply);
		// Vanilla: diamond ore gives 3 to 7 points.
		ctx.waitFor(mc -> damage(mc.player, "diamond_helmet") <= 300 - 6);
		expectBack(ctx, server, 2, "diamond_helmet", "shield", "after digging");
	}

	private static void repairsWithWhatAFurnaceGives(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "shield");
		// Vanilla: 0.7 points for each, so 44 or 45, the largest orb first. All of them are where the player stands.
		place(ctx, server, FLOOR, "furnace{Items:[{Slot:2b,id:iron_ingot,count:64}],RecipesUsed:{iron_ingot_from_smelting_raw_iron:64}}");
		String reply = mcp.call(ctx, "smelt", target(FLOOR));
		if (!reply.startsWith("OK took=iron_ingot n=64")) throw new AssertionError("smelt: " + reply);
		ctx.waitFor(mc -> damage(mc.player, "diamond_pickaxe") <= WORN - 88);
		expectBack(ctx, server, SLOT, "diamond_pickaxe", "shield", "after smelting");
		place(ctx, server, FLOOR, "air");
	}

	private static void repairsWithWhatATradeGives(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> things = new ArrayList<>(THINGS);
		things.set(0, "wheat 20");
		begin(ctx, server, mcp, things, "shield");
		summon(ctx, server, "villager", FLOOR, "NoAI:1b,VillagerData:{profession:farmer,level:2,type:plains},"
			+ "Offers:{Recipes:[{buy:{id:wheat,count:20},sell:{id:emerald,count:1},rewardExp:1b,maxUses:16}]}");
		JsonObject emerald = new JsonObject();
		emerald.addProperty("item", "emerald");
		String reply = mcp.call(ctx, "trade", emerald);
		if (!reply.startsWith("OK got=emerald")) throw new AssertionError("trade: " + reply);
		// Vanilla: 3 to 6 points.
		ctx.waitFor(mc -> damage(mc.player, "diamond_pickaxe") <= WORN - 6);
		expectBack(ctx, server, SLOT, "diamond_pickaxe", "shield", "after a trade");
		removeMobs(ctx, server);
	}

	private static void leavesATotemInTheOffHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "totem_of_undying");
		expectUntouched(ctx, server, "totem_of_undying", "with a totem in the off hand");
	}

	private static void leavesItWhereItIsInAFullInventory(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> things = new ArrayList<>(Collections.nCopies(Inventory.INVENTORY_SIZE, "stick"));
		things.set(SLOT, PICKAXE);
		begin(ctx, server, mcp, things, "air");
		expectUntouched(ctx, server, "air", "with a full inventory");
	}

	/** Two slots are free, and a third one while the pickaxe is in the off hand. */
	private static void putsItBackBeforeTheInventoryIsFull(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> things = new ArrayList<>(Collections.nCopies(Inventory.INVENTORY_SIZE - 2, "stick"));
		things.set(SLOT, PICKAXE);
		begin(ctx, server, mcp, things, "air");
		hold(ctx, server);
		server.runCommand("give @a dirt");
		server.runCommand("give @a cobblestone");
		ctx.waitFor(mc -> mc.player.getOffhandItem().isEmpty() && damage(mc.player, "diamond_pickaxe") == WORN);
		ctx.waitTicks(2);
		for (Player player : players(ctx, server)) {
			if (count(player, "diamond_pickaxe") != 1 || count(player, "dirt") != 1 || count(player, "cobblestone") != 1) {
				throw new AssertionError("after picking up something: the pickaxe, the dirt and the cobblestone should be in the inventory");
			}
		}
		letGo(ctx, server);
	}

	private static void raisesTheShieldAgainstAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "shield");
		hold(ctx, server);
		summon(ctx, server, "husk", BEHIND, "NoAI:1b,IsBaby:0b");
		expectHeld(ctx, "diamond_pickaxe", "with a calm mob");
		anger(ctx, server, BEHIND);
		ctx.waitTick();
		expectHeld(ctx, "shield", "with a mob that is after the player");
		ctx.waitTicks(WaitLimits.SECOND / 2);
		expectHeld(ctx, "shield", "as long as it is after the player");
		removeMobs(ctx, server);
	}

	/** What shoots is too far away to be seen as a mob that is after the player. */
	private static void raisesTheShieldAgainstAShotFromAfar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "shield");
		hold(ctx, server);
		server.runCommand("summon small_fireball 0.5 " + (FEET + 1) + " -24.5 {Motion:[0d,0d,1d],acceleration_power:0.1d}");
		ctx.waitFor(mc -> !shots(mc.player).isEmpty());
		// Without the shield the player would step aside.
		ctx.waitFor(mc -> isItem(mc.player.getOffhandItem(), "shield") || shots(mc.player).isEmpty());
		if (ctx.computeOnClient(mc -> shots(mc.player).isEmpty())) throw new AssertionError("with a fireball from afar: the shield should be back before it is there");
		ctx.waitFor(mc -> shots(mc.player).isEmpty());
		ctx.waitTicks(2);
		float health = server.computeOnServer(s -> player(s).getHealth());
		if (health != 20) throw new AssertionError("with a fireball from afar: the player should not be hurt, but has " + health);
		letGo(ctx, server);
		expectBack(ctx, server, SLOT, "diamond_pickaxe", "shield", "after a fireball");
	}

	private static void keepsTheShieldWhileThereIsADragon(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "shield");
		server.runCommand("summon ender_dragon 0.5 " + (FEET + 30) + " -24.5 {NoAI:1b}");
		ctx.waitFor(mc -> !mc.level.dragonParts().isEmpty());
		expectUntouched(ctx, server, "shield", "with a dragon far above");
		// Without the long death that one has otherwise.
		server.runOnServer(s -> s.overworld().dragonParts().stream().map(part -> part.parentMob).distinct().toList().forEach(Entity::discard));
		ctx.waitFor(mc -> mc.level.dragonParts().isEmpty());
	}

	private static void hasThePickaxeForTheNextCall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "shield");
		place(ctx, server, FRONT, "obsidian");
		hold(ctx, server);
		String reply = mcp.call(ctx, "break_block", target(FRONT));
		// Without a diamond pickaxe it would be refused.
		if (!reply.startsWith("OK broke=obsidian")) throw new AssertionError("break_block with the pickaxe in the off hand: " + reply);
		letGo(ctx, server);
		ctx.waitFor(mc -> isItem(mc.player.getOffhandItem(), "shield"));
	}

	private static void putsItBackWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "shield");
		hold(ctx, server);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTicks(2);
		expectHeld(ctx, "shield", "when paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		letGo(ctx, server);
	}

	private static void putsItBackInAnOpenInventory(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "shield");
		hold(ctx, server);
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		letGo(ctx, server);
		expectBack(ctx, server, SLOT, "diamond_pickaxe", "shield", "in an open inventory");
		ctx.setScreen(() -> null);
	}

	/** As if it had not taken the click that put the shield back. */
	private static void putsItBackOnceMoreWhenTheServerSaysOtherwise(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "shield");
		hold(ctx, server);
		letGo(ctx, server);
		expectBack(ctx, server, SLOT, "diamond_pickaxe", "shield", "when the experience is gone");
		server.runOnServer(s -> {
			Inventory inventory = player(s).getInventory();
			ItemStack shield = player(s).getOffhandItem();
			player(s).setItemInHand(InteractionHand.OFF_HAND, inventory.getItem(SLOT));
			inventory.setItem(SLOT, shield);
		});
		ctx.waitTicks(4);
		expectBack(ctx, server, SLOT, "diamond_pickaxe", "shield", "when the server says otherwise");
	}

	/** Where the player keeps what they carry, and comes back with it. */
	private static void putsItBackAfterDying(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("gamerule keep_inventory true");
		server.runCommand("gamerule respawn_radius 0");
		server.runCommand("spawnpoint @a 0 " + FEET + " 0");
		begin(ctx, server, mcp, THINGS, "shield");
		hold(ctx, server);
		server.runCommand("kill @a");
		ctx.waitFor(mc -> mc.player.isDeadOrDying());
		letGo(ctx, server);
		// Until the player waits for no more, so that it is only for having been dead that it is still there.
		ctx.waitTicks(WaitLimits.SECOND + 3);
		expectHeld(ctx, "diamond_pickaxe", "when dead");
		String reply = mcp.call(ctx, "respawn");
		if (!reply.startsWith("OK")) throw new AssertionError("respawn: " + reply);
		expectBack(ctx, server, SLOT, "diamond_pickaxe", "shield", "after dying");
		server.runCommand("gamerule keep_inventory false");
	}

	private static void givesUpWhatDoesNotCome(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, THINGS, "shield");
		hold(ctx, server);
		ctx.waitFor(mc -> isItem(mc.player.getOffhandItem(), "shield"));
		if (orbs(ctx) == 0) throw new AssertionError("the experience behind glass should still be there");
		ctx.waitTicks(WaitLimits.SECOND);
		expectHeld(ctx, "shield", "with experience that does not come");
		letGo(ctx, server);
	}

	/** Gives the player these things, the first one in hand, and has the AI play. */
	private static void begin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, List<String> things, String offHand) {
		letGo(ctx, server);
		// The player waits a second for more, and would take the new things in the off hand at once. The server hears of it a tick later.
		ctx.waitTicks(WaitLimits.SECOND + 3);
		server.runCommand("xp set @a 0 levels");
		server.runCommand("xp set @a 0 points");
		carry(ctx, server, 0, things);
		server.runCommand("item replace entity @a weapon.offhand with " + offHand);
		ctx.waitFor(mc -> isItem(mc.player.getOffhandItem(), offHand));
		mcp.call(ctx, "get_status");
	}

	/** Lets experience fly to the player from 5 blocks away. */
	private static void fly(TestServerContext server, int points) {
		server.runCommand("summon experience_orb 0.5 " + FEET + " 5.5 {Value:" + points + "}");
	}

	/** Has the player hold the pickaxe in the off hand for experience that does not get to them. */
	private static void hold(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("summon experience_orb " + (CAGE.getX() + 0.5) + " " + CAGE.getY() + " " + (CAGE.getZ() + 0.5) + " {Value:10}");
		ctx.waitFor(mc -> isItem(mc.player.getOffhandItem(), "diamond_pickaxe"));
		ctx.waitTicks(2);
		expectHeld(ctx, "diamond_pickaxe", "with experience that does not come");
	}

	private static void letGo(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("kill @e[type=experience_orb]");
		ctx.waitFor(mc -> orbs(mc.player) == 0);
	}

	private static void expectUntouched(ClientGameTestContext ctx, TestServerContext server, String offHand, String when) {
		fly(server, 10);
		ctx.waitFor(mc -> mc.player.experienceLevel > 0);
		expectBack(ctx, server, SLOT, "diamond_pickaxe", offHand, when);
		if (ctx.computeOnClient(mc -> damage(mc.player, "diamond_pickaxe")) != WORN) throw new AssertionError(when + ": the pickaxe should not be repaired");
	}

	private static void awaitDamage(ClientGameTestContext ctx, String item, int damage, String when) {
		try {
			ctx.waitFor(mc -> damage(mc.player, item) == damage);
		} catch (AssertionError e) {
			throw new AssertionError(when + ": " + item + " should have " + damage + " damage but has " + ctx.computeOnClient(mc -> damage(mc.player, item)), e);
		}
	}

	/** That everything is where it was before, for the server as well. */
	private static void expectBack(ClientGameTestContext ctx, TestServerContext server, int slot, String item, String offHand, String when) {
		ctx.waitFor(mc -> isItem(mc.player.getOffhandItem(), offHand) && isItem(mc.player.getInventory().getItem(slot), item));
		ctx.waitTicks(2);
		for (Player player : players(ctx, server)) {
			if (!isItem(player.getOffhandItem(), offHand) || !isItem(player.getInventory().getItem(slot), item)) {
				throw new AssertionError(when + ": expected " + offHand + " in the off hand and " + item + " in slot " + slot + " but there are "
					+ player.getOffhandItem() + " and " + player.getInventory().getItem(slot));
			}
		}
	}

	private static List<Player> players(ClientGameTestContext ctx, TestServerContext server) {
		return List.of(ctx.computeOnClient(mc -> mc.player), server.computeOnServer(s -> player(s)));
	}

	private static void expectHeld(ClientGameTestContext ctx, String item, String when) {
		ItemStack held = ctx.computeOnClient(mc -> mc.player.getOffhandItem());
		if (!isItem(held, item)) throw new AssertionError(when + ": expected " + item + " in the off hand but there is " + held);
	}

	private static void expectNoLevel(TestServerContext server, String when) {
		float got = server.computeOnServer(s -> player(s).experienceLevel + player(s).experienceProgress);
		if (got != 0) throw new AssertionError(when + ": all experience should go to the pickaxe, but the level is " + got);
	}

	/** The damage of the item, wherever the player has it, or the largest number when they do not. */
	private static int damage(Player player, String item) {
		return IntStream.range(0, player.getInventory().getContainerSize()).mapToObj(player.getInventory()::getItem).filter(stack -> isItem(stack, item))
			.mapToInt(ItemStack::getDamageValue).findFirst().orElse(Integer.MAX_VALUE);
	}

	private static List<SmallFireball> shots(Player player) {
		return player.level().getEntitiesOfClass(SmallFireball.class, new AABB(player.blockPosition()).inflate(40));
	}

	private static int orbs(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> orbs(mc.player));
	}

	private static int orbs(Player player) {
		return player.level().getEntitiesOfClass(ExperienceOrb.class, new AABB(player.blockPosition()).inflate(8)).size();
	}
}
