package wayfarer.client.crafting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.phys.BlockHitResult;
import wayfarer.client.control.Action;
import wayfarer.client.control.MouseHold;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.crafting.CraftProgress;
import wayfarer.core.crafting.CraftProgress.Grid;
import wayfarer.core.crafting.Recipe;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Crafts items with the recipes in the player's recipe book, one {@link Craft} at a time. Client thread only. */
public final class Crafting {
	private final PlayerControl control;

	public Crafting(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the item can be crafted, and starts crafting it until {@code cancelled} is done.
	 *
	 * @param name  id of the item
	 * @param count how many to make at least
	 */
	public Started start(String name, int count, Future<?> cancelled) {
		ToolResult unavailable = control.unavailable();
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		// Vanilla: the server ignores the recipe then (ServerGamePacketListenerImpl.handlePlaceRecipe).
		if (player.isSpectator()) {
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "you cannot craft in spectator mode", "ask the player, then try again"));
		}
		Identifier id = Identifier.tryParse(name);
		Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
		if (item == null) return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no item " + name));
		List<Recipe> recipes = RecipeBook.recipes(player, item);
		if (recipes.isEmpty()) {
			return Started.answered(ToolResult.error(ErrorCode.NO_RECIPE, "your recipe book has no recipe for " + id.toShortString()));
		}
		Recipe recipe = Recipe.choose(recipes, count);
		if (recipe == null) {
			return Started.answered(ToolResult.error(ErrorCode.NO_ITEM, Recipe.missing(id.toShortString(), recipes, count),
				"get or craft what is missing first"));
		}
		BlockPos table = recipe.table() ? CraftingTables.nearest(player) : null;
		if (recipe.table() && table == null) {
			return Started.answered(ToolResult.error(ErrorCode.CANNOT_REACH, id.toShortString() + " needs a crafting table, and you see none within reach",
				"place one with place_block, or go to one with goto"));
		}
		return control.start(player, new Craft(player, item, recipe, table, count), cancelled);
	}

	/** Crafting one kind of item, in the grid of the inventory without opening it, or at a crafting table. The player stands still. */
	private static final class Craft implements Action {
		private final LocalPlayer player;
		private final Item item;
		private final Recipe recipe;
		/** The crafting table, or null without one. */
		private final BlockPos table;
		private final CraftProgress progress;
		/** Presses nothing: with something in hand, a sneaking player would use that on the crafting table instead of opening it. */
		private final ClientInput input = new ClientInput();
		private final MouseHold mouse = new MouseHold();
		/** Where the recipe is laid out, or null before the crafting table is open. */
		private AbstractCraftingMenu grid;
		/** What was in each slot of the grid before the server laid out the recipe, such as buckets from the craft before; empty until then. */
		private List<ItemStack> before = List.of();
		/** Whether the player has looked at the crafting table for a tick, in which the server heard that they do not sneak. */
		private boolean looked;
		/** Whether the use key has been pressed on it. */
		private boolean pressed;

		Craft(LocalPlayer player, Item item, Recipe recipe, BlockPos table, int count) {
			this.player = player;
			this.item = item;
			this.recipe = recipe;
			this.table = table;
			this.progress = new CraftProgress(recipe.table(), recipe.makes(), recipe.crafts(count));
			this.grid = recipe.table() ? null : player.inventoryMenu;
		}

		@Override
		public String doing() {
			return "crafting " + name() + (progress.made() == 0 ? "" : " (" + made() + ")");
		}

		@Override
		public ClientInput input() {
			return input;
		}

		@Override
		public int maxTicks() {
			return progress.maxTicks();
		}

		@Override
		public ToolResult tick() {
			Minecraft mc = Minecraft.getInstance();
			mouse.remember();
			boolean clicked = pressed && ((UseKey) mc).wayfarer$used();
			if (grid == null && clicked && mc.gui.screen() instanceof CraftingScreen screen) grid = screen.getMenu();
			return switch (progress.tick(state(), clicked, laidOut(), grid == null ? 0 : grid.getStateId(), carried())) {
				case OPENING -> {
					if (table != null) open();
					yield null;
				}
				case LAYING -> {
					before = laid().stream().map(ItemStack::copy).toList();
					// One craft at a time, not as many as there are materials for.
					mc.gameMode.handlePlaceRecipe(grid.containerId, new RecipeDisplayId(recipe.id()), false);
					yield null;
				}
				case WAITING -> null;
				case TAKING -> take();
				case DONE -> {
					close();
					yield ToolResult.ok(Kv.of("OK").put("crafted", name()).put("n", progress.made()).put("carry", carried()));
				}
				case BLOCKED -> notCrafted(mc.gui.screen() != null ? "the player has a screen open"
					: player.isUsingItem() ? "the player is using an item, such as a shield"
					: "something is in the way of the crafting table at " + BlockSurroundings.text(table) + ", such as a mob");
				case CLOSED -> notCrafted(table == null ? "the player opened something else, such as a chest"
					: "the crafting table was closed; the player did it, or it is out of reach or gone");
				case TAKEN_BACK -> notCrafted("the server took " + name() + " back; it may not allow crafting it");
				case UNCONFIRMED -> notCrafted(grid == null ? "the crafting table did not open"
					: "the server did not answer; it may not allow crafting " + name());
			};
		}

		private Grid state() {
			Screen screen = Minecraft.getInstance().gui.screen();
			if (table == null) return player.containerMenu != grid ? Grid.GONE : screen == null ? Grid.READY : Grid.BUSY;
			return grid == null ? Grid.BUSY : shows(screen) ? Grid.READY : Grid.GONE;
		}

		/** Whether it is the screen of the crafting table that this has opened. */
		private boolean shows(Screen screen) {
			return screen instanceof CraftingScreen crafting && crafting.getMenu() == grid;
		}

		/**
		 * Whether the server has laid out the recipe. It sends what it makes at once, and what is in the grid at the end of its tick:
		 * only then has it sent all changes, so that the next one is the answer to taking it out.
		 */
		private boolean laidOut() {
			if (before.isEmpty() || !grid.getResultSlot().getItem().is(item)) return false;
			List<ItemStack> now = laid();
			return IntStream.range(0, now.size()).anyMatch(slot -> !ItemStack.matches(before.get(slot), now.get(slot)));
		}

		private List<ItemStack> laid() {
			return grid.getInputGridSlots().stream().map(Slot::getItem).toList();
		}

		/** Looks at the crafting table and clicks on it. */
		private void open() {
			BlockHitResult spot = CraftingTables.spot(player, table);
			if (spot == null) return;
			player.lookAt(EntityAnchorArgument.Anchor.EYES, spot.getLocation());
			if (looked) {
				((UseKey) Minecraft.getInstance()).wayfarer$use(table, spot.getDirection());
				pressed = true;
			}
			looked = true;
		}

		/** Takes out what the recipe makes, as with a shift-click; answers why that is not possible, or null. */
		private ToolResult take() {
			Slot result = grid.getResultSlot();
			ItemStack tooMuch = tooMuch(result.getItem());
			if (tooMuch != null) {
				return notCrafted("there is no room for " + name(tooMuch.getItem()) + " in the inventory", "place or use up something you carry first");
			}
			Minecraft.getInstance().gameMode.handleContainerInput(grid.containerId, result.index, 0, ContainerInput.QUICK_MOVE, player);
			return null;
		}

		/**
		 * What the inventory has no room for: what the recipe makes, or what it leaves in the grid, such as the empty bottles of a honey
		 * block. Null when there is room for all. Vanilla would throw it on the ground ({@code CraftingMenu.quickMoveStack} and
		 * {@code InventoryMenu.quickMoveStack}, {@code Inventory.placeItemBackInInventory}).
		 */
		private ItemStack tooMuch(ItemStack makes) {
			SimpleContainer inventory = new SimpleContainer(player.getInventory().getNonEquipmentItems().stream().map(ItemStack::copy)
				.toArray(ItemStack[]::new));
			Stream<ItemStack> leaves = laid().stream().map(stack -> stack.getItem().getCraftingRemainder()).filter(Objects::nonNull)
				.map(ItemStackTemplate::create);
			return Stream.concat(Stream.of(makes), leaves).filter(stack -> !inventory.addItem(stack).isEmpty()).findFirst().orElse(null);
		}

		private int carried() {
			return player.getInventory().getNonEquipmentItems().stream().filter(there -> there.is(item)).mapToInt(ItemStack::getCount).sum();
		}

		/**
		 * Leaves the grid, and with it the crafting table. Vanilla: the server then puts what is still in the grid back into the
		 * inventory, such as the empty bucket of a cake ({@code AbstractContainerMenu.clearContainer}). The grid of the inventory is left
		 * alone while the player has their inventory open, which does the same when they close it. Cost: when they have a chest open, or
		 * are dead, it stays in the grid. The server would close the chest, or put it into the inventory of the dead player.
		 */
		private void close() {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != player) return;
			Screen screen = mc.gui.screen();
			if (table != null) {
				if (shows(screen)) mouse.close(screen);
			} else if (player.containerMenu == grid && !(screen instanceof InventoryScreen) && player.isAlive()) {
				player.connection.send(new ServerboundContainerClosePacket(grid.containerId));
			}
		}

		/** Cost: when that is after the click on the crafting table and before the server has opened it, it opens and the player has to close it. */
		@Override
		public ToolResult interrupted(Interruption why) {
			close();
			return why.reply(doing(), ErrorCode.NOT_CRAFTED);
		}

		private ToolResult notCrafted(String reason) {
			return notCrafted(reason, null);
		}

		private ToolResult notCrafted(String reason, String hint) {
			close();
			return ToolResult.error(ErrorCode.NOT_CRAFTED, reason + (progress.made() == 0 ? "" : "; " + made()), hint);
		}

		private String made() {
			return progress.made() + " of " + progress.wanted() + " made";
		}

		private String name() {
			return name(item);
		}

		private static String name(Item item) {
			return BuiltInRegistries.ITEM.getKey(item).toShortString();
		}
	}
}
