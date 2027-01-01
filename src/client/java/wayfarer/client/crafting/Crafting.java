package wayfarer.client.crafting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hindrance;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.Station;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Names;
import wayfarer.core.crafting.CraftProgress;
import wayfarer.core.crafting.CraftProgress.Grid;
import wayfarer.core.crafting.CraftProgress.Laid;
import wayfarer.core.crafting.CraftProgress.Taking;
import wayfarer.core.crafting.Recipe;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.items.Room;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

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
		// Vanilla: the server ignores the recipe of a spectator (ServerGamePacketListenerImpl.handlePlaceRecipe).
		ToolResult unavailable = control.unavailableToSpectators("craft");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(name);
		if (item == null) return Started.answered(Carried.noItem(name));
		OpenGrid.putBack(player);
		List<Recipe> recipes = RecipeBook.recipes(player, item);
		if (recipes.isEmpty()) {
			return Started.answered(RecipeBook.smelts(player, item)
				? ToolResult.error(ErrorCode.NO_RECIPE, Carried.id(item) + " is made in a furnace, not crafted", "call smelt")
				: ToolResult.error(ErrorCode.NO_RECIPE, "your recipe book has no recipe for " + Carried.id(item)));
		}
		Recipe recipe = Recipe.choose(recipes, count);
		if (recipe == null) {
			return Started.answered(ToolResult.error(ErrorCode.NO_ITEM, Recipe.missing(Carried.id(item), recipes, count),
				"get or craft what is missing first; find_places with items= tells which chest had it"));
		}
		if (recipe.canMakeNothing(count)) {
			String id = Carried.id(item);
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED,
				"to make " + id + ", the server can take one that is a " + id + " already, and then makes nothing",
				"put each " + id + " that you carry into a chest, then call craft with count=1"));
		}
		List<BlockPos> tables = recipe.table() ? CraftingTables.around(player) : List.of();
		BlockPos table = CraftingTables.nearest(player, tables);
		return recipe.table() && table == null ? withoutTable(player, Carried.id(item), tables) : control.start(player, new Craft(player, item, recipe, table, count), cancelled);
	}

	/** The answer to a player who reaches none of the crafting tables around. */
	private static Started withoutTable(LocalPlayer player, String item, List<BlockPos> tables) {
		if (tables.isEmpty()) {
			return Started.answered(ToolResult.error(ErrorCode.CANNOT_REACH, item + " needs a crafting table, and you know of none within " + CraftingTables.RADIUS
				+ " blocks of you", "place one with place_block, or call find_blocks with crafting_table to look for one farther away, and go beside it with goto"));
		}
		Hindrance hindrance = new Hindrance(ToolResult.error(ErrorCode.CANNOT_REACH, item + " needs a crafting table, and you do not reach the one at "
			+ BlockSurroundings.text(tables.getFirst()), "place one with place_block beside you, then call it again"), tables, false);
		return Started.refused(hindrance, () -> CraftingTables.nearest(player, tables) == null ? hindrance : null);
	}

	/** Crafting one kind of item, in the grid of the inventory without opening it, or at a crafting table. The player stands still. */
	private static final class Craft implements Action {
		private final LocalPlayer player;
		private final Item item;
		private final Recipe recipe;
		/** The crafting table, or null without one. */
		private final Station<CraftingScreen> table;
		private final Work work;
		private final CraftProgress progress;
		private final ClientInput input = new RestInput();
		/** Where the recipe is laid out, or null before the crafting table is open. */
		private OpenGrid grid;
		/** What there was no room for when one craft was laid out. */
		private String tooMuch;

		Craft(LocalPlayer player, Item item, Recipe recipe, BlockPos table, int count) {
			this.player = player;
			this.item = item;
			this.recipe = recipe;
			this.table = table == null ? null : new Station<>(player, table, "the crafting table", CraftingScreen.class);
			this.work = table == null ? null : Work.using(table);
			this.progress = new CraftProgress(recipe.table(), recipe.makes(), recipe.crafts(count));
			this.grid = recipe.table() ? null : new OpenGrid(player, player.inventoryMenu);
		}

		@Override
		public String doing() {
			return "crafting " + name() + (progress.made() == 0 ? "" : " (" + made() + ")");
		}

		@Override
		public Phrase title() {
			Phrase crafting = HudText.CRAFTING.of(Names.of(item));
			return progress.made() == 0 ? crafting : HudText.PROGRESS.of(crafting, progress.made() + "/" + progress.wanted());
		}

		@Override
		public Work work() {
			return work;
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
			if (table != null) table.remember();
			boolean clicked = table != null && table.clicked();
			if (grid == null && table.screen() != null) grid = new OpenGrid(player, table.screen().getMenu());
			return switch (progress.tick(state(), clicked, grid == null ? Laid.NOTHING : grid.laidOut(item, progress.left()), grid == null ? Taking.WAITING : grid.taking(),
				grid == null ? 0 : grid.menu().getStateId(), Carried.count(player, item))) {
				case OPENING -> {
					if (table != null) table.open();
					yield null;
				}
				case LAYING -> {
					grid.lay(new RecipeDisplayId(recipe.id()), false);
					yield null;
				}
				case LAYING_ALL -> {
					tooMuch = Carried.id(grid.tooMuch(1).getItem());
					grid.lay(new RecipeDisplayId(recipe.id()), true);
					yield null;
				}
				case WAITING -> null;
				case TAKING -> {
					grid.take(progress.batch());
					yield null;
				}
				case DONE -> {
					close();
					yield ToolResult.ok(Kv.of("OK").put("crafted", name()).put("n", progress.made()).put("carry", Carried.count(player, item)));
				}
				// The materials have left slots empty, which something that the player picks up can take.
				case FULL -> grid.homeless().isEmpty()
					? notCrafted("there is no room for " + tooMuch + " in the inventory", "make room with drop, then call craft again for the rest") : falls();
				case NO_ROOM -> falls();
				case BLOCKED -> {
					ToolResult blocked = table == null ? ToolResult.error(ErrorCode.NOT_CRAFTED, "the user has a screen open") : table.blocked(ErrorCode.NOT_CRAFTED);
					yield notCrafted(blocked.reason(), blocked.hint());
				}
				case CLOSED -> unsure(notCrafted(table == null ? "the user opened something else, such as a chest" : table.closed()));
				case TAKEN_BACK -> notCrafted("the server took " + name() + " back; it may not allow crafting it");
				case UNCONFIRMED -> unsure(notCrafted(grid == null ? "the crafting table did not open"
					: "the server did not answer; it may not allow crafting " + name()));
			};
		}

		private Grid state() {
			Screen screen = Minecraft.getInstance().gui.screen();
			if (table == null) return player.containerMenu != grid.menu() ? Grid.GONE : screen == null ? Grid.READY : Grid.BUSY;
			return grid == null ? Grid.BUSY : table.isOpen() ? Grid.READY : Grid.GONE;
		}

		/** Says what has no room any more, such as {@code 2 oak_planks}. */
		private ToolResult falls() {
			Map<String, Integer> all = grid.homeless().stream()
				.collect(Collectors.groupingBy(stack -> Carried.id(stack.getItem()), TreeMap::new, Collectors.summingInt(ItemStack::getCount)));
			return notCrafted("you picked up something, and there is no room any more for "
				+ all.entrySet().stream().map(one -> one.getValue() + " " + one.getKey()).collect(Collectors.joining(" and ")) + ", so it falls on the ground", Room.PICK_UP);
		}

		/**
		 * Leaves the grid, and with it the crafting table. Vanilla: the server then puts what is still in the grid back into the
		 * inventory, such as the materials of a craft that has begun ({@code AbstractContainerMenu.clearContainer}). The grid of the inventory is left
		 * alone while the player has their inventory open, which does the same when they close it. Cost: when they have a chest open, or
		 * are dead, it stays in the grid. The server would close the chest, or put it into the inventory of the dead player.
		 */
		private void close() {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != player) return;
			Screen screen = mc.gui.screen();
			if (table != null) {
				table.close();
			} else if (player.containerMenu == grid.menu() && !(screen instanceof InventoryScreen) && player.isAlive()) {
				player.connection.send(new ServerboundContainerClosePacket(grid.menu().containerId));
			}
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			close();
			return unsure(why.reply(doing(), ErrorCode.NOT_CRAFTED));
		}

		private ToolResult notCrafted(String reason) {
			return notCrafted(reason, null);
		}

		private ToolResult notCrafted(String reason, String hint) {
			close();
			return ToolResult.error(ErrorCode.NOT_CRAFTED, reason + (progress.made() == 0 ? "" : "; " + made()), hint);
		}

		/** Adds to the error how many more the server may have made, so that the AI does not count on what it has not. */
		private ToolResult unsure(ToolResult error) {
			int more = progress.unconfirmed();
			return more == 0 ? error : ToolResult.error(error.code(), error.reason() + "; the server may have made " + more + " more, which get_status shows",
				error.code() == ErrorCode.NOT_CRAFTED ? "call get_status to see how many you carry, then call craft for the rest" : null);
		}

		private String made() {
			return progress.made() + " of " + progress.wanted() + " made";
		}

		private String name() {
			return Carried.id(item);
		}
	}
}
