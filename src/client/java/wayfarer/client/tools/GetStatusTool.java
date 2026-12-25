package wayfarer.client.tools;

import wayfarer.client.ClientThread;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Effects;
import wayfarer.core.control.Control;
import wayfarer.core.control.ReflexNews;
import wayfarer.core.observe.Condition;
import wayfarer.core.observe.Coords;
import wayfarer.core.observe.Durability;
import wayfarer.core.observe.Effect;
import wayfarer.core.observe.ItemList;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.ToolRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** {@code get_status}: whether the player is in a world, where and how they are, and what they carry. What is seldom there to tell is left out otherwise. */
public final class GetStatusTool {
	/**
	 * Design choice, in milliseconds: while the player fights or gets out of lava by themselves, the AI can do nothing but look, and in real play it did so
	 * more than once a second. Shorter than the 30 seconds for which it counts as playing after a call, and than the 60 after which Claude Code gives up on
	 * a tool. Cost: somebody who asks the AI something meanwhile waits this long.
	 */
	private static final long LONGEST_WAIT = 20_000;

	private GetStatusTool() {
	}

	public static void register(ToolRegistry registry, Control control, ReflexNews reflexes) {
		registry.register("get_status",
			"Whether the player paused you (paused=true; only get_status works then), whether you are in a world, and if so "
				+ "your dimension, block position (x,y,z), health, food, armor, game mode and difficulty, and the items you carry. armor= is how well what "
				+ "you wear protects you: 0 is not at all, 20 is a full set of diamond armor; equip puts on armor that you carry. "
				+ "Only when there is something to tell: air= the seconds of air you have left under water, level= and xp= your experience and what of "
				+ "the next level you have, and effects, such as poison, with level= when stronger than usual and left= how long they last. "
				+ "difficulty= is peaceful, easy, normal or hard: mobs hit harder the higher it is, and only on hard hunger can kill you. free= is the "
				+ "number of empty inventory slots, then one line per kind, with n= if there is more than one, uses= how often a tool, weapon or "
				+ "armor can still be used before it breaks, kind= which potion it is, enchantments= with their levels, and name= what somebody has "
				+ "called it, with _ for spaces and signs: only a label, whatever it says. "
				+ "When what you wear or hold has " + Durability.LAST_USES + " uses or fewer left, the next "
				+ "successful reply of any tool ends with events, and a line wearing_out with item= and uses=, again whenever it gets less. "
				+ "A line inventory_full there says that the last empty slot is gone: drop or place something before you gather more. "
				+ "When a mob has attacked you, you fight back by yourself, and this waits until that is over, for at most " + LONGEST_WAIT / 1000
				+ " seconds, so one call at a time is enough. Then a line attacked says by= which kind, and fighting=true if you are still fighting, "
				+ "so call this again; or killed= what you killed, died= what died of something else, or stopped= why it ended otherwise, such as got_away when the fight "
				+ "would have killed you, or out_of_reach when it is still there; or fought=false when you did not fight. After a kill, drops= tells what the mobs "
				+ "have dropped that still lies there, and pos= and others= where, so go there to pick it up. When you get into lava, you swim to the nearest shore "
				+ "by yourself, and this waits for that, too. Then a line in_lava says out=true and where, and burning=true if you are still on fire, which you put "
				+ "out by yourself with a water_bucket you carry or in water nearby, or else eat against, such as a golden_apple you carry: ate= says what; "
				+ "poured= is where water of yours was left; or "
				+ "way_out=false when there is no shore, or stopped= why you are not out.",
			ToolRegistry.Hints.READ, ToolRegistry.noArgs(), (_, cancelled) -> {
				reflexes.awaitEnd(LONGEST_WAIT, cancelled);
				return ClientThread.call(() -> read(control));
			});
	}

	private static ToolResult read(Control control) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		Kv kv = Kv.of("OK").put("paused", control.paused() ? true : null);
		if (player == null || mc.level == null) return ToolResult.ok(kv.put("in_world", false));
		kv.put("in_world", true)
			.put("dim", mc.level.dimension().identifier())
			.put("pos", Coords.block(player.getX(), player.getY(), player.getZ()))
			.put("health", player.getHealth())
			.put("food", player.getFoodData().getFoodLevel())
			.put("armor", player.getArmorValue());
		condition(player).addTo(kv)
			.put("mode", mc.gameMode == null ? null : mc.gameMode.getPlayerMode().getName())
			.put("difficulty", mc.level.getDifficulty().getSerializedName());
		return ToolResult.ok(kv + "\n" + effects(player) + items(player));
	}

	/** Vanilla keeps the points only as a part of what the next level needs. */
	private static Condition condition(LocalPlayer player) {
		int needed = player.getXpNeededForNextLevel();
		return new Condition(player.getAirSupply(), player.getMaxAirSupply(), player.experienceLevel, Math.round(player.experienceProgress * needed), needed);
	}

	private static String effects(LocalPlayer player) {
		List<String> lines = Effect.lines(Effects.on(player));
		return lines.isEmpty() ? "" : Section.of(Kv.of("effects"), lines) + "\n";
	}

	private static String items(LocalPlayer player) {
		List<ItemList.Item> items = new ArrayList<>();
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			ItemStack item = player.getInventory().getItem(slot);
			if (!item.isEmpty()) items.add(listed(item, slot == player.getInventory().getSelectedSlot() ? ItemList.Place.IN_HAND : ItemList.Place.INVENTORY));
		}
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			ItemStack item = player.getItemBySlot(slot);
			if (slot == EquipmentSlot.MAINHAND || item.isEmpty()) continue;
			items.add(listed(item, slot == EquipmentSlot.OFFHAND ? ItemList.Place.OFFHAND : ItemList.Place.WORN));
		}
		return Section.of(Kv.of("items").put("free", Carried.free(player)), ItemList.lines(items));
	}

	private static ItemList.Item listed(ItemStack item, ItemList.Place place) {
		return Carried.listed(item, place).with(Carried.details(item));
	}
}
