package wayfarer.client.smelting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.SmokerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipePropertySet;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.StationVisit;
import wayfarer.client.world.BlockPlaces;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.items.Room;
import wayfarer.core.observe.BlockPlace;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.smelting.Furnace;
import wayfarer.core.smelting.FurnaceKind;
import wayfarer.core.smelting.FurnaceNews;
import wayfarer.core.smelting.Order;

import java.util.Set;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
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
		FurnaceKind kind = FurnaceKind.of(BlockSurroundings.id(player.level().getBlockState(pos)));
		Started outOfReach = BlockClick.refused(player, pos, "furnace", kind != null);
		if (outOfReach != null) return outOfReach;
		ToolResult refused = item == null ? null : kind.refusal(Carried.id(item), takes(player, item));
		if (refused != null) return Started.answered(refused);
		ToolResult impossible = order(player, kind, item, count, fuel).impossible(kind);
		return impossible != null ? Started.answered(impossible)
			: control.start(player, new Smelt(player, pos, kind, news, item, count, fuel), cancelled);
	}

	/** The kinds of furnaces that smelt the item. */
	private static Set<FurnaceKind> takes(LocalPlayer player, Item item) {
		return Stream.of(FurnaceKind.values()).filter(kind -> player.level().recipeAccess().propertySet(inputs(kind)).test(new ItemStack(item)))
			.collect(Collectors.toSet());
	}

	/** Where vanilla has the items that such a furnace takes. */
	private static ResourceKey<RecipePropertySet> inputs(FurnaceKind kind) {
		return switch (kind) {
			case FURNACE -> RecipePropertySet.FURNACE_INPUT;
			case BLAST_FURNACE -> RecipePropertySet.BLAST_FURNACE_INPUT;
			case SMOKER -> RecipePropertySet.SMOKER_INPUT;
		};
	}

	/** What the server opens for such a furnace. */
	private static Class<? extends AbstractFurnaceScreen<? extends AbstractFurnaceMenu>> screen(FurnaceKind kind) {
		return switch (kind) {
			case FURNACE -> FurnaceScreen.class;
			case BLAST_FURNACE -> BlastFurnaceScreen.class;
			case SMOKER -> SmokerScreen.class;
		};
	}

	/** What to put into such a furnace, with what the player carries now. */
	private static Order order(LocalPlayer player, FurnaceKind kind, Item item, int count, Item fuel) {
		return new Order(item == null ? null : Supplies.of(player, item, kind), count, fuel == null ? null : Supplies.of(player, fuel, kind),
			Supplies.fuels(player, kind));
	}

	/** One visit to a furnace. */
	private static final class Smelt extends StationVisit<AbstractFurnaceMenu> {
		private final FurnaceKind kind;
		private final FurnaceNews news;
		private final BlockPlace place;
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
		/** All that was moved, for an error, or null if nothing was. */
		private String moved;
		/** Whether it has waited for the server to tell that the fuel burns. */
		private boolean waited;

		Smelt(LocalPlayer player, BlockPos pos, FurnaceKind kind, FurnaceNews news, Item item, int count, Item fuel) {
			super(player, pos, kind.id(), screen(kind), ErrorCode.NOT_SMELTED);
			this.kind = kind;
			this.news = news;
			this.place = BlockPlaces.of(player.level(), pos);
			this.item = item;
			this.count = count;
			this.fuel = fuel;
		}

		/** A furnace takes nothing that is worn, see {@link Supplies}. */
		@Override
		public boolean spares(ItemStack stack) {
			return true;
		}

		@Override
		public boolean bringsExperience() {
			return true;
		}

		/** Takes out what is done and puts in what is ordered. */
		@Override
		protected ToolResult move(AbstractFurnaceMenu menu) {
			furnace = new OpenFurnace(player, kind, menu);
			// The player can have used something up since the call began, for example while they had a screen open.
			Order order = order(player, kind, item, count, fuel);
			Furnace before = furnace.read();
			Order.Load load = order.load(before);
			ToolResult impossible = order.impossible(kind);
			ToolResult refused = impossible != null ? impossible : load.refused();
			if (refused != null) return refused;
			took = furnace.result().copy();
			if (load.clearFuel()) fuelBack = furnace.fuel().copy();
			// Cost: this is before anything is put in, which could make room.
			ItemStack tooMuch = Carried.tooMuch(player, Stream.of(took.copy(), fuelBack.copy()).filter(stack -> !stack.isEmpty()));
			if (tooMuch != null) {
				return ToolResult.error(ErrorCode.NOT_SMELTED, "there is no room for " + Carried.id(tooMuch.getItem()) + " in the inventory", Room.MAKE);
			}
			fuelAdded = load.fuel();
			furnace.move(load.clearFuel(), item, count, fuel, fuelAdded);
			moved = order.unconfirmed(before, load);
			used = true;
			return null;
		}

		@Override
		protected boolean kept() {
			return furnace.kept();
		}

		@Override
		protected String unconfirmed() {
			return furnace.kept() ? moved : null;
		}

		/** The tick that {@link #done} can wait. */
		@Override
		protected int goOnTicks() {
			return 1;
		}

		/**
		 * Waits a tick when the server has told only that fuel is gone, because that it burns comes right after. Not longer, as somebody else
		 * can have taken it out. Cost: an item that got done while the clicks were on their way is counted in {@code carry}, but not in
		 * {@code n}.
		 */
		@Override
		protected ToolResult done() {
			if (!waited && furnace.lighting()) {
				waited = true;
				return null;
			}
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
