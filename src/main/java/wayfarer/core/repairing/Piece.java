package wayfarer.core.repairing;

import wayfarer.core.items.Stack;
import wayfarer.core.result.Kv;

import java.util.List;

/**
 * A stack that the player carries, or what an anvil makes of it.
 *
 * @param lasts        how often it can be used when it is new, or null if it does not wear out
 * @param name         the name that somebody gave it, or null
 * @param enchantments those it has, such as {@code sharpness:2}
 */
public record Piece(Stack stack, Integer lasts, String name, List<String> enchantments) {
	boolean is(String item) {
		return stack.id().equals(item);
	}

	boolean hasName() {
		return name != null;
	}

	/** How many of its uses are gone. */
	int worn() {
		return lasts == null ? 0 : lasts - stack.uses();
	}

	/** Adds what it is to a reply. */
	Kv put(Kv reply) {
		return details(reply.put("item", stack.id()));
	}

	/** What it is, within a sentence. */
	String text() {
		return details(Kv.of(stack.id())).toString();
	}

	private Kv details(Kv kv) {
		return kv.put("uses", stack.uses()).put("enchantments", enchantments.isEmpty() ? null : String.join(",", enchantments));
	}
}
