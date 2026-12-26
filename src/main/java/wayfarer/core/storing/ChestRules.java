package wayfarer.core.storing;

import wayfarer.core.items.Stack;
import wayfarer.core.items.Stack.Part;
import wayfarer.core.observe.ItemList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Collectors;

/**
 * What is put into a chest or taken out of it, why it is not, and what the replies say. A chest is any block that keeps items, and is named
 * by its id and position, such as {@code barrel at 1,2,3}.
 */
public final class ChestRules {
	/** Which way the items go. */
	public enum Way {
		PUT, TAKE
	}

	/** Out of which stacks an item is moved, among those where it comes from. */
	public record Load(String item, List<Part> parts) {
		public int count() {
			return parts.stream().mapToInt(Part::count).sum();
		}
	}

	/**
	 * What to move.
	 *
	 * @param answer the reply when there is too little of something, otherwise null
	 * @param loads  one for each item; empty with an answer
	 */
	public record Choice(ToolResult answer, List<Load> loads) {
	}

	/** For how many of an item there is room where they are to go, after those before it in the list. */
	public record Room(String item, int count, int fits) {
	}

	/**
	 * What the server has made of a move.
	 *
	 * @param count how many were to go
	 * @param more  how many more there are where they came from than right after the move
	 * @param fewer how many fewer there are where they went
	 */
	public record Outcome(String item, int count, int more, int fewer) {
		/**
		 * How many the server has put back: these are missing on one side and too many on the other. What the player picks up meanwhile, or a
		 * hopper moves, changes one side only.
		 */
		public int back() {
			return Math.clamp(Math.min(more, fewer), 0, count);
		}

		/**
		 * How many have gone the way they were to go. Another player or a hopper may have taken some just before the player could. Cost: when
		 * the player picks up as many of the same item meanwhile, that does not show.
		 */
		public int went(Way way) {
			return way == Way.PUT ? count - back() : Math.clamp(count - fewer, 0, count);
		}
	}

	/** @param carry how many of it the player carries now */
	public record Moved(String item, int count, int carry) {
	}

	private ChestRules() {
	}

	/**
	 * Why the chest must not be opened now, or null.
	 *
	 * @param cover   what keeps its lid shut, such as {@code stone at 1,3,3}, or null
	 * @param piglins those that would see it, one line per kind
	 */
	public static ToolResult refusal(String chest, String cover, List<String> piglins) {
		// Vanilla: the server then does nothing, and does not say so.
		if (cover != null) return notAllowed(cover + " keeps the " + chest + " shut", "get that out of the way first, or use another chest");
		return piglins.isEmpty() ? null : notAllowed("opening the " + chest + " angers the piglins that see you: " + String.join("; ", piglins),
			"place blocks with place_block so that they no longer see you, or call chest again when get_surroundings no longer lists them");
	}

	/**
	 * Chooses what to move: as much as asked for, or nothing.
	 *
	 * @param items ids of what to move, each once
	 * @param count how many of it when there is one, or null for all
	 * @param from  the stacks where they come from: those in the inventory, or those in the chest
	 */
	public static Choice choose(Way way, String chest, List<String> items, Integer count, List<Stack> from) {
		String missing = items.stream().filter(item -> Stack.count(from, item) == 0).collect(Collectors.joining(" or "));
		if (!missing.isEmpty()) {
			return way == Way.PUT ? tooLittle("you carry no " + missing + " in the inventory", "call get_status to see what you carry")
				: tooLittle("there is no " + missing + " in the " + chest, "call chest with only the position to see what is in it");
		}
		if (count != null && count > Stack.count(from, items.getFirst())) {
			String all = Stack.count(from, items.getFirst()) + " " + items.getFirst();
			return way == Way.PUT ? tooLittle("you carry only " + all, "leave out count to put in all of it")
				: tooLittle("the " + chest + " has only " + all, "leave out count to take all of it");
		}
		return new Choice(null, items.stream().map(item -> new Load(item, Stack.take(from, item, count == null ? Stack.count(from, item) : count,
			way == Way.PUT ? Stack.LEAST_MISSED_FIRST : Stack.BEST_FIRST))).toList());
	}

	private static Choice tooLittle(String reason, String hint) {
		return new Choice(ToolResult.error(ErrorCode.NO_ITEM, reason, hint), List.of());
	}

	/** Why these items may not go into the chest, whatever room there is, or null. */
	public static ToolResult notTaken(String chest, List<String> items) {
		return items.isEmpty() ? null : notAllowed("the " + chest + " does not take " + String.join(" or ", items), "put it into another kind of chest");
	}

	/** Why not everything fits, or null. */
	public static ToolResult tooFull(Way way, String chest, List<Room> rooms) {
		String full = rooms.stream().filter(room -> room.fits < room.count).map(room -> room.fits + " of " + room.count + " " + room.item)
			.collect(Collectors.joining(", "));
		if (full.isEmpty()) return null;
		return way == Way.PUT ? notAllowed("the " + chest + " has room for only " + full, "put in fewer, take something out first, or use another chest")
			: notAllowed("you have room for only " + full, "take fewer, or put in, place or drop something you carry first");
	}

	private static ToolResult notAllowed(String reason, String hint) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, reason, hint);
	}

	/**
	 * The reply after a look into it.
	 *
	 * @param otherHalf the position of the other half of a large chest, or null
	 * @param free      how many slots are empty in the chest
	 * @param carried   how many are in the inventory
	 */
	public static ToolResult looked(String otherHalf, int free, int carried, List<ItemList.Item> items) {
		return ToolResult.ok(first(free, carried).put("other_half", otherHalf) + "\n"
			+ Section.of(Kv.of("items").put("none", items.isEmpty() ? true : null), ItemList.lines(items)));
	}

	/** The reply after moving items, with the same numbers. */
	public static ToolResult moved(Way way, int free, int carried, List<Moved> moved) {
		return ToolResult.ok(first(free, carried) + "\n" + Section.of(Kv.of(way == Way.PUT ? "put" : "took"), moved.stream()
			.map(one -> Kv.of(one.item).put("n", one.count).put("carry", one.carry).toString()).toList()));
	}

	/** What was moved, for an error that comes before the server has confirmed it, or null if nothing was. */
	public static String unconfirmed(Way way, List<Load> loads) {
		return loads.isEmpty() ? null : "before that you " + (way == Way.PUT ? "put in " : "took out ")
			+ loads.stream().map(load -> load.count() + " " + load.item).collect(Collectors.joining(", ")) + ", which the server has not confirmed: look into it with chest before you do that again";
	}

	/** What the server has put back, for an error, and what it has not, so that the AI does not move that again. */
	public static String putBack(Way way, List<Outcome> outcomes) {
		String gone = outcomes.stream().filter(one -> one.went(way) > 0).map(one -> one.went(way) + " " + one.item).collect(Collectors.joining(", "));
		if (gone.isEmpty()) return "the server put the items back";
		return "the server put back " + outcomes.stream().filter(one -> one.back() > 0).map(one -> one.back() + " " + one.item).collect(Collectors.joining(", "))
			+ ", but not " + gone + ", which " + (way == Way.PUT ? "the chest has now" : "you carry now");
	}

	private static Kv first(int free, int carried) {
		return Kv.of("OK").put("chest_free", free).put("free", carried);
	}
}
