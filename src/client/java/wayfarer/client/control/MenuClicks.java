package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * The clicks that move items between the player and a block whose screen is open. The client moves them on its own first, and the server
 * may put them back. Client thread only.
 */
public final class MenuClicks {
	private final LocalPlayer player;
	private final AbstractContainerMenu menu;

	public MenuClicks(LocalPlayer player, AbstractContainerMenu menu) {
		this.player = player;
		this.menu = menu;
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

	/** Picks up what is in the slot, or puts down there what the mouse holds. */
	private void pickUp(Slot slot) {
		click(slot, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
	}

	private void click(Slot slot, int button, ContainerInput input) {
		Minecraft.getInstance().gameMode.handleContainerInput(menu.containerId, slot.index, button, input, player);
	}
}
