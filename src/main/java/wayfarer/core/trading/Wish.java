package wayfarer.core.trading;

/**
 * What the AI wants of a trader.
 *
 * @param item  what to get, see {@link Goods#isMeantBy}
 * @param pay   one of the things to pay for it, or null when that does not matter
 * @param times how many trades
 */
public record Wish(String item, String pay, int times) {
}
