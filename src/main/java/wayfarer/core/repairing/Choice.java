package wayfarer.core.repairing;

import wayfarer.core.items.Stack.Part;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Stream;

/**
 * What goes into an anvil, a grindstone or a smithing table.
 *
 * @param answer   the reply when nothing does, otherwise null
 * @param first    which one it changes, as its index among those carried; -1 with an answer
 * @param second   which one it uses up for that, the same way; -1 for none
 * @param count    how many of the second go in
 * @param template which smithing template it uses up, the same way; -1 for none
 * @param sign     tells later whether it was done; null with an answer
 */
public record Choice(ToolResult answer, int first, int second, int count, int template, Sign sign) {
	/**
	 * A number that the reply without {@code apply} has, and that is another one once it is done. The level is none, because experience can
	 * have brought it back, and in creative mode it stays.
	 */
	public record Sign(String key, int count) {
		Kv put(Kv reply) {
			return reply.put(key, count);
		}

		@Override
		public String toString() {
			return key + "=" + count;
		}
	}

	/** For a block that takes no template. */
	Choice(ToolResult answer, int first, int second, int count, Sign sign) {
		this(answer, first, second, count, -1, sign);
	}

	static Choice refused(ToolResult answer) {
		return new Choice(answer, -1, -1, 0, null);
	}

	/** What to take out of which stacks: first what it changes, then what it uses up, and last the template. */
	public List<Part> parts() {
		return Stream.of(new Part(first, 1), new Part(second, count), new Part(template, 1)).filter(part -> part.stack() >= 0).toList();
	}
}
