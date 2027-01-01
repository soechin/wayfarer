package wayfarer.client.control;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The clicks that move items in the player's inventory, and between them and a block whose screen is open. The client moves them on its own
 * first, and the server may put them back, except for a {@link #request}. Client thread only.
 */
public final class MenuClicks {
	/** Vanilla: a click on no slot at all, which the server accepts and which moves nothing ({@code AbstractContainerMenu.isValidSlotIndex}, {@code doClick}). */
	private static final int NO_SLOT = -1;
	/** Vanilla: no menu has it ({@code AbstractContainerMenu.incrementStateId}). */
	private static final int NO_STATE = -1;

	private final LocalPlayer player;
	private final AbstractContainerMenu menu;

	public MenuClicks(LocalPlayer player, AbstractContainerMenu menu) {
		this.player = player;
		this.menu = menu;
	}

	/**
	 * Asks the server what the player carries, now that a screen is closed, whoever closed it. Until the server hears of that, it tells what changes,
	 * such as an item that the player picks up or gets back, only to the screen, which is gone here, and then takes it for told
	 * ({@code ServerPlayer.doCloseContainer}). So the client would not know that the player has it.
	 *
	 * @param closed the screen, or null if there was none; only one that shows the inventory matters
	 */
	static void askWhatIsCarried(LocalPlayer player, Screen closed) {
		if (closed instanceof AbstractContainerScreen<?>) new MenuClicks(player, player.inventoryMenu).askForEverything();
	}

	/** The slots of the player's inventory. What they wear and have in the off hand is in none of them. */
	public List<Slot> inventory() {
		return menu.slots.stream().filter(slot -> slot.container instanceof Inventory).toList();
	}

	/** Moves everything in the slot to the other side with a shift-click, to where vanilla puts it. */
	public void moveAll(Slot from) {
		click(from, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
	}

	/** Moves so many out of one slot into another, which has room for them. */
	public void move(Slot from, int count, Slot into) {
		int all = from.getItem().getCount();
		pickUp(from);
		if (count == all) {
			pickUp(into);
		} else {
			for (int put = 0; put < count; put++) click(into, AbstractContainerMenu.CONTAINER_CLICK_SECONDARY, ContainerInput.PICKUP);
			pickUp(from);
		}
	}

	/** Moves everything in the slot back to where it came from, or if it does not fit there any more, to the other side. What finds no room stays. */
	public void moveBack(Slot slot, Slot home) {
		ItemStack stack = slot.getItem();
		ItemStack there = home.getItem();
		boolean fits = there.isEmpty() || ItemStack.isSameItemSameComponents(there, stack)
			&& there.getCount() + stack.getCount() <= home.getMaxStackSize(there);
		if (fits) move(slot, stack.getCount(), home);
		else moveAll(slot);
	}

	/**
	 * Clicks on a slot without moving anything here yet, unlike vanilla. So what the client sees afterwards is what the server has done.
	 * Cost: it takes a round trip until the player sees it.
	 *
	 * <p>Vanilla ({@code ServerGamePacketListenerImpl.handleContainerClick}): the server tells what the first click has changed, as the
	 * packet does not say that the client knows. That makes the state id of the clicks after it in the same tick an old one, and to
	 * those the server answers with everything, also with what the mouse holds.
	 *
	 * @param slot   its number in the menu
	 * @param button the button of the mouse, or what stands for it with this kind of click
	 */
	public void request(int slot, int button, ContainerInput input) {
		request(menu.getStateId(), slot, button, input);
	}

	/**
	 * Asks the server to tell everything about the menu, once it has done what was clicked before. Vanilla: it does so whenever a click comes
	 * with an old state id, see {@link #request}.
	 */
	public void askForEverything() {
		askForEverythingAfter(NO_SLOT);
	}

	/** The same, once the mouse has picked up what is in the slot with that number, or has put down there what it holds. Here nothing moves yet. */
	public void askForEverythingAfter(int slot) {
		request(NO_STATE, slot, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
	}

	private void request(int state, int slot, int button, ContainerInput input) {
		player.connection.send(new ServerboundContainerClickPacket(menu.containerId, state, (short) slot, (byte) button, input,
			Int2ObjectMaps.emptyMap(), HashedStack.create(menu.getCarried(), player.connection.decoratedHashOpsGenenerator())));
	}

	/**
	 * Lets what is in a slot of the inventory change places with what is in the off hand. Vanilla: the key that changes the hands does so with the slot under the
	 * mouse.
	 *
	 * @param slot its number in {@link Inventory}
	 */
	public void swapWithOffHand(int slot) {
		click(menu.getSlot(menu.findSlot(player.getInventory(), slot).orElseThrow()), Inventory.SLOT_OFFHAND, ContainerInput.SWAP);
	}

	/** Picks up what is in the slot, or puts down there what the mouse holds. */
	public void pickUp(Slot slot) {
		click(slot, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
	}

	private void click(Slot slot, int button, ContainerInput input) {
		Minecraft.getInstance().gameMode.handleContainerInput(menu.containerId, slot.index, button, input, player);
	}
}
