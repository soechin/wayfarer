package wayfarer.core.result;

import java.util.List;

/** A part of a reply that lists things: a line about all of them, then one line for each. */
public final class Section {
	private Section() {
	}

	public static String of(Kv head, List<String> lines) {
		StringBuilder sb = new StringBuilder(head.toString());
		for (String line : lines) sb.append("\n- ").append(line);
		return sb.toString();
	}
}
