package wayfarer.core.repairing;

import wayfarer.core.items.Stack.Part;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Stream;

/**
 * What goes into an anvil or a grindstone.
 *
 * @param answer the reply when nothing does, otherwise null
 * @param first  which one it changes, as its index among those carried; -1 with an answer
 * @param second which one it uses up for that, the same way; -1 for none
 * @param count  how many of the second go in
 * @param sign   tells later whether it was done; null with an answer
 */
public record Choice(ToolResult answer, int first, int second, int count, Sign sign) {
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

	static Choice refused(ToolResult answer) {
		return new Choice(answer, -1, -1, 0, null);
	}

	/** What to take out of which stacks: first what it changes, and then what it uses up. */
	public List<Part> parts() {
		return Stream.of(new Part(first, 1), new Part(second, count)).filter(part -> part.stack() >= 0).toList();
	}
}
