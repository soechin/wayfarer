package wayfarer.client.farming;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.road.Gathering;
import wayfarer.client.world.Carried;
import wayfarer.core.breaking.ToolChoice.Wear;
import wayfarer.core.farming.Crop;
import wayfarer.core.farming.FieldRules.Hoe;
import wayfarer.core.farming.Supplies;

import java.util.Comparator;
import java.util.stream.IntStream;

/** What the player carries for a field, as it is when it is asked. Client thread only. */
final class Pack implements Supplies {
	private final LocalPlayer player;
	private final Gathering gathering;

	Pack(LocalPlayer player, Gathering gathering) {
		this.player = player;
		this.gathering = gathering;
	}

	@Override
	public int seeds(Crop crop) {
		return Carried.toPlace(player, Carried.item(crop.seed()));
	}

	@Override
	public boolean hasInOffHand(Crop crop) {
		return player.getOffhandItem().is(Carried.item(crop.seed()));
	}

	@Override
	public boolean hasRoom(Crop crop) {
		return gathering.hasRoom(crop.drops().stream().map(id -> Carried.item(id).getDefaultInstance()));
	}

	@Override
	public Hoe hoe() {
		int slot = toTill();
		return slot < 0 ? Hoe.NONE : wear(slot) == Wear.NEARLY_BROKEN ? Hoe.WEARS_OUT : Hoe.GOOD;
	}

	/**
	 * The inventory slot with the hoe to till with, or -1 without one: the one that is the least pity, as for the tools to dig with, and of several like that the
	 * one in hand, then the first.
	 */
	int toTill() {
		Inventory inventory = player.getInventory();
		return IntStream.range(0, Inventory.INVENTORY_SIZE).filter(slot -> inventory.getItem(slot).is(ItemTags.HOES)).boxed()
			.min(Comparator.comparing(this::wear).thenComparing(slot -> slot != inventory.getSelectedSlot())).orElse(-1);
	}

	private Wear wear(int slot) {
		ItemStack stack = player.getInventory().getItem(slot);
		Integer uses = Carried.uses(stack);
		return uses == null ? Wear.NONE : Wear.of(Carried.precious(stack), stack.isEnchanted(), false, 1, uses);
	}
}
