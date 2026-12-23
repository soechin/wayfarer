package wayfarer.client.smelting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.control.Action;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Station;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.FurnaceWatch;
import wayfarer.client.world.Sight;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.smelting.FurnaceNews;
import wayfarer.core.smelting.Order;
import wayfarer.core.smelting.SmeltProgress;
import wayfarer.core.smelting.SmeltProgress.Menu;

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
		ToolResult unavailable = control.unavailable();
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		// Vanilla: the server ignores clicks into a menu then (ServerGamePacketListenerImpl.handleContainerClick).
		if (player.isSpectator()) {
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "you cannot use a furnace in spectator mode", "ask the player, then try again"));
		}
		Item item = input == null ? null : Carried.item(input);
		Item fuel = burn == null ? null : Carried.item(burn);
		if (input != null && item == null) return noItem(input);
		if (burn != null && fuel == null) return noItem(burn);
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

	private static Started noItem(String name) {
		return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no item " + name));
	}

	/** Why the player cannot click on a furnace there, or null. What they cannot see comes first, so that no answer tells what is hidden. */
	private static ToolResult outOfReach(LocalPlayer player, BlockPos pos) {
		ToolResult obstacle = Sight.of(player, pos).obstacle(player, pos);
		if (obstacle != null) return obstacle;
		// Vanilla: a blast furnace and a smoker take other items, and open another menu.
		if (!player.level().getBlockState(pos).is(Blocks.FURNACE)) {
			return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no furnace at " + BlockSurroundings.text(pos) + ", but "
				+ BlockSurroundings.id(player.level().getBlockState(pos)), "name the position of a furnace, or place one with place_block");
		}
		return Station.spot(player, pos) == null ? Sight.tooFar(player, pos) : null;
	}

	/** One visit to a furnace. The player stands still. */
	private static final class Smelt implements Action {
		private final LocalPlayer player;
		private final FurnaceNews news;
		private final FurnaceNews.Place place;
		/** What to smelt, or null. */
		private final Item item;
		private final int count;
		/** What to burn, or null. */
		private final Item fuel;
		private final Station<FurnaceScreen> station;
		private final SmeltProgress progress = new SmeltProgress();
		private final ClientInput input = new ClientInput();
		private final String doing;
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
			this.player = player;
			this.news = news;
			this.place = FurnaceWatch.place(player.level(), pos);
			this.item = item;
			this.count = count;
			this.fuel = fuel;
			this.station = new Station<>(player, pos, "the furnace", FurnaceScreen.class);
			this.doing = "using the furnace at " + BlockSurroundings.text(pos);
		}

		@Override
		public String doing() {
			return doing;
		}

		@Override
		public ClientInput input() {
			return input;
		}

		@Override
		public int maxTicks() {
			return SmeltProgress.MAX_TICKS;
		}

		@Override
		public ToolResult tick() {
			station.remember();
			// The number of a menu's contents is 0 until the server has sent them.
			if (furnace == null && station.screen() != null && station.screen().getMenu().getStateId() != 0) {
				furnace = new OpenFurnace(player, station.screen().getMenu());
			}
			Menu menu = furnace == null ? Menu.CLOSED : station.isOpen() ? Menu.OPEN : Menu.GONE;
			return switch (progress.tick(menu, station.clicked(), furnace != null && furnace.kept())) {
				case OPENING -> {
					station.open();
					yield null;
				}
				case WAITING -> null;
				case MOVING -> move();
				case DONE -> done();
				case BLOCKED -> notSmelted(station.obstacle());
				case CLOSED -> notSmelted(station.closed());
				case TAKEN_BACK -> notSmelted("the server put the items back; it may not allow using this furnace");
				case UNCONFIRMED -> notSmelted("the furnace did not open");
			};
		}

		/** Takes out what is done and puts in what is ordered; answers why that is not possible, or null. Then nothing is moved. */
		private ToolResult move() {
			// The player can have used something up since the call began, for example while they had a screen open.
			Order order = order(player, item, count, fuel);
			Order.Load load = order.load(furnace.read());
			ToolResult refused = order.impossible() != null ? order.impossible() : load.refused();
			if (refused != null) {
				close();
				return refused;
			}
			took = furnace.result().copy();
			if (load.clearFuel()) fuelBack = furnace.fuel().copy();
			// Cost: this is before anything is put in, which could make room.
			ItemStack tooMuch = Carried.tooMuch(player, Stream.of(took.copy(), fuelBack.copy()).filter(stack -> !stack.isEmpty()));
			if (tooMuch != null) {
				return notSmelted("there is no room for " + Carried.id(tooMuch.getItem()) + " in the inventory", "place or use up something you carry first");
			}
			fuelAdded = load.fuel();
			furnace.move(load.clearFuel(), item, count, fuel, fuelAdded);
			used = true;
			return null;
		}

		/** Cost: an item that got done while the clicks were on their way is counted in {@code carry}, but not in {@code n}. */
		private ToolResult done() {
			Kv reply = Kv.of("OK");
			if (!took.isEmpty()) {
				reply.put("took", Carried.id(took.getItem())).put("n", took.getCount()).put("carry", Carried.count(player, took.getItem()));
			}
			reply.put("fuel_back", fuelBack.isEmpty() ? null : Carried.id(fuelBack.getItem())).put("fuel_added", fuelAdded == 0 ? null : fuelAdded);
			close();
			return ToolResult.ok(furnace.read().tell(reply));
		}

		/** Closes the furnace, and remembers what is in it. */
		private void close() {
			if (progress.looked()) news.closed(place, furnace.read(), used);
			station.close();
		}

		/** Cost: when that is after the click on the furnace and before the server has opened it, it opens and the player has to close it. */
		@Override
		public ToolResult interrupted(Interruption why) {
			close();
			return why.reply(doing(), ErrorCode.NOT_SMELTED);
		}

		private ToolResult notSmelted(String reason) {
			return notSmelted(reason, null);
		}

		private ToolResult notSmelted(String reason, String hint) {
			close();
			return ToolResult.error(ErrorCode.NOT_SMELTED, reason, hint);
		}
	}
}
