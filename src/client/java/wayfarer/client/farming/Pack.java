package wayfarer.client.farming;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.road.Gathering;
import wayfarer.client.world.Carried;
import wayfarer.core.breaking.ToolChoice.Wear;
import wayfarer.core.farming.Crop;
import wayfarer.core.farming.FieldRules.Hoe;
import wayfarer.core.farming.Supplies;

import java.util.Comparator;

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
	public boolean hasRoom(Crop crop) {
		return gathering.hasRoom(crop.drops().stream().map(id -> Carried.item(id).getDefaultInstance()));
	}

	@Override
	public Hoe hoe() {
		Item hoe = toTill();
		return hoe == null ? Hoe.NONE : wear(hoe) == Wear.NEARLY_BROKEN ? Hoe.WEARS_OUT : Hoe.GOOD;
	}

	/**
	 * The hoe to till with, or null without one: the one that is the least pity, as for the tools to dig with. Cost: of several of the same kind only the one
	 * is looked at that would be used, so a good one can hide behind one that is about to break.
	 */
	Item toTill() {
		return player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(ItemTags.HOES)).map(ItemStack::getItem).distinct()
			.min(Comparator.comparing(this::wear)).orElse(null);
	}

	private Wear wear(Item hoe) {
		ItemStack stack = player.getInventory().getItem(Carried.slot(player, one -> one.is(hoe)));
		Integer uses = Carried.uses(stack);
		return uses == null ? Wear.NONE : Wear.of(Carried.precious(stack), stack.isEnchanted(), false, 1, uses);
	}
}
