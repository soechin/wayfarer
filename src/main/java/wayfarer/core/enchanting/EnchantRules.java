package wayfarer.core.enchanting;

import wayfarer.core.items.Levels;
import wayfarer.core.items.Room;
import wayfarer.core.items.Stack;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Which item goes into an enchanting table, why none does, why an offer is not taken, and what the replies say. */
public final class EnchantRules {
	/**
	 * A stack that the player carries.
	 *
	 * @param enchantable  whether the table takes it: it is of a kind that can be enchanted, and is not yet
	 * @param enchantments those it has, such as {@code sharpness:2}
	 */
	public record Piece(Stack stack, boolean enchantable, List<String> enchantments) {
		private boolean is(String item) {
			return stack.id().equals(item);
		}
	}

	/**
	 * Which one to put in.
	 *
	 * @param answer the reply when there is none, otherwise null
	 * @param piece  its index among those carried; -1 with an answer
	 */
	public record Choice(ToolResult answer, int piece) {
	}

	/**
	 * What the player has to pay with.
	 *
	 * @param lapis     how many lapis lazuli
	 * @param unlimited whether they can take every offer, whatever they have. Vanilla: in creative mode ({@code EnchantmentMenu.clickMenuButton})
	 */
	public record Purse(int level, int lapis, boolean unlimited) {
	}

	/** How the table offers more. Vanilla: {@code BOOKSHELF_OFFSETS} and {@code isValidBookShelf} of {@code EnchantingTableBlock}. */
	private static final String SHELVES = "place bookshelves two blocks away from the table to the side, as high as the table or one block higher, with air in "
		+ "between";

	private EnchantRules() {
	}

	/**
	 * Of several that can be enchanted, chooses the best: one out of the smallest stack, then the least worn, then the first.
	 *
	 * @param option the offer to take, or null for none
	 * @param free   how many inventory slots are empty
	 */
	public static Choice choose(String item, Integer option, List<Piece> carried, Purse purse, int free) {
		int best = IntStream.range(0, carried.size()).filter(i -> carried.get(i).is(item) && carried.get(i).enchantable).boxed()
			.min(Comparator.comparing(i -> carried.get(i).stack, Stack.BEST_FIRST)).orElse(-1);
		if (best >= 0) {
			ToolResult refused = option == null ? null : refusal(option, carried.get(best), purse, free);
			return new Choice(refused, refused == null ? best : -1);
		}
		List<Piece> same = carried.stream().filter(piece -> piece.is(item)).toList();
		if (same.isEmpty()) {
			return new Choice(ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + item + " in the inventory",
				"call get_status to see what you carry; when you wear it, take it off with equip first"), -1);
		}
		String enchantments = String.join(",", same.getFirst().enchantments);
		return new Choice(enchantments.isEmpty()
			? ToolResult.error(ErrorCode.NOT_ALLOWED, "an enchanting table does not enchant " + item,
				"name a tool, a weapon, armor or a book; for something else that wears out, for example shears, flint_and_steel, a shield or an elytra, call "
					+ "anvil and give with=enchanted_book")
			: ToolResult.error(ErrorCode.NOT_ALLOWED, "the " + item + " you carry is enchanted already: " + enchantments,
				"use it as it is; to add an enchantment, call anvil and give with=enchanted_book"), -1);
	}

	/** Why the offer cannot be taken, whatever it is, or null. */
	private static ToolResult refusal(int option, Piece piece, Purse purse, int free) {
		ToolResult tooExpensive = tooExpensive(option, purse);
		if (tooExpensive != null) return tooExpensive;
		// Only a book comes out of a stack. The slot of anything else stays free for it. Cost: one that the lapis lazuli leaves does not count.
		return piece.stack.count() == 1 || free > 0 ? null : ToolResult.error(ErrorCode.NOT_ALLOWED,
			"there is no room in the inventory for the enchanted " + piece.stack.id(), Room.MAKE);
	}

	private static ToolResult tooExpensive(int option, Purse purse) {
		return purse.lapis >= option || purse.unlimited ? null : ToolResult.error(ErrorCode.NO_ITEM,
			"option " + option + " costs " + option + " lapis_lazuli, and you carry " + purse.lapis,
			option == 1 ? "get lapis_lazuli first" : "take an option that costs less, or get lapis_lazuli first");
	}

	/** Why the offer cannot be taken, now that the table has told them, or null. The player can have dropped lapis lazuli meanwhile. */
	public static ToolResult refusal(String item, int option, List<Offer> offers, Purse purse) {
		List<String> there = offers.stream().filter(Offer::isThere).map(offer -> String.valueOf(offer.option())).toList();
		if (!there.contains(String.valueOf(option))) {
			return there.isEmpty() ? ToolResult.error(ErrorCode.NOT_ALLOWED, "the table offers nothing for " + item, SHELVES)
				: ToolResult.error(ErrorCode.NOT_ALLOWED, "the table does not offer option " + option + " for " + item + ", only " + String.join(" and ", there),
					"take one of these, or " + SHELVES);
		}
		int level = offers.get(option - 1).level();
		return purse.level >= level || purse.unlimited ? tooExpensive(option, purse) : ToolResult.error(ErrorCode.NOT_ALLOWED,
			"option " + option + " needs level " + level + ", and you have " + purse.level,
			"take an option that needs a lower level, or " + Levels.GET);
	}

	/**
	 * The reply that lists what the table offers for the item.
	 *
	 * @param shelves how many bookshelves count for the table
	 */
	public static ToolResult offered(String item, int shelves, List<Offer> offers, Purse purse) {
		List<String> lines = offers.stream().filter(Offer::isThere).map(Offer::line).toList();
		return ToolResult.ok(told(item, purse).put("bookshelves", shelves) + "\n"
			+ Section.of(Kv.of("offers").put("none", lines.isEmpty() ? true : null), lines));
	}

	/**
	 * The reply after enchanting.
	 *
	 * @param item what it is now: a book has become an {@code enchanted_book}
	 */
	public static ToolResult enchanted(String item, List<String> enchantments, Purse purse) {
		return ToolResult.ok(told(item, purse).put("enchantments", String.join(",", enchantments)));
	}

	/**
	 * For an error that comes before the server has confirmed it. What the table offers after that does not tell whether it happened, because it
	 * can be for another one of the kind. The lapis lazuli does, except in creative mode; the level can have come back with some experience.
	 *
	 * @param before what the player had just before they took the offer
	 */
	public static String unconfirmed(String item, int option, Purse before) {
		return "you took option " + option + ", so the " + item + " may be enchanted already"
			+ (before.unlimited ? "" : "; it is not if enchant without option still says lapis=" + before.lapis);
	}

	/** For an error that comes after that. */
	public static String confirmed(String item, List<String> enchantments) {
		return "before that the " + item + " was enchanted: " + String.join(",", enchantments);
	}

	private static Kv told(String item, Purse purse) {
		return Kv.of("OK").put("item", item).put("level", purse.level).put("lapis", purse.lapis);
	}
}
