package wayfarer.client.smelting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.StationVisit;
import wayfarer.client.world.Carried;
import wayfarer.client.world.FurnaceWatch;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.smelting.FurnaceNews;
import wayfarer.core.smelting.Order;

import java.util.concurrent.Future;
import java.util.stream.Stream;

/** Takes out of a furnace what is done, and puts in what is to be smelted, one {@link Smelt} at a time. Client thread only. */
public final class Smelting {
	private final PlayerControl control;
	private final FurnaceNews news;

	/** @param news is told what is in a furnace when it is closed */
	public Smelting(PlayerControl control, FurnaceNews news) {
		this.control = control;
		this.news = news;
	}

	/**
	 * Checks whether the furnace can be used this way, and starts using it until {@code cancelled} is done.
	 *
	 * @param input id of the item to smelt, or null to put in none
	 * @param count how many of it
	 * @param burn  id of the item to burn, or null
	 */
	public Started start(BlockPos pos, String input, int count, String burn, Future<?> cancelled) {
		// Vanilla: the server ignores the clicks of a spectator into a menu (ServerGamePacketListenerImpl.handleContainerClick).
		ToolResult unavailable = control.unavailableToSpectators("use a furnace");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = input == null ? null : Carried.item(input);
		Item fuel = burn == null ? null : Carried.item(burn);
		if (input != null && item == null) return Started.answered(Carried.noItem(input));
		if (burn != null && fuel == null) return Started.answered(Carried.noItem(burn));
		ToolResult outOfReach = outOfReach(player, pos);
		if (outOfReach != null) return Started.answered(outOfReach);
		if (item != null && !player.level().recipeAccess().propertySet(RecipePropertySet.FURNACE_INPUT).test(new ItemStack(item))) {
			return Started.answered(ToolResult.error(ErrorCode.NO_RECIPE, "a furnace does not smelt " + Carried.id(item), "name another item"));
		}
		ToolResult impossible = order(player, item, count, fuel).impossible();
		return impossible != null ? Started.answered(impossible) : control.start(player, new Smelt(player, pos, news, item, count, fuel), cancelled);
	}

	/** What to put in, with what the player carries now. */
	private static Order order(LocalPlayer player, Item item, int count, Item fuel) {
		return new Order(item == null ? null : Supplies.of(player, item), count, fuel == null ? null : Supplies.of(player, fuel), Supplies.fuels(player));
	}

	/** Why the player cannot click on a furnace there, or null. */
	private static ToolResult outOfReach(LocalPlayer player, BlockPos pos) {
		// Vanilla: a blast furnace and a smoker take other items, and open another menu.
		return BlockClick.impossible(player, pos, "furnace", player.level().getBlockState(pos).is(Blocks.FURNACE));
	}

	/** One visit to a furnace. */
	private static final class Smelt extends StationVisit<FurnaceMenu> {
		private final FurnaceNews news;
		private final FurnaceNews.Place place;
		/** What to smelt, or null. */
		private final Item item;
		private final int count;
		/** What to burn, or null. */
		private final Item fuel;
		/** Null before it is open. */
		private OpenFurnace furnace;
		/** Whether the items have been moved. */
		private boolean used;
		/** What was taken out as done, and as fuel; empty for nothing. */
		private ItemStack took = ItemStack.EMPTY;
		private ItemStack fuelBack = ItemStack.EMPTY;
		/** How many of the fuel were put in. */
		private int fuelAdded;

		Smelt(LocalPlayer player, BlockPos pos, FurnaceNews news, Item item, int count, Item fuel) {
			super(player, pos, "furnace", FurnaceScreen.class, ErrorCode.NOT_SMELTED);
			this.news = news;
			this.place = FurnaceWatch.place(player.level(), pos);
			this.item = item;
			this.count = count;
			this.fuel = fuel;
		}

		/** Takes out what is done and puts in what is ordered. */
		@Override
		protected ToolResult move(FurnaceMenu menu) {
			furnace = new OpenFurnace(player, menu);
			// The player can have used something up since the call began, for example while they had a screen open.
			Order order = order(player, item, count, fuel);
			Order.Load load = order.load(furnace.read());
			ToolResult refused = order.impossible() != null ? order.impossible() : load.refused();
			if (refused != null) return refused;
			took = furnace.result().copy();
			if (load.clearFuel()) fuelBack = furnace.fuel().copy();
			// Cost: this is before anything is put in, which could make room.
			ItemStack tooMuch = Carried.tooMuch(player, Stream.of(took.copy(), fuelBack.copy()).filter(stack -> !stack.isEmpty()));
			if (tooMuch != null) {
				return ToolResult.error(ErrorCode.NOT_SMELTED, "there is no room for " + Carried.id(tooMuch.getItem()) + " in the inventory",
					Carried.MAKE_ROOM);
			}
			fuelAdded = load.fuel();
			furnace.move(load.clearFuel(), item, count, fuel, fuelAdded);
			used = true;
			return null;
		}

		@Override
		protected boolean kept() {
			return furnace.kept();
		}

		/** Cost: an item that got done while the clicks were on their way is counted in {@code carry}, but not in {@code n}. */
		@Override
		protected ToolResult done() {
			Kv reply = Kv.of("OK");
			if (!took.isEmpty()) {
				reply.put("took", Carried.id(took.getItem())).put("n", took.getCount()).put("carry", Carried.count(player, took.getItem()));
			}
			reply.put("fuel_back", fuelBack.isEmpty() ? null : Carried.id(fuelBack.getItem())).put("fuel_added", fuelAdded == 0 ? null : fuelAdded);
			return ToolResult.ok(furnace.read().tell(reply));
		}

		/** Remembers what is in it. */
		@Override
		protected void closing() {
			news.closed(place, furnace.read(), used);
		}
	}
}
