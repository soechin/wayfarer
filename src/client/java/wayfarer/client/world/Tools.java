package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.breaking.BreakProgress;
import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.breaking.ToolRules;
import wayfarer.core.breaking.ToolWish;
import wayfarer.core.observe.ItemList;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.Stream;

/** Finds the tool for a block among all that the player carries. Client thread only. */
public final class Tools {
	/**
	 * Those that an ordinary player gets one after the other, the simplest first. One of copper or gold is as good as one of them. Vanilla: besides a pickaxe
	 * only snow and cobwebs need a tool to drop anything ({@code requiresCorrectToolForDrops} in {@code Blocks}). With an axe or a hoe, what is made for it is
	 * only broken faster.
	 */
	private static final List<Item> NEEDED = List.of(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.WOODEN_SHOVEL,
		Items.WOODEN_SWORD, Items.WOODEN_AXE, Items.WOODEN_HOE);

	/**
	 * The item to break a block with.
	 *
	 * @param slot     its number in {@link Inventory}
	 * @param progress the part of the block it breaks in one tick
	 */
	public record Tool(int slot, float progress) {
	}

	private Tools() {
	}

	/** The game ticks it takes to break the block with the best tool, or none if nothing breaks it or not in a reasonable time. */
	public static OptionalInt ticks(LocalPlayer player, BlockState state, BlockPos pos) {
		return ticks(player, state, pos, ToolWish.ANY);
	}

	/** The same with a tool as the AI wants it. */
	public static OptionalInt ticks(LocalPlayer player, BlockState state, BlockPos pos, ToolWish wish) {
		Tool tool = best(player, state, pos, wish);
		if (tool == null) return OptionalInt.empty();
		int ticks = BreakProgress.ticks(tool.progress());
		return BreakProgress.tooSlow(ticks) ? OptionalInt.empty() : OptionalInt.of(ticks);
	}

	/**
	 * Whether {@code break_block} breaks the block: the rules let it, and the player can with what they carry. Nobody can break bedrock or a nether portal, for
	 * example. An answer that tells the AI to break it has to ask this first.
	 */
	public static boolean mayBreak(LocalPlayer player, BlockPos pos) {
		return BlockSurroundings.mayBreak(player, pos, false) && ticks(player, player.level().getBlockState(pos), pos).isPresent();
	}

	/** What comes of breaking the block with the best tool. */
	public static ToolChoice.Outcome outcome(LocalPlayer player, BlockState state, BlockPos pos) {
		return outcome(player, state, pos, ToolWish.ANY);
	}

	/** The same with a tool as the AI wants it. */
	public static ToolChoice.Outcome outcome(LocalPlayer player, BlockState state, BlockPos pos, ToolWish wish) {
		return ToolChoice.outcome(slots(player, state, pos, wish), player.getInventory().getSelectedSlot());
	}

	/**
	 * Whether the best tool for the block is one that is made for it, as an axe is for logs, or none is needed, as in creative mode. Blocks that drop something
	 * all the same are broken without one as well, but much slower.
	 */
	public static boolean isMadeFor(LocalPlayer player, BlockState state, BlockPos pos, ToolWish wish) {
		return player.hasInfiniteMaterials() || item(player, state, pos, wish).isCorrectToolForDrops(state);
	}

	/** Whether the best tool for the block has silk touch, so that the block drops itself. */
	public static boolean hasSilkTouch(LocalPlayer player, BlockState state, BlockPos pos, ToolWish wish) {
		return hasSilkTouch(item(player, state, pos, wish));
	}

	private static ItemStack item(LocalPlayer player, BlockState state, BlockPos pos, ToolWish wish) {
		Tool tool = best(player, state, pos, wish);
		return tool == null ? ItemStack.EMPTY : player.getInventory().getItem(tool.slot());
	}

	/** Why the AI cannot have such a tool for any block, or null. */
	public static ToolResult refusal(LocalPlayer player, ToolWish wish) {
		if (wish.item() != null) {
			Item item = Carried.item(wish.item());
			if (item == null) return Carried.noItem(wish.item());
			if (!isTool(item.getDefaultInstance())) return ToolRules.noTool(wish.item());
		}
		return wish.isAny() || carried(player).anyMatch(stack -> fits(wish, stack)) ? null : ToolRules.missing(wish, listed(player));
	}

	/** Why such a tool will not do for the block, or null. */
	public static ToolResult refusal(LocalPlayer player, BlockState state, BlockPos pos, ToolWish wish) {
		ToolResult refused = refusal(player, wish);
		if (refused != null || wish.isAny()) return refused;
		if (best(player, state, pos, wish) == null) return ToolRules.breaksNothing(wish, BlockSurroundings.id(state));
		return outcome(player, state, pos, wish) == ToolChoice.Outcome.NO_DROP ? noDrop(player, state, wish) : null;
	}

	/** The answer when the block drops nothing with such a tool. */
	public static ToolResult noDrop(LocalPlayer player, BlockState state, ToolWish wish) {
		return ToolRules.noDrop(wish, BlockSurroundings.id(state), needed(state), listed(player));
	}

	private static Stream<ItemStack> carried(LocalPlayer player) {
		return player.getInventory().getNonEquipmentItems().stream().filter(Tools::isTool);
	}

	private static List<ItemList.Item> listed(LocalPlayer player) {
		return carried(player).map(stack -> Carried.listed(stack).with(Carried.details(stack))).toList();
	}

