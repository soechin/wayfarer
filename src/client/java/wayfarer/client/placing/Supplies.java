package wayfarer.client.placing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnFluidBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Hand;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;

import java.util.LinkedHashMap;
import java.util.Map;

/** The blocks the player carries or can take, by the id of the item or of the block that it places, without {@code minecraft:}. Client thread only. */
final class Supplies {
	private Supplies() {
	}

	/** The item that places what is called so, or null. */
	static BlockItem item(String block) {
		if (Carried.item(block) instanceof BlockItem item) return item;
		Block named = BlockSurroundings.block(block);
		return named == null ? null : Carried.placing(named);
	}

	/** Whether that is what is called so. Whoever names the item means whatever it becomes, such as a torch on a wall, and whoever names a block means that one. */
	static boolean isNamed(BlockState placed, String block) {
		return Carried.item(block) instanceof BlockItem || placed.is(BlockSurroundings.block(block));
	}

	/** What the player has to place the block with: what they carry, in creative mode also a new one, or nothing. */
	static ItemStack stack(LocalPlayer player, String block) {
		int slot = slot(player, block);
		if (slot >= 0) return player.getInventory().getItem(slot);
		return left(player, block) > 0 ? new ItemStack(item(block)) : ItemStack.EMPTY;
	}

	/** Takes that in hand, unless the player's hands are busy. */
	static void hold(LocalPlayer player, String block) {
		int slot = slot(player, block);
		if (slot >= 0) Hand.hold(player, slot);
		else Hand.take(player, stack(player, block));
	}

	/** How many the player can still place. */
	static int left(LocalPlayer player, String block) {
		return exists(player, block) ? Carried.toPlace(player, item(block)) : 0;
	}

	/** Whether there is such a block in this world. */
	static boolean exists(LocalPlayer player, String block) {
		BlockItem item = item(block);
		return item != null && Carried.exists(player, item);
	}

	/** The inventory slot to take the block from, the one in hand if possible, or -1 if the player carries none. */
	private static int slot(LocalPlayer player, String block) {
		return Carried.slot(player, item -> is(item, block));
	}

	/** How many the player carries of each block that {@link Placing} can place. */
	static Map<String, Integer> all(LocalPlayer player) {
		Map<String, Integer> all = new LinkedHashMap<>();
		for (ItemStack item : player.getInventory().getNonEquipmentItems()) {
			if (item.getItem() instanceof BlockItem && !goesOnWater(item)) all.merge(Carried.id(item.getItem()), item.getCount(), Integer::sum);
		}
		return all;
	}

	static boolean is(ItemStack item, String block) {
		return item.getItem() instanceof BlockItem placing && placing == item(block);
	}

	/** Vanilla: lily pads and frogspawn are not placed against a block, but where the player looks at water. */
	static boolean goesOnWater(ItemStack item) {
		return item.getItem() instanceof PlaceOnFluidBlockItem;
	}
}
