package wayfarer.core.trading;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * One offer of a trader.
 *
 * @param gives what the player gets
 * @param price what they pay for it now, with every discount and surcharge: one item or two
 * @param left  how often the trader still makes it
 */
public record Offer(Goods gives, List<Cost> price, int left) {
	/** @param carried how many the player carries that may be given away for it */
	public record Cost(Goods goods, int carried) {
	}

	/** What the AI can tell offers apart by: what they give, and what for. */
	List<String> names() {
		return Stream.concat(Stream.of(gives), price.stream().map(Cost::goods)).map(Goods::name).toList();
	}

	/** What so many trades cost, such as {@code emerald:24,book:2}. */
	String price(int trades) {
		return paid(price.stream().map(cost -> cost.goods.count() * trades).toList());
	}

	/** The things to pay with these numbers, such as {@code emerald:24,book:2}. */
	String paid(List<Integer> counts) {
		return IntStream.range(0, counts.size()).mapToObj(i -> price.get(i).goods.name() + ":" + counts.get(i)).collect(Collectors.joining(","));
	}

	/** Such as {@code bread:12 for emerald:2}. */
	String text(int trades) {
		return gives.text(trades) + " for " + price(trades);
	}

	/** How often the player can pay for it. */
	int payable() {
		return price.stream().mapToInt(cost -> cost.carried / cost.goods.count()).min().orElseThrow();
	}

	/**
	 * How many of so many trades can be done in one go. Vanilla: what is paid lies in one slot for each item ({@code MerchantMenu}), and the mouse
	 * holds one stack of what comes out.
	 */
	public int atOnce(int trades) {
		return IntStream.concat(IntStream.of(trades), Stream.concat(Stream.of(gives), price.stream().map(Cost::goods))
			.mapToInt(goods -> Math.max(1, goods.stack() / goods.count()))).min().getAsInt();
	}

	/**
	 * Whether it still is the offer that was chosen, and costs no more. Vanilla: every trade makes a villager think better of the player, which
	 * can lower the price while they trade ({@code Villager.onReputationEventFrom}); it rises when the villager makes its offers again.
	 */
	public boolean isAsGoodAs(Offer chosen) {
		return gives.equals(chosen.gives) && names().equals(chosen.names())
			&& IntStream.range(0, price.size()).allMatch(i -> price.get(i).goods.count() <= chosen.price.get(i).goods.count());
	}
}
