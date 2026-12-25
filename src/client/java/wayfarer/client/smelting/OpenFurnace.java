package wayfarer.client.smelting;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import wayfarer.client.control.MenuClicks;
import wayfarer.client.mixin.FurnaceMenuAccessor;
import wayfarer.client.world.Carried;
import wayfarer.core.smelting.Furnace;
import wayfarer.core.smelting.FurnaceKind;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/** A furnace that is open on the player's screen: what is in it, and what moves in and out. Client thread only. */
final class OpenFurnace {
	/**
	 * An item that was taken out or put in.
	 *
	 * @param before how many of it the player carried before
	 * @param after  how many since then
	 */
	private record Moved(Item item, int before, int after) {
	}

	private final LocalPlayer player;
	private final FurnaceKind kind;
	private final AbstractFurnaceMenu menu;
	private final MenuClicks clicks;
	private List<Moved> moved = List.of();
	/** What was in it right after the items were moved. */
	private Furnace filled;

	OpenFurnace(LocalPlayer player, FurnaceKind kind, AbstractFurnaceMenu menu) {
		this.player = player;
		this.kind = kind;
		this.menu = menu;
		this.clicks = new MenuClicks(player, menu);
	}

	/** What is in it, as far as the server has told. */
	Furnace read() {
		ContainerData data = ((FurnaceMenuAccessor) menu).wayfarer$data();
		return new Furnace(kind, stack(AbstractFurnaceMenu.INGREDIENT_SLOT), stack(AbstractFurnaceMenu.FUEL_SLOT), stack(AbstractFurnaceMenu.RESULT_SLOT),
			data.get(AbstractFurnaceBlockEntity.DATA_LIT_TIME), data.get(AbstractFurnaceBlockEntity.DATA_COOKING_PROGRESS));
	}

	private Furnace.Stack stack(int slot) {
		ItemStack stack = menu.getSlot(slot).getItem();
		return stack.isEmpty() ? null : new Furnace.Stack(Carried.id(stack.getItem()), stack.getCount(), Supplies.burns(stack, kind));
	}

	/** What is done. */
	ItemStack result() {
		return menu.getSlot(AbstractFurnaceMenu.RESULT_SLOT).getItem();
	}

	/** What lies there to be burned. */
	ItemStack fuel() {
		return menu.getSlot(AbstractFurnaceMenu.FUEL_SLOT).getItem();
	}

	/**
	 * Moves everything in this tick, so that nothing can come in between: takes out what is done, and the fuel if there is to be another
	 * one, and then puts in these.
	 *
	 * @param input null for none
	 * @param fuel  null for none
	 */
	void move(boolean clearFuel, Item input, int inputs, Item fuel, int fuels) {
		Map<Item, Integer> before = new HashMap<>();
		Stream.of(result().getItem(), clearFuel ? fuel().getItem() : null, input, fuel).filter(Objects::nonNull)
			.forEach(item -> before.put(item, Carried.count(player, item)));
		if (!result().isEmpty()) clicks.moveAll(menu.getSlot(AbstractFurnaceMenu.RESULT_SLOT));
		if (clearFuel) clicks.moveAll(menu.getSlot(AbstractFurnaceMenu.FUEL_SLOT));
		put(input, inputs, AbstractFurnaceMenu.INGREDIENT_SLOT);
		put(fuel, fuels, AbstractFurnaceMenu.FUEL_SLOT);
		moved = before.entrySet().stream().map(item -> new Moved(item.getKey(), item.getValue(), Carried.count(player, item.getKey())))
			.filter(item -> item.before() != item.after()).toList();
		filled = read();
	}

	/** Whether the server has told since {@link #move} that fuel is gone, but not yet that it burns. */
	boolean lighting() {
		return read().lighting(filled);
	}

	/** Puts so many of the item into a slot of the furnace. Not with a shift-click, which puts all that can be smelted into the input. */
	private void put(Item item, int count, int into) {
		int more = count;
		for (Slot slot : clicks.inventory()) {
			ItemStack stack = slot.getItem();
			if (more == 0) return;
			if (!stack.is(item) || !Carried.asMade(stack)) continue;
			int some = Math.min(stack.getCount(), more);
			clicks.move(slot, some, menu.getSlot(into));
			more -= some;
		}
	}

	/**
	 * Whether the server has not put everything back. The numbers can differ by some, because the furnace goes on while the clicks are on
	 * their way. Cost: when the server puts back only some of the items, that is not noticed.
	 */
	boolean kept() {
		return moved.isEmpty() || moved.stream().anyMatch(one -> {
			int now = Carried.count(player, one.item());
			return one.after() > one.before() ? now > one.before() : now < one.before();
		});
	}
}
