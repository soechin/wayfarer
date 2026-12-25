package wayfarer.client.storing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.control.MenuClicks;
import wayfarer.client.world.Carried;
import wayfarer.core.items.Stack;
import wayfarer.core.observe.ItemList;
import wayfarer.core.result.ToolResult;
import wayfarer.core.storing.ChestRules;
import wayfarer.core.storing.ChestRules.Choice;
import wayfarer.core.storing.ChestRules.Load;
import wayfarer.core.storing.ChestRules.Moved;
import wayfarer.core.storing.ChestRules.Outcome;
import wayfarer.core.storing.ChestRules.Room;
import wayfarer.core.storing.ChestRules.Way;

import java.util.List;
import java.util.stream.Stream;

/** A chest that is open on the player's screen: what is in it, and what moves in and out. Client thread only. */
final class OpenChest {
	/**
	 * An item that has been moved.
	 *
	 * @param count how many of it were
	 * @param from  how many of it were left right after that where it came from
	 * @param into  how many there were then where it went
	 */
	private record Settled(String item, int count, int from, int into) {
	}

	private final MenuClicks clicks;
	private final List<Slot> carried;
	private final List<Slot> chest;
	private List<Load> loads = List.of();
	private List<Slot> from = List.of();
	private List<Slot> into = List.of();
	private List<Settled> settled = List.of();

	OpenChest(LocalPlayer player, AbstractContainerMenu menu) {
		this.clicks = new MenuClicks(player, menu);
		this.carried = clicks.inventory();
		this.chest = menu.slots.stream().filter(slot -> !carried.contains(slot)).toList();
	}

	/** How many slots are empty. */
	int free() {
		return (int) chest.stream().filter(slot -> !slot.hasItem()).count();
	}

	/** What is in it, slot by slot. */
	List<ItemList.Item> items() {
		return chest.stream().filter(Slot::hasItem).map(slot -> Carried.listed(slot.getItem(), ItemList.Place.INVENTORY)).toList();
	}

	/** Moves everything that is ordered in this tick, or answers why that is not possible. */
	ToolResult move(String name, Order order) {
		from = order.way() == Way.PUT ? carried : chest;
		into = order.way() == Way.PUT ? chest : carried;
		Choice choice = ChestRules.choose(order.way(), name, order.items(), order.count(), stacks(from));
		if (choice.answer() != null) return choice.answer();
		ToolResult notTaken = ChestRules.notTaken(name, choice.loads().stream().filter(load -> load.parts().stream()
			.anyMatch(part -> !into.getFirst().mayPlace(from.get(part.stack()).getItem()))).map(Load::item).toList());
		if (notTaken != null) return notTaken;
		ToolResult tooFull = ChestRules.tooFull(order.way(), name, rooms(choice.loads()));
		if (tooFull != null) return tooFull;
		loads = choice.loads();
		loads.forEach(load -> load.parts().forEach(part -> move(from.get(part.stack()), part.count())));
		settled = loads.stream().map(load -> new Settled(load.item(), load.count(), count(from, load.item()), count(into, load.item()))).toList();
		return null;
	}

	/** Puts one after the other into a copy of the slots, the way vanilla fills them: those with the same item first, and then the empty ones. */
	private List<Room> rooms(List<Load> wanted) {
		SimpleContainer copy = new SimpleContainer(into.stream().map(slot -> slot.getItem().copy()).toArray(ItemStack[]::new));
		return wanted.stream().map(load -> new Room(load.item(), load.count(), load.count() - load.parts().stream()
			.mapToInt(part -> copy.addItem(from.get(part.stack()).getItem().copyWithCount(part.count())).getCount()).sum())).toList();
	}

	private void move(Slot source, int count) {
		ItemStack stack = source.getItem().copy();
		if (count == stack.getCount()) {
			clicks.moveAll(source);
			return;
		}
		int more = count;
		for (Slot slot : Stream.concat(into.stream().filter(slot -> ItemStack.isSameItemSameComponents(slot.getItem(), stack)),
			into.stream().filter(slot -> !slot.hasItem())).toList()) {
			int some = Math.min(more, slot.getMaxStackSize(stack) - slot.getItem().getCount());
			if (some > 0) clicks.move(source, some, slot);
			more -= some;
		}
	}

	/** Whether the server has put nothing back. */
	boolean kept() {
		return outcomes().stream().allMatch(one -> one.back() == 0);
	}

	/** What the server has made of the move until now. */
	List<Outcome> outcomes() {
		return settled.stream().map(one -> new Outcome(one.item(), one.count(), count(from, one.item()) - one.from(),
			one.into() - count(into, one.item()))).toList();
	}

	/** What was moved, as long as the server has neither confirmed it nor put it back, or null if nothing was. */
	String unconfirmed(Way way) {
		return kept() ? ChestRules.unconfirmed(way, loads) : null;
	}

	List<Moved> moved(Way way) {
		return outcomes().stream().map(one -> new Moved(one.item(), one.went(way), count(carried, one.item()))).toList();
	}

	private static int count(List<Slot> slots, String item) {
		return Stack.count(stacks(slots), item);
	}

	private static List<Stack> stacks(List<Slot> slots) {
		return slots.stream().map(slot -> Carried.stack(slot.getItem())).toList();
	}
}
