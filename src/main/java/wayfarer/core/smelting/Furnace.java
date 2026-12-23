package wayfarer.core.smelting;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.Kv;

/**
 * What is in a furnace at one moment.
 *
 * @param input  what is still to be smelted, or null
 * @param fuel   what lies there to be burned next, or null; also something that does not burn, such as the empty bucket of lava
 * @param result what is done, or null
 * @param lit    game ticks until the fuel that burns now is used up; 0 when none burns
 * @param cooked game ticks that the first item of the input has been smelted for
 */
public record Furnace(Stack input, Stack fuel, Stack result, int lit, int cooked) {
	/** Vanilla: {@code AbstractFurnaceBlockEntity.BURN_TIME_STANDARD}, the time of every recipe for a furnace ({@code cookingtime}). */
	public static final int ITEM_TICKS = 200;

	/** @param burns game ticks that one of them burns, or 0 if it is no fuel */
	public record Stack(String id, int count, int burns) {
	}

	/** How many are still to be smelted. */
	public int left() {
		return input == null ? 0 : input.count();
	}

	/** Game ticks until everything is smelted, with enough fuel. */
	public int work() {
		return input == null ? 0 : input.count() * ITEM_TICKS - cooked;
	}

	/** Game ticks that it burns on by itself. Vanilla: the last tick of a fuel does not smelt any more, but the first of the next one does. */
	public int heat() {
		return Math.max(0, lit - 1) + (fuel == null ? 0 : fuel.count() * fuel.burns());
	}

	/** For how many of the items that are left there is fuel. */
	public int fueled() {
		return heat() >= work() ? left() : (heat() + cooked) / ITEM_TICKS;
	}

	/** Game ticks until the last item is done for which there is fuel; 0 when none is. */
	public int ticks() {
		return fueled() == 0 ? 0 : fueled() * ITEM_TICKS - cooked;
	}

	/** Adds to a reply what it is doing, and what is done but still in it. */
	public Kv tell(Kv reply) {
		reply.put("smelting", input == null ? "none" : input.id()).put("done", result == null ? null : result.count());
		if (input == null) return reply;
		return reply.put("left", left()).put("fuel_for", fueled() < left() ? fueled() : null).put("seconds", seconds());
	}

	/** What keeps it from smelting something else. */
	String busy() {
		String has = "the furnace still has " + left() + " " + input.id() + " to smelt";
		return fueled() == left() ? has + ", for about " + seconds() + " seconds"
			: has + ", and fuel for " + (fueled() == 0 ? "none" : "only " + fueled()) + " of them";
	}

	private int seconds() {
		return Math.ceilDiv(ticks(), WaitLimits.SECOND);
	}
}
