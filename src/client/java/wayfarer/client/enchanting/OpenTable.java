package wayfarer.client.enchanting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import wayfarer.client.control.MenuClicks;
import wayfarer.client.world.Carried;
import wayfarer.core.enchanting.EnchantRules;
import wayfarer.core.enchanting.EnchantRules.Choice;
import wayfarer.core.enchanting.EnchantRules.Piece;
import wayfarer.core.enchanting.EnchantRules.Purse;
import wayfarer.core.enchanting.Offer;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** An enchanting table that is open on the player's screen: the item in it, and what it offers. Client thread only. */
final class OpenTable {
	/** Vanilla: where the item lies ({@code EnchantmentMenu.quickMoveStack}). */
	private static final int ITEM_SLOT = 0;
	/** Vanilla: where the lapis lazuli lies (the same). */
	private static final int LAPIS_SLOT = 1;

	private final LocalPlayer player;
	private final EnchantmentMenu menu;
	private final MenuClicks clicks;
	/** Where the item came from, or null before that. */
	private Slot from;

	OpenTable(LocalPlayer player, EnchantmentMenu menu) {
		this.player = player;
		this.menu = menu;
		this.clicks = new MenuClicks(player, menu);
	}

	/** What the rules have to know of a stack. */
	private static Piece piece(ItemStack stack) {
		return new Piece(Carried.stack(stack), stack.isEnchantable(), enchantments(stack));
	}

	/** In alphabetical order, because vanilla has none. */
	private static List<String> enchantments(ItemStack stack) {
		return EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().stream().map(entry -> text(entry.getKey(), entry.getIntValue())).sorted().toList();
	}

	private static String text(Holder<Enchantment> enchantment, int level) {
		return enchantment.unwrapKey().orElseThrow().identifier().toShortString() + ":" + level;
	}

	/** What the player has now to pay with. */
	static Purse purse(LocalPlayer player) {
		return new Purse(player.experienceLevel, player.getInventory().getNonEquipmentItems().stream().filter(OpenTable::pays)
			.mapToInt(ItemStack::getCount).sum(), player.hasInfiniteMaterials());
	}

	/** Whether the AI may pay with it. Design choice: not with renamed lapis lazuli, because the player keeps that for something. */
	private static boolean pays(ItemStack stack) {
		return stack.is(Items.LAPIS_LAZULI) && stack.getComponentsPatch().isEmpty();
	}

	/** Which of these stacks to put into the table, with what the player has now. */
	static Choice choose(LocalPlayer player, String item, Integer option, List<ItemStack> stacks) {
		return EnchantRules.choose(item, option, stacks.stream().map(OpenTable::piece).toList(), purse(player), Carried.free(player));
	}

	/** Puts one of the item into the table, or answers why that is not possible. */
	ToolResult putIn(String item, Integer option) {
		List<Slot> carried = clicks.inventory();
		Choice choice = choose(player, item, option, carried.stream().map(Slot::getItem).toList());
		if (choice.answer() != null) return choice.answer();
		from = carried.get(choice.piece());
		clicks.move(from, 1, menu.getSlot(ITEM_SLOT));
		return null;
	}

	/** What lies in the table. */
	ItemStack item() {
		return menu.getSlot(ITEM_SLOT).getItem();
	}

	/** The enchantments of what lies in the table. */
	List<String> enchantments() {
		return enchantments(item());
	}

	/** Pays with lapis lazuli and presses the button of the option, all in this tick, so that nothing can come in between. */
	void take(int option) {
		int more = player.hasInfiniteMaterials() ? 0 : option;
		for (Slot slot : clicks.inventory()) {
			if (more == 0) break;
			if (!pays(slot.getItem())) continue;
			int some = Math.min(slot.getItem().getCount(), more);
			clicks.move(slot, some, menu.getSlot(LAPIS_SLOT));
			more -= some;
		}
		Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId, option - 1);
	}

	/** Whether the inventory has no room for what still lies in the table. Vanilla then throws it on the ground when the table closes. */
	boolean isStuck() {
		return !item().isEmpty() && Carried.tooMuch(player, Stream.of(item().copy())) != null;
	}

	/** Takes the item out, to where it came from if it still fits there. What finds no room stays in the table. */
	void takeOut() {
		ItemStack there = from.getItem();
		boolean fits = there.isEmpty() || ItemStack.isSameItemSameComponents(there, item()) && there.getCount() < from.getMaxStackSize(there);
		if (fits) clicks.move(menu.getSlot(ITEM_SLOT), 1, from);
		else clicks.moveAll(menu.getSlot(ITEM_SLOT));
	}

	/** All three offers, as far as the server has told them. It sends the levels first, then the enchantments, and then the levels of those. */
	List<Offer> offers() {
		Registry<Enchantment> enchantments = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		return IntStream.range(0, menu.costs.length).mapToObj(i -> new Offer(i + 1, menu.costs[i], menu.levelClue[i] < 0 ? null
			: enchantments.get(menu.enchantClue[i]).map(enchantment -> text(enchantment, menu.levelClue[i])).orElse(null))).toList();
	}
}
