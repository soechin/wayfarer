package wayfarer.client.crafting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import wayfarer.client.control.MenuClicks;
import wayfarer.client.world.Carried;
import wayfarer.core.crafting.CraftProgress.Laid;
import wayfarer.core.crafting.CraftProgress.Taking;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The grid of the inventory, or of a crafting table that is open: what is laid out there, and what comes out. Client thread only. */
final class OpenGrid {
	private final LocalPlayer player;
	private final AbstractCraftingMenu menu;
	private final MenuClicks clicks;
	/** What was in each slot of the grid before the server laid out the recipe, such as a log that was left there; empty until then. */
	private List<ItemStack> before = List.of();
	/** What was there when the server was asked for what the recipe makes; empty until then. */
	private List<ItemStack> laid = List.of();

	OpenGrid(LocalPlayer player, AbstractCraftingMenu menu) {
		this.player = player;
		this.menu = menu;
		this.clicks = new MenuClicks(player, menu);
	}

	/**
	 * Puts back what lies in the grid of the inventory without its screen, such as the materials of a craft that ended when the player opened a
	 * chest. Vanilla: nobody sees it there, and it stays until that screen is opened and closed ({@code InventoryMenu.removed}). While the player has
	 * something open, nothing happens.
	 */
	static void putBack(LocalPlayer player) {
		if (player.containerMenu != player.inventoryMenu || Minecraft.getInstance().gui.screen() instanceof InventoryScreen) return;
		MenuClicks clicks = new MenuClicks(player, player.inventoryMenu);
		player.inventoryMenu.getInputGridSlots().stream().filter(Slot::hasItem).forEach(clicks::moveAll);
	}

	AbstractCraftingMenu menu() {
		return menu;
	}

	/**
	 * Asks the server to lay out the recipe, and then to tell everything. By itself it tells of one slot after the other at the end of its tick
	 * ({@code AbstractContainerMenu.broadcastChanges}), and if the client ticks in between, it sees only a part.
	 *
	 * @param all whether to lay out as many crafts as there are materials for and as the slots hold, and not only one. Vanilla: what a shift-click on the
	 *            recipe does ({@code ServerPlaceRecipe.calculateAmountToCraft})
	 */
	void lay(RecipeDisplayId recipe, boolean all) {
		before = lies();
		Minecraft.getInstance().gameMode.handlePlaceRecipe(menu.containerId, recipe, all);
		clicks.askForEverything();
	}

	/**
	 * What the server has laid out, when it makes the item. It sends what that makes at once, and what is in the grid only after that, with all other
	 * changes. With something on the mouse, which only the player can have put there, nothing can be taken out.
	 *
	 * @param wanted how many crafts to take out at most
	 */
	Laid laidOut(Item item, int wanted) {
		ItemStack result = menu.getResultSlot().getItem();
		if (!result.is(item) || !hasChanged(before) || !menu.getCarried().isEmpty()) return Laid.NOTHING;
		int crafts = lies().stream().filter(stack -> !stack.isEmpty()).mapToInt(ItemStack::getCount).min().orElse(0);
		// The mouse holds what comes out, one stack.
		int most = Math.min(Math.min(crafts, wanted), Math.max(1, result.getMaxStackSize() / result.getCount()));
		return new Laid(crafts, IntStream.iterate(most, n -> n > 0, n -> n - 1).filter(n -> tooMuch(n) == null).findFirst().orElse(0));
	}

	/** Whether something else lies in the grid than then; not if there was no such time yet. */
	private boolean hasChanged(List<ItemStack> then) {
		List<ItemStack> now = lies();
		return IntStream.range(0, then.size()).anyMatch(slot -> !ItemStack.matches(then.get(slot), now.get(slot)));
	}

	/** What lies in each slot of the grid. */
	private List<ItemStack> lies() {
		return menu.getInputGridSlots().stream().map(slot -> slot.getItem().copy()).toList();
	}

	/**
	 * The first of the things that come out of so many crafts, or stay in the grid after them, for which the inventory has no room, or null. What the
	 * crafts use up lies in the grid already, so its slots are free.
	 */
	ItemStack tooMuch(int crafts) {
		ItemStack result = menu.getResultSlot().getItem();
		return Carried.tooMuch(player, Stream.concat(Stream.of(result.copyWithCount(crafts * result.getCount())), lies().stream().flatMap(stack -> leaves(stack, crafts))));
	}

	/** What so many crafts leave of what lies in a slot, such as the empty bottles of a honey block. */
	private static Stream<ItemStack> leaves(ItemStack stack, int crafts) {
		ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
		return Stream.of(stack.copyWithCount(Math.max(0, stack.getCount() - crafts)), remainder == null ? ItemStack.EMPTY : remainder.create().copyWithCount(crafts))
			.filter(left -> !left.isEmpty());
	}

	/**
	 * Asks the server for what the recipe makes, without taking it here yet, and to put that and what is left in the grid into the inventory. With
	 * a shift-click it would throw what does not fit on the ground at once, and nothing would show that ({@code CraftingMenu.quickMoveStack},
	 * {@code InventoryMenu.quickMoveStack}). So the mouse picks it up and puts it into a slot of the grid, from where a shift-click leaves what does
	 * not fit, and picks up the rest. The server tells everything after each of these clicks, as they come with an old state id. Of several crafts, each
	 * click on what comes out does one, and the mouse holds what they make together ({@code AbstractContainerMenu.doClick}).
	 *
	 * <p>Every slot of the grid is put away, also one that seems to be empty: the client can still see only a part when the server has heard of the
	 * recipe and of the question in {@link #lay} in two ticks. Cost: one more answer with everything for each slot.
	 */
	void take(int crafts) {
		laid = lies();
		List<Slot> grid = menu.getInputGridSlots();
		int first = grid.getFirst().index;
		int result = menu.getResultSlot().index;
		for (int i = 1; i < crafts; i++) clicks.request(result, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
		clicks.askForEverythingAfter(result);
		grid.forEach(slot -> putAway(slot.index));
		clicks.askForEverythingAfter(first);
		putAway(first);
		clicks.askForEverythingAfter(first);
	}

	private void putAway(int slot) {
		clicks.request(slot, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
	}

	/** How far the server is with what {@link #take} has asked for. What has no room when it tells of one of the clicks has none after the last either. */
	Taking taking() {
		List<ItemStack> rest = rest();
		if (rest.isEmpty()) return Taking.DONE;
		boolean begun = !menu.getCarried().isEmpty() || hasChanged(laid);
		return begun && rest.stream().allMatch(stack -> Carried.tooMuch(player, Stream.of(stack.copyWithCount(1))) != null) ? Taking.STUCK : Taking.WAITING;
	}

	/** What of that has no room in the inventory, so that it falls on the ground when the grid is left. */
	List<ItemStack> homeless() {
		return Carried.homeless(player, rest().stream());
	}

	/** What still lies in the grid and on the mouse. */
	private List<ItemStack> rest() {
		return Stream.concat(Stream.of(menu.getCarried()), lies().stream()).filter(stack -> !stack.isEmpty()).toList();
	}
}
