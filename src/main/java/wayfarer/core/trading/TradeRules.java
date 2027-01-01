package wayfarer.core.trading;

import wayfarer.core.items.Room;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;
import wayfarer.core.trading.Deal.Made;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Which offer of a trader the AI means, why it is not taken, and what the replies say. */
public final class TradeRules {
	/** Why the trades end before all of them are done. */
	public enum Stop {
		REFUSED("the server did not do more; it may not allow it", null),
		NO_ROOM("you picked up something, and there is no room any more", "make room with drop, then call trade for the rest"),
		CHANGED("the trader has changed its offers meanwhile", "call trade without item to see the offers now");

		private final String text;
		/** What to do then, or null for the usual. */
		private final String hint;

		Stop(String text, String hint) {
			this.text = text;
			this.hint = hint;
		}
	}

	/**
	 * What to take.
	 *
	 * @param refused the reply when it is nothing, otherwise null
	 * @param offer   its index among the offers; -1 when refused
	 */
	public record Choice(ToolResult refused, int offer) {
	}

	private TradeRules() {
	}

	/** The reply that lists all offers, in the order in which the trader has them. */
	public static ToolResult listed(Trader trader, List<Offer> offers) {
		return ToolResult.ok(trader.addTo(Kv.of("OK")) + "\n" + Section.of(Kv.of("offers"), offers.stream()
			.map(offer -> offer.gives().details().addTo(Kv.of(offer.gives().id()).put("n", offer.gives().count())).put("price", offer.price(1))
				.put("left", offer.left()).put("can_pay", offer.payable()).toString()).toList()));
	}

	/** The offer that the AI means, if the trader still makes it so often and the player can pay for it. */
	public static Choice choose(Trader trader, Wish wish, List<Offer> offers) {
		String who = "the " + trader.name() + " at " + trader.pos();
		// Someone who asks for a bow does not mean the enchanted one when there are both.
		List<Integer> same = which(offers, offer -> offer.gives().name().equals(wish.item()));
		if (same.isEmpty()) same = which(offers, offer -> offer.gives().isMeantBy(wish.item()));
		if (same.isEmpty()) {
			return refuse(ErrorCode.NO_ITEM, who + " does not give " + wish.item() + "; it gives " + offers.stream().map(offer -> offer.gives().name()).distinct()
				.collect(Collectors.joining(", ")), "name one of these, or with trader another one that get_surroundings lists, such as trader=librarian; when you mean another "
				+ trader.name() + ", go beside them with goto first");
		}
		List<Integer> meant = same.stream().filter(i -> wish.pay() == null || offers.get(i).price().stream().anyMatch(cost -> cost.goods().isMeantBy(wish.pay())))
			.toList();
		if (meant.isEmpty()) {
			return refuse(ErrorCode.NO_ITEM, who + " does not take " + wish.pay() + " for that; it gives " + texts(offers, same), "leave out pay, or name what it takes");
		}
		if (meant.stream().map(i -> offers.get(i).names()).distinct().count() > 1) {
			return refuse(ErrorCode.INVALID_ARGUMENT, who + " has several such offers: " + texts(offers, meant), whichHint(meant.stream().map(offers::get).toList()));
		}
		// Design choice: of offers that differ only in the numbers, the cheapest that is still made so often. Cost: the AI is not asked.
		int best = meant.stream().min(Comparator.<Integer, Boolean>comparing(i -> offers.get(i).left() < wish.times())
			.thenComparing(i -> offers.get(i).price().getFirst().goods().count())).orElseThrow();
		ToolResult refused = refusal(who, offers.get(best), wish.times());
		return new Choice(refused, refused == null ? best : -1);
	}

	private static String whichHint(List<Offer> several) {
		Offer one = several.getFirst();
		return several.stream().allMatch(offer -> offer.gives().name().equals(one.gives().name()))
			? "say with pay what you give for it, such as pay=" + one.price().getLast().goods().name() : "say which, such as item=" + one.gives().name();
	}

	private static List<Integer> which(List<Offer> offers, Predicate<Offer> wanted) {
		return IntStream.range(0, offers.size()).filter(i -> wanted.test(offers.get(i))).boxed().toList();
	}

