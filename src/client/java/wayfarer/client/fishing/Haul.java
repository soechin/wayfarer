package wayfarer.client.fishing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemFlight;
import wayfarer.core.fishing.CatchProgress;
import wayfarer.core.fishing.CatchProgress.Seen;
import wayfarer.core.fishing.Catches;
import wayfarer.core.fishing.Gain;
import wayfarer.core.observe.ItemList;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/** What comes out of the water with one pull at the line, if anything does, and what becomes of it. */
final class Haul {
	/**
	 * Design choice: how near to the bobber the catch is looked for, in blocks. Vanilla: it starts there with a tenth of the way to the player as
	 * its speed ({@code FishingHook.retrieve}), so it is 1.2 blocks away after a tick. Cost: what somebody else drops there at that very moment
	 * can be taken for it.
	 */
	private static final double AROUND = 3;
	/** As for an ender eye that joins another one: vanilla joins items that are half a block apart ({@code ItemEntity.mergeWithNeighbours}). */
	private static final double JOINED = 1;

	private final LocalPlayer player;
	private final Vec3 bobber;
	/** The items that were there before. */
	private final List<ItemEntity> others;
	/** What the player had before. */
	private final List<ItemList.Item> before;
	private final CatchProgress progress = new CatchProgress();
	/** What was caught, as it was at first, or null while there is nothing. Vanilla takes away from the item what somebody picks up. */
	private ItemList.Item caught;
	/** The item in the world that it is, or null when the player had it before the client saw any. */
	private ItemEntity item;

	/** To be made when the line is about to be reeled in, while the bobber is still there. */
	Haul(LocalPlayer player) {
		this.player = player;
		bobber = player.fishing.position();
		others = around(bobber, AROUND, _ -> true);
		before = inventory();
	}

	/** Whether it is known what became of it. Asked in every tick once the line is in. */
	boolean over() {
		return progress.over(seen());
	}

	private Seen seen() {
		look();
		if (caught == null) return Seen.NOTHING;
		if (item == null || item.isRemoved()) return Gain.of(caught.id(), before, inventory()) > 0 ? Seen.CARRIED : Seen.GONE;
		return new ItemFlight(item.position(), item.getDeltaMovement(), item.onGround()).lies() ? Seen.LYING : Seen.MOVING;
	}

	private void look() {
		if (caught != null) return;
		item = around(bobber, AROUND, one -> !others.contains(one)).stream().findFirst().orElse(null);
		caught = item == null ? Gain.first(before, inventory()) : listed(item.getItem());
	}

	/** Every slot, also the off hand: vanilla fills up a stack that is there first ({@code Inventory.getSlotWithRemainingSpace}). */
	private List<ItemList.Item> inventory() {
		Inventory inventory = player.getInventory();
		return IntStream.range(0, inventory.getContainerSize()).mapToObj(slot -> listed(inventory.getItem(slot))).toList();
	}

	private static ItemList.Item listed(ItemStack stack) {
		return Carried.listed(stack, ItemList.Place.INVENTORY).with(Carried.details(stack));
	}

	private List<ItemEntity> around(Vec3 at, double within, Predicate<ItemEntity> which) {
		return player.level().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(within), which);
	}

	/** Adds it to what was caught, once it is {@link #over}. */
	void tell(Catches catches) {
		switch (seen()) {
			case NOTHING -> {
			}
			case CARRIED -> catches.carried(caught);
			case MOVING, LYING -> catches.lies(caught, at(item));
			case GONE -> {
				// It has been destroyed, or it has joined another one.
				ItemEntity other = around(item.position(), JOINED, one -> Carried.id(one.getItem().getItem()).equals(caught.id())).stream().findFirst().orElse(null);
				if (other == null) catches.lost(caught);
				else catches.lies(caught, at(other));
			}
		}
	}

	/** The same when there is no time to wait until it is over. */
	void tellNow(Catches catches) {
		switch (seen()) {
			case MOVING, GONE -> catches.coming(caught);
			case NOTHING, CARRIED, LYING -> tell(catches);
		}
	}

	private static String at(ItemEntity item) {
		return BlockSurroundings.text(item.blockPosition());
	}
}
