package wayfarer.core.repairing;

import wayfarer.core.items.Room;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/** What the tools for blocks that make one thing out of several have in common: how they find them, and what their replies say. */
public final class BenchRules {
	/** The next step when the player lacks what is to be used up. */
	static final String GET = "get what is missing first; only things that have no name are used up";
	/** The next step when joining two would give nothing, because the better one is new. */
	static final String LATER = "keep both, and join them when they are worn";

	private BenchRules() {
	}

	/** The indexes of those that are like this. */
	static List<Integer> all(List<Piece> carried, Predicate<Piece> like) {
		return IntStream.range(0, carried.size()).filter(i -> like.test(carried.get(i))).boxed().toList();
	}

	/** The index of the one that comes first, of equal ones the first; -1 out of none. */
	static int best(List<Integer> some, List<Piece> carried, Comparator<Piece> first) {
		return some.stream().min(Comparator.comparing(carried::get, first)).orElse(-1);
	}

	/** How many items there are in all stacks that are like this. */
	static int count(List<Piece> carried, Predicate<Piece> like) {
		return carried.stream().filter(like).mapToInt(piece -> piece.stack().count()).sum();
	}

	static ToolResult none(String item) {
		return ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + item + " in the inventory",
			"call get_status to see what you carry; when you wear it, take it off with equip first");
	}

	public static ToolResult noRoom(Piece makes) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "there is no room in the inventory for the " + makes.stack().id(), Room.MAKE);
	}

	/** For an error that comes after the result was taken, and before the server has confirmed it. */
	public static String unconfirmed(String tool, Choice choice) {
		return "you took what came out, so it may be done already; it is not if " + tool + " without apply still says " + choice.sign();
	}

	/** For an error that comes after that. */
	public static String confirmed(Piece makes) {
		return "before that it was done: " + makes.text();
	}
}
