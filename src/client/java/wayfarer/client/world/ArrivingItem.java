package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.items.ArrivalProgress;
import wayfarer.core.items.ArrivalProgress.Seen;
import wayfarer.core.items.Arrivals;
import wayfarer.core.items.Gain;
import wayfarer.core.observe.ItemList;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/** An item that is about to come to the player from somewhere near, such as a catch out of the water, if one does, and what becomes of it. */
public final class ArrivingItem {
	/**
	 * Design choice: how near to where it starts it is looked for, in blocks. Vanilla: a catch starts at the bobber with a tenth of the way to the
	 * player as its speed ({@code FishingHook.retrieve}), so it is 1.2 blocks away after a tick. Cost: what somebody else drops there at that very
	 * moment can be taken for it.
	 */
	private static final double AROUND = 3;
	/**
	 * Vanilla: an item joins another of its kind that is half a block away ({@code ItemEntity.mergeWithNeighbours}). Design choice: looked for
	 * within this many blocks, as the client can be a tick behind. Cost: when an item is destroyed this near to another one, that is taken for it.
	 */
	public static final double JOINED = 1;

	private final LocalPlayer player;
	private final Vec3 from;
	private final Predicate<ItemEntity> isNew;
	/** What the player had before. */
	private final List<ItemList.Item> before;
	private ArrivalProgress progress = new ArrivalProgress();
	/** What it is, as it was at first, or null while there is nothing. Vanilla takes away from the item what somebody picks up. */
	private ItemList.Item what;
	/** The item in the world that it is, or null when the player had it before the client saw any. */
	private ItemEntity item;
	private Seen seen = Seen.NOTHING;
	/**
	 * How many of it the player has. Vanilla: when the inventory has room for only some, they get those and the rest stays in the world, but the
	 * client is not told that it is less now ({@code ItemEntity.playerTouch}, {@code Inventory.add}).
	 */
	private int got;
	private boolean over;

	/**
	 * @param from   where it starts
	 * @param isNew  whether an item near there can be the one
	 * @param before the {@link #inventory} before it can have come
	 */
	public ArrivingItem(LocalPlayer player, Vec3 from, Predicate<ItemEntity> isNew, List<ItemList.Item> before) {
		this.player = player;
		this.from = from;
		this.isNew = isNew;
		this.before = before;
	}

	/** Every slot, also the off hand: vanilla fills up a stack that is there first ({@code Inventory.getSlotWithRemainingSpace}). */
	public static List<ItemList.Item> inventory(LocalPlayer player) {
		Inventory inventory = player.getInventory();
		return IntStream.range(0, inventory.getContainerSize()).mapToObj(slot -> listed(inventory.getItem(slot))).toList();
	}

	/** The items near where one is going to start. */
	public static List<ItemEntity> around(LocalPlayer player, Vec3 from) {
		return around(player, from, AROUND, _ -> true);
	}

	private static List<ItemEntity> around(LocalPlayer player, Vec3 at, double within, Predicate<ItemEntity> which) {
		return player.level().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(within), which);
	}

	private static ItemList.Item listed(ItemStack stack) {
		return Carried.listed(stack, ItemList.Place.INVENTORY).with(Carried.details(stack));
	}

	/**
	 * Whether it is known what became of it. Asked in every tick from when it starts. What lies somewhere is followed again when it goes from
	 * there: the player picks it up as soon as they have room for it.
	 */
	public boolean over() {
		boolean goes = over && (seen == Seen.LYING || seen == Seen.MOVING) && item.isRemoved();
		if (over && !goes) return true;
		if (goes) progress = new ArrivalProgress();
		look();
		over = progress.over(seen);
		if (over && seen == Seen.GONE) join();
		return over;
	}

	private void look() {
		if (what == null) {
			item = around(player, from, AROUND, isNew).stream().findFirst().orElse(null);
			what = item == null ? Gain.first(before, inventory(player)) : listed(item.getItem());
		}
		if (what == null) return;
		got = Math.clamp(Gain.of(what.id(), before, inventory(player)), got, what.count());
		if (got == what.count()) seen = Seen.CARRIED;
		else if (item.isRemoved()) seen = Seen.GONE;
		else seen = ItemFlight.of(item).lies() ? Seen.LYING : Seen.MOVING;
	}

	/** It has been destroyed, or it has joined another one, which lies there in its place. */
	private void join() {
		around(player, item.position(), JOINED, one -> Carried.id(one.getItem().getItem()).equals(what.id())).stream().findFirst().ifPresent(other -> {
			item = other;
			seen = Seen.LYING;
		});
	}

	/** Adds it to the others, if one came, once it is {@link #over}. */
	public void tell(Arrivals arrivals) {
		switch (seen) {
			case NOTHING -> {
			}
			case CARRIED -> arrivals.carried(what);
			case MOVING, LYING -> arrivals.lies(what, got, BlockSurroundings.text(item.blockPosition()));
			case GONE -> arrivals.lost(what, got);
		}
	}

	/** The same when there is no time to wait until it is over. */
	public void tellNow(Arrivals arrivals) {
		if (!over() && (seen == Seen.MOVING || seen == Seen.GONE)) arrivals.coming(what, got);
		else tell(arrivals);
	}
}