	/** Whether it is made to break blocks. Vanilla: so is a sword, for cobwebs. */
	public static boolean isTool(ItemStack stack) {
		return stack.has(DataComponents.TOOL);
	}

	/** A book holds enchantments as well, but breaks nothing. */
	private static boolean fits(ToolWish wish, ItemStack stack) {
		return isTool(stack) && wish.fits(Carried.id(stack.getItem()), Carried.details(stack).enchantments());
	}

	/** Id of the simplest tool that is made for the block, so that it drops something, or null if there is none. */
	public static String needed(BlockState state) {
		return NEEDED.stream().filter(tool -> new ItemStack(tool).isCorrectToolForDrops(state)).findFirst().map(Carried::id).orElse(null);
	}

	/** The same when the block drops something although the player breaks it with none such, as a log without an axe; otherwise null. */
	public static String missing(LocalPlayer player, BlockState state, BlockPos pos, ToolWish wish) {
		return outcome(player, state, pos, wish) == ToolChoice.Outcome.NO_DROP || isMadeFor(player, state, pos, wish) ? null : needed(state);
	}

	/** What the AI is told once the block is broken with the best tool and drops nothing for want of a better one, or null. */
	public static String lost(LocalPlayer player, BlockState state, BlockPos pos, ToolWish wish) {
		return outcome(player, state, pos, wish) == ToolChoice.Outcome.NO_DROP ? ToolRules.lost(BlockSurroundings.id(state), needed(state)) : null;
	}

	/** The best tool for the block, or null if nothing breaks it. */
	public static Tool best(LocalPlayer player, BlockState state, BlockPos pos, ToolWish wish) {
		List<ToolChoice.Slot> slots = slots(player, state, pos, wish);
		int best = ToolChoice.best(slots, player.getInventory().getSelectedSlot());
		return best < 0 ? null : new Tool(best, slots.get(best).progress());
	}

	/** What each inventory slot would do to the block. One that the AI does not want breaks nothing. */
	private static List<ToolChoice.Slot> slots(LocalPlayer player, BlockState state, BlockPos pos, ToolWish wish) {
		Inventory inventory = player.getInventory();
		ItemStack held = inventory.getSelectedItem();
		boolean creative = player.hasInfiniteMaterials();
		List<ToolChoice.Slot> slots = new ArrayList<>();
		try {
			for (ItemStack item : List.copyOf(inventory.getNonEquipmentItems())) {
				// Vanilla answers only for the item in hand. Nothing else sees the item change, as it is put back at once.
				inventory.setSelectedItem(item);
				// Vanilla: a spear attacks only when the key goes down, so holding it breaks nothing (Minecraft.continueAttack).
				boolean fits = fits(wish, item);
				boolean breaks = (Inventory.isHotbarSlot(slots.size()) || item.isEmpty() || item.has(DataComponents.TOOL))
					&& item.canDestroyBlock(state, player.level(), pos, player) && !item.has(DataComponents.PIERCING_WEAPON) && (wish.isAny() || fits);
				slots.add(new ToolChoice.Slot(!breaks ? 0 : creative ? 1 : progress(player, item, state, pos),
					creative || player.hasCorrectToolForDrops(state), creative ? ToolChoice.Wear.NONE : wear(item), wish.turn(fits, item.getEnchantments().size())));
			}
		} finally {
			// Also when an item of another mod fails: the player must not end up with a copy of it in hand.
			inventory.setSelectedItem(held);
		}
		return slots;
	}

	/**
	 * The part of the block that the item breaks in one tick once it is in hand. Vanilla reads the efficiency enchantment from
	 * {@link Attributes#MINING_EFFICIENCY}, which the server sets only after a change of items, so for now it is that of the
	 * item held before. Derived: {@code Player.getDestroySpeed} adds it to the speed of an item faster than 1 before anything
	 * else is multiplied, so the progress grows in proportion to that sum.
	 */
	private static float progress(LocalPlayer player, ItemStack item, BlockState state, BlockPos pos) {
		float progress = state.getDestroyProgress(player, player.level(), pos);
		float speed = item.getDestroySpeed(state);
		if (speed <= 1) return progress;
		return (float) (progress * (speed + efficiency(item)) / (speed + player.getAttributeValue(Attributes.MINING_EFFICIENCY)));
	}

	private static double efficiency(ItemStack item) {
		double[] sum = {0};
		item.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
			if (attribute.equals(Attributes.MINING_EFFICIENCY)) sum[0] += modifier.amount();
		});
		return sum[0];
	}

	private static ToolChoice.Wear wear(ItemStack item) {
		if (!item.isDamageableItem()) return ToolChoice.Wear.NONE;
		// Shears take leaves as they are, too, instead of the saplings and apples in them.
		boolean silkTouch = item.is(Items.SHEARS) || hasSilkTouch(item);
		var tool = item.get(DataComponents.TOOL);
		return ToolChoice.Wear.of(Carried.precious(item), item.isEnchanted(), silkTouch, tool == null ? 0 : tool.damagePerBlock(),
			item.getMaxDamage() - item.getDamageValue());
	}

	private static boolean hasSilkTouch(ItemStack item) {
		return item.getEnchantments().keySet().stream().anyMatch(enchantment -> enchantment.is(Enchantments.SILK_TOUCH));
	}
}
