package wayfarer.core.smelting;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Collectors;

/**
 * What the AI wants to put into a furnace.
 *
 * @param item  what to smelt, or null
 * @param count how many of it
 * @param fuel  what to burn, or null
 * @param fuels every fuel the player carries
 */
public record Order(Supply item, int count, Supply fuel, List<Supply> fuels) {
	/**
	 * An item that the player can put into the furnace.
	 *
	 * @param carried how many they carry
	 * @param stack   how many fit into one slot
	 * @param burns   game ticks that one of them burns in the furnace that it is for, or 0 if it is no fuel
	 */
	public record Supply(String id, int carried, int stack, int burns) {
	}

	/**
	 * What to do with a furnace.
	 *
	 * @param refused   why nothing can be done, or null
	 * @param clearFuel whether to take out what lies there as fuel, because it does not burn, or to put in another one
	 * @param fuel      how many of the fuel to put in
	 */
	public record Load(ToolResult refused, boolean clearFuel, int fuel) {
	}

	/**
	 * Derived: a furnace that burns without anything to smelt, or with the last item nearly done, burns for nothing until the server hears
	 * of the new ones, which takes no longer than its answer. Cost: sometimes one more fuel than needed.
	 */
	private static final int BURNS_AWAY = WaitLimits.REACTION;

	/** Which fuels an ordinary player gets first. */
	private static final String FUELS = "such as coal, charcoal or oak_planks";

	/** Why the player cannot do it with any furnace of this kind, or null. */
	public ToolResult impossible(FurnaceKind kind) {
		if (item != null && item.carried() < count) {
			return ToolResult.error(ErrorCode.NO_ITEM, "you carry " + item.carried() + " " + item.id() + " to smelt, not " + count,
				"smelt fewer, or get more first");
		}
		if (fuel != null && fuel.burns() == 0) {
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, fuel.id() + " is no fuel; " + choice(kind), "name another fuel; when you carry none, get some first, " + FUELS);
		}
		return null;
	}

	/** What it takes to have everything in the furnace smelted that is in it then, after what is done has been taken out. */
	public Load load(Furnace furnace) {
		FurnaceKind kind = furnace.kind();
		Furnace.Stack input = furnace.input();
		Furnace.Stack old = furnace.fuel();
		if (item != null) {
			boolean same = input == null || input.id().equals(item.id());
			int room = same ? item.stack() - furnace.left() : 0;
			if (count > room) {
				if (input == null) return refuse(ErrorCode.NOT_ALLOWED, "a " + kind.id() + " has room for only " + room + " " + item.id(), "smelt fewer at a time");
				return refuse(ErrorCode.NOT_ALLOWED, furnace.busy() + (same ? ", and room for " + room + " more" : ""),
					room > 0 ? "call smelt with count=" + room + " or less, or use another furnace"
						: furnace.fueled() == furnace.left() ? "use another furnace, or call smelt again when a reply has ended with smelt_done"
						: "call smelt with only fuel to finish that first, or use another furnace");
			}
		}
		boolean useless = old != null && old.burns() == 0;
		if (item == null && fuel == null) return new Load(null, useless, 0);

		int all = furnace.left() + count;
		int missing = furnace.work() + count * kind.itemTicks() - furnace.heat();
		if (count > 0 && furnace.work() <= BURNS_AWAY) missing += Math.min(furnace.lit(), BURNS_AWAY);
		if (all == 0 || missing <= 0) return new Load(null, useless, 0);
		if (fuel == null) {
			int enough = all - Math.ceilDiv(missing, kind.itemTicks());
			return refuse(ErrorCode.NO_ITEM, "the " + kind.id() + " has " + (enough <= 0 ? "no fuel for " : "fuel for only " + enough + " of ") + all + " " + smelted(input)
				+ "; " + choice(kind), fuels.stream().anyMatch(one -> spare(one) > 0) ? "call smelt again with fuel" : orFewer("get fuel first, " + FUELS));
		}
		boolean other = old != null && !old.id().equals(fuel.id());
		if (other) missing += old.count() * old.burns();
		int more = Math.ceilDiv(missing, fuel.burns());
		int room = fuel.stack() - (old == null || other ? 0 : old.count());
		if (more > room) {
			return refuse(ErrorCode.NOT_ALLOWED, all + " " + smelted(input) + " take " + more + " " + fuel.id() + " more, and the " + kind.id() + " has room for " + room,
				orFewer("use a fuel that burns longer"));
		}
		if (more > spare(fuel)) {
			return refuse(ErrorCode.NO_ITEM, all + " " + smelted(input) + " take " + more + " " + fuel.id() + " more, and you carry " + spare(fuel)
				+ (spare(fuel) < fuel.carried() ? " besides" : "") + "; " + choice(kind), orFewer("use another fuel, or get more fuel first"));
		}
		return new Load(null, other, more);
	}

	/**
	 * What was moved, for an error that comes before the reply, or null if nothing was.
	 *
	 * @param before what was in the furnace until then
	 */
	public String unconfirmed(Furnace before, Load load) {
		String out = both(named(before.result()), load.clearFuel() ? named(before.fuel()) : null);
		String in = both(item == null ? null : count + " " + item.id(), load.fuel() == 0 ? null : load.fuel() + " " + fuel.id() + " as fuel");
		String moved = both(out == null ? null : "took out " + out, in == null ? null : "put in " + in);
		return moved == null ? null : "before that you " + moved + ", which the server has not confirmed";
	}

	private static String named(Furnace.Stack stack) {
		return stack == null ? null : stack.count() + " " + stack.id();
	}

	/** The two of them together, or the one that is not null, or null. */
	private static String both(String one, String other) {
		return one == null ? other : other == null ? one : one + " and " + other;
	}

	/** What is in the furnace already cannot be made fewer. */
	private String orFewer(String hint) {
		return count > 1 ? hint + ", or smelt fewer" : hint;
	}

	private String smelted(Furnace.Stack input) {
		return item == null ? input.id() : item.id();
	}

	/** How many of a fuel the player still carries when what is to be smelted is in the furnace. */
	private int spare(Supply burned) {
		return item != null && item.id().equals(burned.id()) ? burned.carried() - count : burned.carried();
	}

	/** The fuels to choose from, with how many items the player can smelt with each. */
	private String choice(FurnaceKind kind) {
		String each = fuels.stream().filter(one -> spare(one) > 0)
			.map(one -> one.id() + " n=" + spare(one) + " (for " + Math.min(spare(one), one.stack()) * one.burns() / kind.itemTicks() + ")")
			.collect(Collectors.joining(", "));
		if (!each.isEmpty()) return "you carry the fuels " + each;
		return fuels.isEmpty() ? "you carry no fuel" : "you carry no fuel besides the " + count + " " + item.id() + " to smelt";
	}

	private static Load refuse(ErrorCode code, String reason, String hint) {
		return new Load(ToolResult.error(code, reason, hint), false, 0);
	}
}
