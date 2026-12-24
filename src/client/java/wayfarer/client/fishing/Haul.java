package wayfarer.client.fishing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemFlight;
import wayfarer.core.fishing.CatchProgress;
import wayfarer.core.fishing.CatchProgress.Seen;
import wayfarer.core.fishing.Catches;
import wayfarer.core.observe.ItemList;

import java.util.List;
import java.util.function.Predicate;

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
	private final CatchProgress progress = new CatchProgress();
	/** The catch, or null while there is none. */
	private ItemEntity item;
	/** What it was at first. Vanilla takes away from it what somebody picks up. */
	private ItemStack stack;
	/** How many of it the player carried before. */
	private int before;

	/** To be made when the line is about to be reeled in, while the bobber is still there. */
	Haul(LocalPlayer player) {
		this.player = player;
		bobber = player.fishing.position();
		others = around(bobber, AROUND, _ -> true);
	}

	/** Whether it is known what became of it. Asked in every tick once the line is in. */
	boolean over() {
		return progress.over(seen());
	}

	private Seen seen() {
		look();
		if (item == null) return Seen.NOTHING;
		if (item.isRemoved()) return isCarried() ? Seen.CARRIED : Seen.GONE;
		return new ItemFlight(item.position(), item.getDeltaMovement(), item.onGround()).lies() ? Seen.LYING : Seen.MOVING;
	}

	private void look() {
		if (item != null) return;
		item = around(bobber, AROUND, one -> !others.contains(one)).stream().findFirst().orElse(null);
		if (item == null) return;
		stack = item.getItem().copy();
		before = Carried.count(player, stack.getItem());
	}

	private boolean isCarried() {
		return item.isRemoved() && Carried.count(player, stack.getItem()) > before;
	}

	private List<ItemEntity> around(Vec3 at, double within, Predicate<ItemEntity> which) {
		return player.level().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(within), which);
	}

	/** Adds it to what was caught, as it is now. */
	void tell(Catches catches) {
		look();
		if (item == null) return;
		ItemList.Item listed = Carried.listed(stack, ItemList.Place.INVENTORY).with(Carried.details(stack));
		if (isCarried()) {
			catches.carried(listed);
			return;
		}
		// One that is gone has been destroyed, or it has joined another one.
		ItemEntity there = item.isRemoved() ? around(item.position(), JOINED, one -> one.getItem().is(stack.getItem())).stream().findFirst().orElse(null) : item;
		if (there == null) catches.lost(listed);
		else catches.lies(listed, BlockSurroundings.text(there.blockPosition()));
	}
}
