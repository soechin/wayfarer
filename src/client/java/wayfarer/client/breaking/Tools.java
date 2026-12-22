package wayfarer.client.breaking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.breaking.SpecialDrops;
import wayfarer.core.breaking.ToolChoice;

import java.util.ArrayList;
import java.util.List;

/** Finds the tool for a block among all that the player carries, and takes it in hand. Client thread only. */
final class Tools {
	/**
	 * The item to break a block with.
	 *
	 * @param slot     its number in {@link Inventory}
	 * @param progress the part of the block it breaks in one tick
	 */
	record Tool(int slot, float progress) {
	}

	private Tools() {
	}

	/** The best tool for the block, or null if the block drops nothing with any. */
	static Tool best(LocalPlayer player, BlockState state, BlockPos pos) {
		List<ToolChoice.Slot> slots = slots(player, state, pos);
		int best = ToolChoice.best(slots, player.getInventory().getSelectedSlot());
		return best < 0 ? null : new Tool(best, slots.get(best).progress());
	}

	/**
	 * Takes the tool in hand. One that is not in the hotbar changes places with what is in the hotbar slot that vanilla picks:
	 * the first empty one, otherwise the first with nothing enchanted, both counted from the one in hand. Cost: what was there
	 * goes to the inventory. While a screen is open or the player uses an item it does nothing: no hit counts then, and the
	 * player may be moving items or eating.
	 */
	static void hold(LocalPlayer player, Tool tool) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() != null || player.isUsingItem()) return;
		Inventory inventory = player.getInventory();
		int slot = tool.slot();
		if (!Inventory.isHotbarSlot(slot)) {
			slot = inventory.getSuitableHotbarSlot();
			// As pressing a number key over the item in the inventory does. Vanilla: the menu numbers these slots like the
			// inventory (InventoryMenu.INV_SLOT_START).
			mc.gameMode.handleContainerInput(player.inventoryMenu.containerId, tool.slot(), slot, ContainerInput.SWAP, player);
		}
		inventory.setSelectedSlot(slot);
	}

	/** What each inventory slot would do to the block. */
	private static List<ToolChoice.Slot> slots(LocalPlayer player, BlockState state, BlockPos pos) {
		Inventory inventory = player.getInventory();
		ItemStack held = inventory.getSelectedItem();
		boolean creative = player.hasInfiniteMaterials();
		List<ToolChoice.Slot> slots = new ArrayList<>();
		try {
			for (ItemStack item : List.copyOf(inventory.getNonEquipmentItems())) {
				// Vanilla answers only for the item in hand. Nothing else sees the item change, as it is put back at once.
				inventory.setSelectedItem(item);
				// Vanilla: a spear attacks only when the key goes down, so holding it breaks nothing (Minecraft.continueAttack).
				boolean breaks = (Inventory.isHotbarSlot(slots.size()) || item.has(DataComponents.TOOL))
					&& item.canDestroyBlock(state, player.level(), pos, player) && !item.has(DataComponents.PIERCING_WEAPON);
				slots.add(new ToolChoice.Slot(!breaks ? 0 : creative ? 1 : progress(player, item, state, pos),
					creative || drops(player, item, state), creative ? ToolChoice.Wear.NONE : wear(item)));
			}
		} finally {
			// Also when an item of another mod fails: the player must not end up with a copy of it in hand.
			inventory.setSelectedItem(held);
		}
		return slots;
	}

	/** Whether the block drops something when broken with the item, which is in hand. */
	private static boolean drops(LocalPlayer player, ItemStack item, BlockState state) {
		return player.hasCorrectToolForDrops(state)
			&& SpecialDrops.allow(BlockSurroundings.id(state), item.is(Items.SHEARS), hasSilkTouch(item));
	}

	private static boolean hasSilkTouch(ItemStack item) {
		return item.getEnchantments().keySet().stream().anyMatch(enchantment -> enchantment.is(Enchantments.SILK_TOUCH));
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
		boolean precious = item.isValidRepairItem(new ItemStack(Items.DIAMOND)) || item.isValidRepairItem(new ItemStack(Items.NETHERITE_INGOT));
		// Shears take leaves as they are, too, instead of the saplings and apples in them.
		boolean silkTouch = item.is(Items.SHEARS) || hasSilkTouch(item);
		return ToolChoice.Wear.of(precious, item.isEnchanted(), silkTouch, item.getMaxDamage() - item.getDamageValue());
	}
}