	private static String texts(List<Offer> offers, List<Integer> which) {
		return which.stream().map(i -> offers.get(i).text(1)).collect(Collectors.joining(" or "));
	}

	private static Choice refuse(ErrorCode code, String reason, String hint) {
		return new Choice(ToolResult.error(code, reason, hint), -1);
	}

	/** Why the offer cannot be taken so often, or null. */
	private static ToolResult refusal(String who, Offer offer, int times) {
		if (offer.left() < times) {
			// Vanilla: Villager.allowedToRestock and WanderingTrader, which never restocks.
			return ToolResult.error(ErrorCode.NO_ITEM, who + (offer.left() == 0 ? " is sold out of " : " makes only " + offer.left() + " of " + times + " trades now: ")
				+ offer.text(1), (offer.left() == 0 ? "" : "trade fewer times, or ") + "go to another trader, or call trade again the next day: a villager "
				+ "that gets to its workstation makes its offers again up to twice a day, a wandering_trader never");
		}
		if (offer.payable() >= times) return null;
		String lacking = offer.price().stream().filter(cost -> cost.carried() < cost.goods().count() * times)
			.map(cost -> cost.carried() + " of " + cost.goods().count() * times + " " + cost.goods().name()).collect(Collectors.joining(" and "));
		return ToolResult.error(ErrorCode.NO_ITEM, "you can pay for only " + offer.payable() + " of " + times + " trades, " + offer.text(1)
			+ " each: you carry " + lacking, "trade fewer times, or get more first; renamed, enchanted and damaged items do not count");
	}

	/**
	 * Why not everything that comes out fits into the inventory, or null.
	 *
	 * @param fits for how many of the trades there is room
	 */
	public static ToolResult noRoom(Deal deal, int fits) {
		if (fits >= deal.times()) return null;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "you have room for only " + fits + " of " + deal.times() + " trades, "
			+ deal.offer().gives().text(1) + " each", "trade fewer times, or " + Room.MAKE);
	}

	/**
	 * The reply after all trades.
	 *
	 * @param trader as it is now: its level can have risen
	 * @param carry  how many of what they gave the player carries now
	 */
	public static ToolResult done(Trader trader, Deal deal, Made made, int carry) {
		Goods gives = deal.offer().gives();
		Kv reply = gives.details().addTo(Kv.of("OK").put("got", gives.id()).put("n", gives.count() * deal.times())).put("carry", carry)
			.put("paid", deal.offer().paid(made.paid())).put("left", deal.offer().left() - deal.times());
		return ToolResult.ok(trader.addTo(reply));
	}

	/** The error when not all trades are done. */
	public static ToolResult partly(Deal deal, Made made, Stop why) {
		return ToolResult.error(ErrorCode.NOT_TRADED, why.text + ", so " + (made.trades() == 0 ? "nothing is traded" : "you made only " + deal.part(made)), why.hint);
	}

	/** The error when the player has no room for something that is still with the trader. Vanilla throws it on the ground when the screen closes. */
	public static ToolResult falls(Deal deal, Made made) {
		String known = confirmed(deal, made);
		return ToolResult.error(ErrorCode.NOT_TRADED, "you picked up something, and there is no room any more for everything, so a part of it falls on the ground"
			+ (known == null ? "" : "; " + known), Room.PICK_UP);
	}

	/** For an error that comes after some trades, or null if there was none. */
	public static String confirmed(Deal deal, Made made) {
		return made.trades() == 0 ? null : "before that you made " + deal.part(made);
	}

	/**
	 * For an error that comes after the server was asked for more trades, and before it has confirmed them.
	 *
	 * @param made    what it had confirmed before
	 * @param now     the offer at the price of the trades that it was asked for then
	 * @param asked   how many these are
	 * @param carried how many of the first thing to pay the player carried then
	 */
	public static String unconfirmed(Deal deal, Made made, Offer now, int asked, int carried) {
		return (made.trades() == 0 ? "" : confirmed(deal, made) + "; ") + "you took " + now.text(asked) + ", so that may be done already; it is not if you still carry "
			+ carried + " " + deal.offer().price().getFirst().goods().id();
	}
}
