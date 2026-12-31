package wayfarer.core.smelting;

import wayfarer.core.result.Kv;

/**
 * What is in a furnace at one moment.
 *
 * @param kind   which kind of furnace it is
 * @param input  what is still to be smelted, or null
 * @param fuel   what lies there to be burned next, or null; also something that does not burn, such as the empty bucket of lava
 * @param result what is done, or null
 * @param lit    game ticks until the fuel that burns now is used up; 0 when none burns
 * @param cooked game ticks that the first item of the input has been smelted for
 */
public record Furnace(FurnaceKind kind, Stack input, Stack fuel, Stack result, int lit, int cooked) {
	/**
	 * Game ticks that each item takes in a plain furnace; see {@link FurnaceKind#itemTicks} for the others. Vanilla:
	 * {@code AbstractFurnaceBlockEntity.BURN_TIME_STANDARD}, the {@code cookingtime} of every recipe, also of those for the faster kinds.
	 */
	public static final int ITEM_TICKS = 200;

	/** @param burns game ticks that one of them burns in this furnace, or 0 if it is no fuel */
	public record Stack(String id, int count, int burns) {
	}

	/** How many are still to be smelted. */
	public int left() {
		return input == null ? 0 : input.count();
	}

	/** Game ticks until everything is smelted, with enough fuel. */
	public int work() {
		return input == null ? 0 : input.count() * kind.itemTicks() - cooked;
	}

	/** Game ticks that it burns on by itself. Vanilla: the last tick of a fuel does not smelt any more, but the first of the next one does. */
	public int heat() {
		return Math.max(0, lit - 1) + stored();
	}

	/**
	 * Whether fuel has gone and it does not burn longer for that, so that the server has told only half of what happened. Vanilla: it sends
	 * the items in a menu before the numbers ({@code AbstractContainerMenu.broadcastChanges}), so a fuel that begins to burn is gone a moment
	 * before the fire is there.
	 *
	 * @param before what was in it before
	 */
	public boolean lighting(Furnace before) {
		return stored() < before.stored() && lit <= before.lit;
	}

	/** Game ticks that the fuel burns that lies there. */
	private int stored() {
		return fuel == null ? 0 : fuel.count() * fuel.burns();
	}

	/** For how many of the items that are left there is fuel. */
	public int fueled() {
		return heat() >= work() ? left() : (heat() + cooked) / kind.itemTicks();
	}

	/** Game ticks until the last item is done for which there is fuel; 0 when none is. */
	public int ticks() {
		return fueled() == 0 ? 0 : fueled() * kind.itemTicks() - cooked;
	}

	/**
	 * Adds to a reply what it is doing, and what is done but still in it. Not how long it takes, because an AI that sees the time run down
	 * waits for the end instead of doing something else; {@link FurnaceNews} tells when it is done.
	 */
	public Kv tell(Kv reply) {
		reply.put("smelting", input == null ? "none" : input.id()).put("done", result == null ? null : result.count());
		if (input == null) return reply;
		boolean enough = fueled() == left();
		return reply.put("left", left()).put("fuel_for", enough ? null : fueled()).quote("hint", enough ? null : "call smelt here with fuel for the rest");
	}

	/** What keeps it from smelting something else. */
	String busy() {
		String has = "the " + kind.id() + " still has " + left() + " " + input.id() + " to smelt";
		return fueled() == left() ? has : has + ", and fuel for " + (fueled() == 0 ? "none" : "only " + fueled()) + " of them";
	}
}
