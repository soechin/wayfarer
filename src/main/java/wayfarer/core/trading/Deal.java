package wayfarer.core.trading;

import java.util.List;

/** An offer that the player takes so many times. */
public record Deal(Offer offer, int times) {
	/**
	 * What has come of it so far.
	 *
	 * @param trades how many the server has done
	 * @param paid   what that has cost, as many numbers as there are things to pay. The price can fall in between
	 */
	public record Made(int trades, List<Integer> paid) {
	}

	/** Such as {@code 2 of 5 trades: bread:12 for emerald:2}. */
	String part(Made made) {
		return made.trades + " of " + times + " trades: " + offer.gives().text(made.trades) + " for " + offer.paid(made.paid);
	}
}
