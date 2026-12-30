package wayfarer.core.penning;

import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * How things are when a call ends that was to bring an animal into a pen.
 *
 * @param kind    of the animal
 * @param animal  where it is, such as {@code 1,2,3}, or null when none was chosen, or it is gone
 * @param led     whether it is on the player's lead
 * @param inside  whether it is in the pen
 * @param gate    where the gate is
 * @param state   whether that is open
 * @param in      how many animals are in the pen
 * @param escaped those that have been in the pen since the call began and are no longer, such as {@code sheep pos=1,2,3}
 * @param lead    where the lead lies when the player has not picked it up, or null
 * @param you     where the player is
 */
public record PenReport(String kind, String animal, boolean led, boolean inside, String gate, GateState state, int in, List<String> escaped, String lead, String you) {
	/** How the gate is. */
	public enum GateState {
		OPEN("is open"),
		CLOSED("is closed"),
		/** The server has not answered yet, because the call ends in the same moment. */
		CLICKED("was open, and you have clicked on it to close it just now");

		private final String text;

		GateState(String text) {
			this.text = text;
		}
	}

	/** The reply when the animal is in the pen and the gate is closed. */
	public ToolResult done() {
		String first = Kv.of("OK").put("penned", kind).put("pos", animal).put("gate", gate).put("animals", in).put("lead_lies", lead).put("you", you).toString();
		return ToolResult.ok(escaped.isEmpty() ? first
			: Stream.concat(Stream.of(first, "escaped"), escaped.stream().map(one -> "- " + one)).collect(Collectors.joining("\n")));
	}

	/** What to add to the reason of an error, so that the AI knows what to look after. */
	public String after() {
		String where = animal == null ? null : "the " + kind + " is at " + animal + (inside ? " in the pen" : "") + (led ? ", on your lead" : ", not on your lead");
		String gone = escaped.isEmpty() ? null : "out of the pen since the call began: " + String.join(", ", escaped);
		return Stream.of(where, "the gate at " + gate + " " + state.text, "you are at " + you, lead == null ? null : "a lead lies at " + lead, gone)
			.filter(Objects::nonNull).collect(Collectors.joining("; ", "; ", ""));
	}
}
