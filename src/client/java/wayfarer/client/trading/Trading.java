package wayfarer.client.trading;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.control.EntityClick;
import wayfarer.client.control.Hindrance;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.StationVisit;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Carried.Named;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.client.world.Nearby;
import wayfarer.client.world.Professions;
import wayfarer.core.control.Answer;
import wayfarer.core.hud.HudText;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.trading.Deal;
import wayfarer.core.trading.Deal.Made;
import wayfarer.core.trading.Offer;
import wayfarer.core.trading.TradeRules;
import wayfarer.core.trading.TradeRules.Stop;
import wayfarer.core.trading.Trader;
import wayfarer.core.trading.TraderRules;
import wayfarer.core.trading.TraderRules.Candidate;
import wayfarer.core.trading.TraderRules.Unfit;
import wayfarer.core.trading.Wish;

import java.util.List;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

/** Trades with villagers and wandering traders, one {@link Visit} at a time, and tells what they offer. Client thread only. */
public final class Trading {
	private final PlayerControl control;

	public Trading(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether there is someone to trade with, and starts trading with the nearest until {@code cancelled} is done.
	 *
	 * @param whom  the profession of a villager, or {@code wandering_trader}; null for anybody
	 * @param item  what to get, or null to only hear what is offered
	 * @param pay   one of the things to pay for it, or null when that does not matter
	 * @param times how many trades
	 */
	public Started start(String whom, String item, String pay, int times, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSpectators("trade");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		String asked = whom == null ? null : asked(whom);
		if (whom != null && asked == null) return Started.answered(TraderRules.unknown(whom));
		Named wanted = item == null ? null : Carried.named(item);
		if (item != null && wanted == null) return Started.answered(Carried.noItem(item));
		Named paid = pay == null ? null : Carried.named(pay);
		if (pay != null && paid == null) return Started.answered(Carried.noItem(pay));
		List<AbstractVillager> traders = Nearby.of(AbstractVillager.class, player);
		TraderRules.Choice choice = choose(player, asked, traders);
		List<AbstractVillager> others = choice.others().stream().map(traders::get).toList();
		Started refused = Started.refused(hindrance(choice, traders), () -> hindrance(choose(player, asked, others), others));
		if (refused != null) return refused;
		Wish wish = wanted == null ? null : new Wish(wanted.name(), paid == null ? null : paid.name(), times);
		return control.start(player, new Visit(player, traders.get(choice.trader()), wish), cancelled);
	}

	/** As {@link #name} has it, or null when there are no such traders. */
	private static String asked(String whom) {
		return MobSight.kind(whom) == EntityTypes.WANDERING_TRADER ? MobSight.id(EntityTypes.WANDERING_TRADER) : Professions.named(whom);
	}

	private static TraderRules.Choice choose(LocalPlayer player, String asked, List<AbstractVillager> traders) {
		return TraderRules.choose(asked, traders.stream().map(trader -> new Candidate(name(trader), MobSight.of(player, trader).seen(trader), unfit(trader))).toList(),
			player.entityInteractionRange());
	}

	/** Why it is none of these traders, or null. */
	private static Hindrance hindrance(TraderRules.Choice choice, List<AbstractVillager> traders) {
		return choice.refused() == null ? null : new Hindrance(choice.refused(), choice.others().stream().map(i -> traders.get(i).blockPosition()).toList(),
			choice.tooFar());
	}

	private static String name(AbstractVillager trader) {
		String profession = trader instanceof Villager villager ? Professions.of(villager) : null;
		return profession == null ? MobSight.id(trader.getType()) : profession;
	}

	private static Unfit unfit(AbstractVillager trader) {
		if (trader.isBaby()) return Unfit.YOUNG;
		if (trader instanceof Villager villager) {
			if (villager.getVillagerData().profession().is(VillagerProfession.NITWIT)) return Unfit.NITWIT;
			if (villager.getVillagerData().profession().is(VillagerProfession.NONE)) return Unfit.JOBLESS;
		}
		return trader.isSleeping() ? Unfit.ASLEEP : null;
	}

	/** One visit to a trader. */
	private static final class Visit extends StationVisit<MerchantMenu> {
		/** What the server is asked for. */
		private enum Step {
			/** To tell what the trader offers. */
			LOOKING,
			/** To take in what the next trades cost. */
			PAYING,
			/** To do them. */
			TAKING,
			/** To put what they gave into the inventory. */
			STORING,
			/** To put back there what is not paid after all. */
			RETURNING
		}

		private final AbstractVillager mob;
		/** Null to only list what is offered. */
		private final Wish wish;
		/** Null before the server has opened it. */
		private OpenTrade trade;
		private Step step = Step.LOOKING;
		private Answer answer = new Answer();
		/** The offer that is taken, or null before it is chosen. */
		private Deal deal;
		/** How many the player carried of each thing to pay before all trades. */
		private List<Integer> purse;
		/** What the server has done. */
		private Made made;
		/** How many more trades it is asked for now. */
		private int asked;
		/** The offer at the price that these cost. */
		private Offer now;
		/** How many of the first thing to pay the player carried before them. */
		private int before;
		/** Why it ends before all trades are done, or null as long as it does not. */
		private Stop why;
		/** The reply, or null while there is more to do. */
		private ToolResult reply;

		Visit(LocalPlayer player, AbstractVillager mob, Wish wish) {
			super(player, new EntityClick(player, mob, "the " + place(mob)), "trade with the " + name(mob), "trading with the " + place(mob),
				HudText.TRADING.of(Names.of(mob.getType())), MerchantScreen.class, ErrorCode.NOT_TRADED);
			this.mob = mob;
			this.wish = wish;
		}

		private static String place(AbstractVillager mob) {
			return name(mob) + " at " + BlockSurroundings.text(mob.blockPosition());
		}

		private Trader trader() {
			return new Trader(name(mob), mob instanceof Villager villager ? villager.getVillagerData().level() : null, BlockSurroundings.text(mob.blockPosition()));
		}

		/** Nobody buys what is worn. */
		@Override
		public boolean spares(ItemStack stack) {
			return true;
		}

		@Override
		public boolean bringsExperience() {
			return true;
		}

		/** It can fall asleep or walk away meanwhile. */
		@Override
		protected ToolResult refusal() {
			return choose(player, null, List.of(mob)).refused();
		}

		/** The client is not told why the server does not open it. Vanilla: {@code Villager.mobInteract}. */
		@Override
		protected String whyUnopened() {
			return "; it may be trading with someone else or have nothing to offer, or the server may not allow it";
		}

		@Override
		protected ToolResult move(MerchantMenu menu) {
			trade = new OpenTrade(player, menu);
			return null;
		}

		@Override
		protected boolean worked() {
			return reply != null;
		}

		@Override
		protected void goOn() {
			switch (answer.tick(isTold())) {
				case WAITING -> {
				}
				case TOLD -> {
					answer = new Answer();
					switch (step) {
						case LOOKING -> look();
						case PAYING -> take();
						case TAKING -> count();
						case STORING, RETURNING -> next();
					}
				}
				case SILENT -> {
					String known = unconfirmed();
					reply = ToolResult.error(ErrorCode.NOT_TRADED, "the server did not answer, or put the items back; it may not allow trading here" + (known == null ? "" : "; " + known));
				}
			}
		}

		private boolean isTold() {
			return switch (step) {
				case LOOKING -> !trade.offers().isEmpty();
				case PAYING -> trade.isPaid(asked);
				case TAKING -> !trade.isFilled();
				case STORING -> trade.isPutAway();
				case RETURNING -> trade.isGivenBack();
			};
		}

		private void look() {
			List<Offer> offers = trade.offers();
			if (wish == null) {
				reply = TradeRules.listed(trader(), offers);
				return;
			}
			TradeRules.Choice choice = TradeRules.choose(trader(), wish, offers);
			reply = choice.refused();
			if (reply != null) return;
			trade.choose(choice.offer());
			deal = new Deal(offers.get(choice.offer()), wish.times());
			purse = trade.purse();
			made = made(0);
			reply = TradeRules.noRoom(deal, trade.fits(wish.times()));
			if (reply != null) return;
			trade.select();
			pay();
		}

		private void pay() {
			now = trade.now();
			asked = now.atOnce(deal.times() - made.trades());
			before = trade.purse().getFirst();
			trade.pay(asked);
			step = Step.PAYING;
		}

		/** Looks at the offer and the room once more: the price can rise, and the player can pick up something until the server has told what lies there. */
		private void take() {
			why = isWorse() ? Stop.CHANGED : trade.hasRoom(asked) ? null : Stop.NO_ROOM;
			if (why == null) {
				trade.take(asked);
				step = Step.TAKING;
			} else {
				trade.giveBack();
				step = Step.RETURNING;
			}
		}

		private void count() {
			int taken = trade.taken();
			made = made(made.trades() + taken);
			if (taken < asked) why = Stop.REFUSED;
			trade.putAway();
			step = Step.STORING;
		}

		/** Goes on when the player has everything that the server has given, or else ends. */
		private void next() {
			boolean all = made.trades() == deal.times();
			if (why == null && !all && isWorse()) why = Stop.CHANGED;
			if (trade.isStuck()) reply = TradeRules.falls(deal, made);
			else if (why != null) reply = TradeRules.partly(deal, made, why);
			else if (all) reply = TradeRules.done(trader(), deal, made, trade.carries());
			else pay();
		}

		/** Cost: what the player picks up of the things to pay in the moment between counts as not paid. */
		private Made made(int trades) {
			List<Integer> left = trade.purse();
			return new Made(trades, IntStream.range(0, left.size()).mapToObj(i -> purse.get(i) - left.get(i)).toList());
		}

		private boolean isWorse() {
			Offer offer = trade.now();
			return offer == null || !offer.isAsGoodAs(deal.offer());
		}

		/** Derived: for each trade the server is asked three times, and once for the offers. */
		@Override
		protected int goOnTicks() {
			return (1 + 3 * (wish == null ? 0 : wish.times())) * Answer.MAX_TICKS;
		}

		@Override
		protected boolean mayClose() {
			return reply != null;
		}

		/** Vanilla: what still lies there comes back when it closes ({@code MerchantMenu.removed}). */
		@Override
		protected boolean kept() {
			return true;
		}

		@Override
		protected String unconfirmed() {
			if (deal == null) return null;
			return step == Step.TAKING ? TradeRules.unconfirmed(deal, made, now, asked, before) : TradeRules.confirmed(deal, made);
		}

		@Override
		protected ToolResult done() {
			return reply;
		}
	}
}
