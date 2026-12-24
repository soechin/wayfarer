package wayfarer.client.brewing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.StationVisit;
import wayfarer.client.world.BlockPlaces;
import wayfarer.client.world.Carried;
import wayfarer.core.brewing.BrewNews;
import wayfarer.core.brewing.Order;
import wayfarer.core.brewing.Order.Load;
import wayfarer.core.brewing.Stand;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.observe.BlockPlace;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Collections;
import java.util.concurrent.Future;

/** Takes out of a brewing stand what is done, and puts in what is to be brewed, one {@link Visit} at a time. Client thread only. */
public final class Brewing {
	/** What the AI calls the block: its id. */
	private static final String STAND = "brewing_stand";
	/** How many game ticks a brew takes. Cost: a data pack can make it faster, which is only known once it brews. */
	private static final int TICKS = BrewingStandBlockEntity.BREWING_TIME_SECONDS * WaitLimits.SECOND;

	private final PlayerControl control;
	private final BrewNews news;

	public Brewing(PlayerControl control, BrewNews news) {
		this.control = control;
		this.news = news;
	}

	/**
	 * Checks whether the brewing stand can be used this way, and starts using it until {@code cancelled} is done.
	 *
	 * @param ingredient id of the item to brew with, or null to put in nothing
	 * @param bottles    which bottles to put in, such as {@code potion[water]}; null without an ingredient
	 */
	public Started start(BlockPos pos, String ingredient, String bottles, Future<?> cancelled) {
		// Vanilla: a spectator can open it, but the server ignores their clicks (ServerGamePacketListenerImpl.handleContainerClick).
		ToolResult unavailable = control.unavailableToSpectators("use a " + STAND);
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = ingredient == null ? null : Carried.item(ingredient);
		if (ingredient != null && item == null) return Started.answered(Carried.noItem(ingredient));
		Carried.Named named = bottles == null ? null : Carried.named(bottles);
		if (bottles != null && named == null) return Started.answered(Carried.noItem(bottles));
		ToolResult outOfReach = BlockClick.impossible(player, pos, STAND, player.level().getBlockState(pos).is(Blocks.BREWING_STAND));
		if (outOfReach != null) return Started.answered(outOfReach);
		Order order = new Order(item == null ? null : Carried.id(item), named == null ? null : named.name());
		ToolResult impossible = order.impossible();
		return impossible != null ? Started.answered(impossible) : control.start(player, new Visit(player, pos, news, order), cancelled);
	}

	/** One visit to a brewing stand. */
	private static final class Visit extends StationVisit<BrewingStandMenu> {
		private final BrewNews news;
		private final BlockPlace place;
		private final Order order;
		/** Null before it is open. */
		private OpenStand stand;
		private Load load;
		/** Whether the items have been moved, or it brews and there is nothing to move. */
		private boolean used;
		/** What came out of it, or null for nothing. */
		private String took;
		/** How many ticks it has not begun to brew what was put in. */
		private int waited;

		Visit(LocalPlayer player, BlockPos pos, BrewNews news, Order order) {
			super(player, pos, STAND, BrewingStandScreen.class, ErrorCode.NOT_BREWED);
			this.news = news;
			this.place = BlockPlaces.of(player.level(), pos);
			this.order = order;
		}

		@Override
		protected ToolResult move(BrewingStandMenu menu) {
			stand = new OpenStand(player, menu);
			load = order.load(stand.read(), stand.supplies(order.ingredient()));
			if (load.refused() != null) return load.refused();
			if (stand.read().brews()) {
				used = true;
				return null;
			}
			// Cost: this is before anything is put in, which could make room.
			ItemStack tooMuch = Carried.tooMuch(player, stand.contents());
			if (tooMuch != null) {
				return ToolResult.error(ErrorCode.NOT_BREWED, "there is no room for " + Carried.name(tooMuch) + " in the inventory", Carried.MAKE_ROOM);
			}
			took = Stand.counted(OpenStand.names(stand.contents()));
			stand.move(load, order.ingredient());
			used = true;
			return null;
		}

		/** Whether the server has begun to brew what was put in, has put it back, or does neither. */
		@Override
		protected boolean worked() {
			return load.count() == 0 || stand.read().brews() || !isFilled() || waited == WaitLimits.UNCONFIRMED;
		}

		@Override
		protected void goOn() {
			waited++;
		}

		@Override
		protected int goOnTicks() {
			return WaitLimits.UNCONFIRMED;
		}

		/** Whether what was put in is still there. */
		private boolean isFilled() {
			Stand now = stand.read();
			return now.bottles().equals(Collections.nCopies(load.count(), load.bottle())) && order.ingredient().equals(now.ingredient());
		}

		/** Cost: a hopper that puts in something at that very moment counts as the server that puts back what came out. */
		@Override
		protected boolean kept() {
			return load.count() > 0 ? isFilled() : took == null || stand.contents().findAny().isEmpty();
		}

		/** Remembers what is in it. What was just put in begins to brew as soon as the server hears of it, which can be after this. */
		@Override
		protected void closing() {
			Stand now = stand.read();
			news.closed(place, used && load.count() > 0 && !now.brews() && isFilled() ? now.begun(TICKS) : now, used);
		}

		/** The client moves everything on its own first, and the server may not have done the same. */
		@Override
		protected void closed() {
			askWhatIsCarried();
		}

		@Override
		protected String unconfirmed() {
			return order.unconfirmed(took, load);
		}

		@Override
		protected ToolResult done() {
			Stand now = stand.read();
			if (load.count() > 0 && !now.brews()) {
				return ToolResult.error(ErrorCode.NOT_BREWED, "the " + STAND + " did not begin to brew; " + unconfirmed());
			}
			return ToolResult.ok(now.tell(Kv.of("OK").put("took", took).put("fuel_added", load.fuel())));
		}
	}
}
