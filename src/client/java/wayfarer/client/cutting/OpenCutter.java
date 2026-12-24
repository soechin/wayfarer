package wayfarer.client.cutting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.control.MenuClicks;
import wayfarer.client.world.Carried;
import wayfarer.core.items.Stack.Part;

import java.util.List;
import java.util.stream.Stream;

/** A stonecutter that is open on the player's screen: the blocks in it, and what comes out. Client thread only. */
final class OpenCutter {
	private final LocalPlayer player;
	private final StonecutterMenu menu;
	private final MenuClicks clicks;
	private final Slot input;
	private final Slot result;
	/** Where the first blocks came from. */
	private Slot home;
	/** What the client has put in, before the server has told what lies there. */
	private ItemStack put;

	OpenCutter(LocalPlayer player, StonecutterMenu menu) {
		this.player = player;
		this.menu = menu;
		this.clicks = new MenuClicks(player, menu);
		this.input = menu.getSlot(StonecutterMenu.INPUT_SLOT);
		this.result = menu.getSlot(StonecutterMenu.RESULT_SLOT);
	}

	/** What the player carries, slot by slot. */
	List<ItemStack> carried() {
		return clicks.inventory().stream().map(Slot::getItem).toList();
	}

	/**
	 * Puts the blocks in, says what to make of them, and asks the server to tell what is in it then.
	 *
	 * @param parts out of which stacks of {@link #carried} they come
	 * @param index the number of what to make in vanilla's list for this block
	 */
	void putIn(List<Part> parts, int index) {
		List<Slot> carried = clicks.inventory();
		home = carried.get(parts.getFirst().stack());
		parts.forEach(part -> clicks.move(carried.get(part.stack()), part.count(), input));
		// As vanilla does it (StonecutterScreen.mouseClicked).
		if (menu.clickMenuButton(player, index)) Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId, index);
		put = input.getItem();
		clicks.askForEverything();
	}

	/**
	 * Whether the server has told since that so many blocks are in it and that this comes out of one, which only the server knows. Vanilla: when it
	 * tells everything, the client gets a new stack for each slot, even for one that stays the same ({@code ClientPacketListener.handleContainerContent}).
	 */
	boolean isReady(int blocks, ItemStack makes) {
		return input.getItem() != put && blocks() == blocks && menu.getCarried().isEmpty() && ItemStack.matches(result.getItem(), makes);
	}

	/** How many blocks are left in it. */
	int blocks() {
		return input.getItem().getCount();
	}

	/** Whether there is something left in it. */
	boolean isFilled() {
		return input.hasItem();
	}

	/**
	 * Asks the server to cut everything, without doing it here yet, so that nobody takes it for done before the server has done it. The last click
	 * picks up the blocks that it has not cut. So there is something to see in every case, and nothing else that changes meanwhile looks like
	 * an answer.
	 */
	void take() {
		clicks.request(result.index, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
		clicks.askForEverythingAfter(input.index);
	}

	/** How many blocks the server has not cut, once nothing {@link #isFilled} any more: the mouse holds them. */
	int uncut() {
		return menu.getCarried().getCount();
	}

	/** Takes out the blocks, also when the mouse holds them. What finds no room stays. */
	void giveBack() {
		if (!menu.getCarried().isEmpty()) clicks.pickUp(input);
		if (input.hasItem()) clicks.moveBack(input, home);
	}

	/** Whether the inventory has no room for what still lies in it. Vanilla then throws it on the ground when the screen closes. */
	boolean isStuck() {
		return player.containerMenu == menu && Carried.tooMuch(player, Stream.of(input.getItem().copy())) != null;
	}
}
