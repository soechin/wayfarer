package wayfarer.core.using;

import wayfarer.core.items.Room;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalRules.Candidate;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** What the player can tell their pets to do, and what the replies say about it. */
public enum PetOrder {
	SIT("sit", "sit down"),
	STAND("stand", "get up");

	/** What {@code order_pet} takes for this. */
	private final String word;
	/** The same as something that a pet does. */
	private final String act;

	PetOrder(String word, String act) {
		this.word = word;
		this.act = act;
	}

	/** The one with this word, or null. */
	public static PetOrder of(String word) {
		return Arrays.stream(values()).filter(order -> order.word.equals(word)).findFirst().orElse(null);
	}

	/**
	 * Why that is no order for a pet, or null.
	 *
	 * @param word  see {@link #of}
	 * @param kinds the kinds of pets that take one
	 */
	public static ToolResult refusal(String kind, String word, List<String> kinds) {
		if (!kinds.contains(kind)) return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "no " + kind + " sits down or gets up for a player", "give entity: "
			+ String.join(", ", kinds));
		return of(word) != null ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "a pet is not told to " + word, "give state: "
			+ Arrays.stream(values()).map(order -> order.word).collect(Collectors.joining(" or ")));
	}

	/** What the player does, such as {@code telling the wolf to sit down}. */
	public String doing(String kind) {
		return "telling the " + kind + " to " + act;
	}

	/** Which one to tell. */
	public AnimalRules.Wish wish(String kind) {
		return new Wish(this, kind);
	}

	private record Wish(PetOrder order, String kind) implements AnimalRules.Wish {
		@Override
		public String purpose() {
			return "to tell to " + order.act;
		}

		@Override
		public boolean grownFirst() {
			return false;
		}

		/** When all of the player's own do it already, there is nothing to do, whatever other ones are around. */
		@Override
		public ToolResult none(List<Candidate> animals) {
			List<Candidate> own = animals.stream().filter(animal -> animal.unfit() != Unfit.WILD && animal.unfit() != Unfit.NOT_YOURS).toList();
			if (own.isEmpty() || !own.stream().allMatch(animal -> animal.unfit() == Unfit.OBEYS)) {
				return AnimalRules.nobody("no " + kind + " near you can be told to " + order.act + " now", animals);
			}
			Candidate nearest = own.stream().min(Comparator.comparing(Candidate::distance)).orElseThrow();
			return ToolResult.ok(order.reply(kind, nearest.mob().pos()).put("changed", false));
		}
	}

	/**
	 * What to say when it has done so.
	 *
	 * @param pos  where it is, such as {@code 1,2,3}
	 * @param more how many others of the player's own do not do so yet
	 */
	public ToolResult done(String kind, String pos, int more) {
		return ToolResult.ok(reply(kind, pos).put("more", more > 0 ? more : null));
	}

	private Kv reply(String kind, String pos) {
		return Kv.of("OK").put("pet", kind).put("pos", pos).put("state", word);
	}

	/** What to say when the player has nothing to click on a pet with that would do nothing else to it. */
	public static ToolResult handsFull() {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "it takes an empty hand or a tool, such as a pickaxe: a click on a pet with anything else that you carry could use "
			+ "that up", Room.MAKE);
	}

	/** What to say when it did not do so. */
	public ToolResult disobeyed(String kind, String pos) {
		return ToolResult.error(ErrorCode.NOT_ORDERED, "the " + kind + " at " + pos + " did not " + act + "; something keeps it from that, or the server does not allow it here");
	}

	/** What to say when it is no longer there. */
	public static ToolResult gone(String kind) {
		return ToolResult.error(ErrorCode.NOT_ORDERED, "the " + kind + " is dead or gone");
	}

	/** The same as {@link #doing} for an error, when the server may still do what the player has clicked for. */
	public String unconfirmed(String kind) {
		return doing(kind) + ", after a click that the server had not confirmed yet";
	}
}
