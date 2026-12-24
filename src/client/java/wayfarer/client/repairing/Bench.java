package wayfarer.client.repairing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.control.MenuClicks;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Enchantments;
import wayfarer.core.repairing.Choice;
import wayfarer.core.repairing.Piece;

import java.util.List;
import java.util.stream.Stream;

/** An anvil or a grindstone that is open on the player's screen: what lies in it, and what comes out. Client thread only. */
final class Bench {
	private final LocalPlayer player;
	private final AbstractContainerMenu menu;
	private final MenuClicks clicks;
	private final Slot input;
	private final Slot additional;
	private final Slot result;
	/** Where the things in it came from; the second is null for none. */
	private Slot firstHome;
	private Slot secondHome;
	/** What the client has put in first, before the server has told what lies there. */
	private ItemStack put;
	/** What lay there when the server was asked for what comes out. */
	private ItemStack before;

	/** @param menu that of an anvil or of a grindstone, whose slots have the same numbers in vanilla ({@code AnvilMenu}, {@code GrindstoneMenu}) */
	Bench(LocalPlayer player, AbstractContainerMenu menu) {
		this.player = player;
		this.menu = menu;
		this.clicks = new MenuClicks(player, menu);
		this.input = menu.getSlot(AnvilMenu.INPUT_SLOT);
		this.additional = menu.getSlot(AnvilMenu.ADDITIONAL_SLOT);
		this.result = menu.getSlot(AnvilMenu.RESULT_SLOT);
	}

	/** What the rules have to know of a stack. */
	static Piece piece(ItemStack stack) {
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		return new Piece(Carried.stack(stack), stack.isDamageableItem() ? stack.getMaxDamage() : null, name == null ? null : name.getString(),
			Enchantments.of(stack), Enchantments.worth(stack));
	}

	static List<Piece> pieces(Stream<ItemStack> stacks) {
		return stacks.map(Bench::piece).toList();
	}

	/** What the player carries, slot by slot. */
	List<Piece> carried() {
		return pieces(clicks.inventory().stream().map(Slot::getItem));
	}

	/** Puts one or two things in, which the client does on its own first, as vanilla does. */
	void putIn(Choice choice) {
		List<Slot> carried = clicks.inventory();
		firstHome = carried.get(choice.first());
		clicks.move(firstHome, 1, input);
		if (choice.second() < 0) return;
		secondHome = carried.get(choice.second());
		clicks.move(secondHome, choice.count(), additional);
	}

	/** Asks the server to tell what is in it now. */
	void ask() {
		put = input.getItem();
		clicks.askForEverything();
	}

	/**
	 * Whether the server has told since that everything was put in. Vanilla: when it tells everything, the client gets a new stack for each
	 * slot, even for one that stays the same, and when the player picks something up, only for the slot where that goes
	 * ({@code ClientPacketListener.handleContainerContent}, {@code handleContainerSetSlot}). It can also tell how it was between two of the clicks.
	 */
	boolean isTold() {
		return input.getItem() != put && isFilled() && menu.getCarried().isEmpty();
	}

	/** Whether everything that was put in lies there. */
	boolean isFilled() {
		return input.hasItem() && (secondHome == null || additional.hasItem());
	}

	/** What comes out; empty if nothing does. */
	ItemStack result() {
		return result.getItem();
	}

	/**
	 * Asks the server for what comes out, without taking it here yet, so that nobody takes it for done before the server has done it. It goes to
	 * where the first thing came from, if that was all there was. The last click picks up what was put in, which is only still there when the
	 * server has refused. So there is something to see in both cases, and nothing else that changes meanwhile looks like an answer.
	 */
	void take() {
		before = input.getItem().copy();
		if (firstHome.hasItem()) {
			clicks.request(result.index, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
		} else {
			clicks.request(result.index, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
			clicks.request(firstHome.index, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
		}
		clicks.askForEverythingAfter(input.index);
	}

	/** Whether the server has given out what comes out: what it was made of is gone. */
	boolean isTaken() {
		return !ItemStack.matches(input.getItem(), before) && !isRefused();
	}

	/** Whether the server has not given it: it is the first thing that the mouse holds now. */
	boolean isRefused() {
		return ItemStack.matches(menu.getCarried(), before);
	}

	/** Takes out what was put in, also what the mouse has picked up of it. What finds no room stays. */
	void giveBack() {
		if (!menu.getCarried().isEmpty()) clicks.pickUp(input);
		if (input.hasItem()) clicks.moveBack(input, firstHome);
		if (additional.hasItem()) clicks.moveBack(additional, secondHome);
	}

	/** Whether the inventory has no room for what still lies in it. Vanilla then throws it on the ground when the screen closes. */
	boolean isStuck() {
		return player.containerMenu == menu && Carried.tooMuch(player, Stream.of(input, additional).map(slot -> slot.getItem().copy())) != null;
	}
}
