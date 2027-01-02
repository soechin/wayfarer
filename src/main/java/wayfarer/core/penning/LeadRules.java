package wayfarer.core.penning;

import wayfarer.core.going.Approach;
import wayfarer.core.observe.SeenMob;
import wayfarer.core.observe.Unsuited;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Which animal the player puts on the lead to bring it into a pen, and what to say when it is none. */
public final class LeadRules {
	/** Design choice: how many blocks away it is at most for the player to set out, the same as for any other thing that a tool walks to. Cost: see there. */
	public static final int FARTHEST = Approach.MOST_BLOCKS;

	/** Why one of the kind is left where it is. */
	public enum Unfit implements Unsuited.Reason {
		/** Vanilla: a young one is grown up after 24000 ticks at most ({@code AgeableMob.BABY_START_AGE}). */
		YOUNG("too young", "it grows up within 20 minutes"),
		TAME("tame", "that one belongs to a player"),
		ON_A_LEAD("on a lead already", "somebody else holds that lead, or it is tied to a fence"),
		IN_THE_PEN("in this pen already", null),
		/** As an animal in somebody's fence is, or one on the other side of a river. */
		CUT_OFF("cut off from you, as in a pen", null),
		/** Vanilla: hostile mobs and villagers, for example ({@code Mob.canBeLeashed}). */
		NEVER("not to be put on a lead", "no mob of that kind follows on a lead, or not now");

		private final String text;
		private final String note;

		Unfit(String text, String note) {
			this.text = text;
			this.note = note;
		}

		@Override
		public String text() {
			return text;
		}

		@Override
		public String note() {
			return note;
		}

		@Override
		public boolean hasRemedy() {
			return false;
		}
	}

	/** @param unfit why it is left where it is, or null */
	public record Candidate(SeenMob mob, Unfit unfit) {
	}

	/**
	 * An animal whose lead the player holds.
	 *
	 * @param width of a grown one of the kind, in blocks
	 * @param pos   where it is, such as {@code 1,2,3}
	 */
	public record Held(String kind, double width, String pos) {
	}

	/**
	 * Which one to take.
	 *
	 * @param refused the reply when it is none, otherwise null
	 * @param animal  the index of the animal among the candidates; -1 when refused
	 */
	public record Choice(ToolResult refused, int animal) {
	}

	private LeadRules() {
	}

	/** Takes the nearest one that nothing speaks against. */
	public static Choice choose(String kind, List<Candidate> animals) {
		if (animals.isEmpty()) return new Choice(SeenMob.none(kind), -1);
		Comparator<Integer> nearest = Comparator.comparingDouble(i -> animals.get(i).mob().distance());
		int next = IntStream.range(0, animals.size()).filter(i -> animals.get(i).unfit() == null).boxed().min(nearest).orElse(-1);
		if (next < 0) return new Choice(none(kind, animals), -1);
		SeenMob mob = animals.get(next).mob();
		if (mob.distance() <= FARTHEST) return new Choice(null, next);
		List<Unfit> nearer = animals.stream().filter(animal -> animal.mob().distance() < mob.distance()).map(Candidate::unfit).toList();
		ToolResult tooFar = mob.tooFar(kind, "to put on a lead", "this tool goes after one that is at most " + FARTHEST + " blocks away");
		return new Choice(nearer.isEmpty() ? tooFar : tooFar.adding("; no nearer " + kind + notLed(nearer)), -1);
	}

	private static ToolResult none(String kind, List<Candidate> animals) {
		List<Unfit> reasons = animals.stream().map(Candidate::unfit).toList();
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "no " + kind + " near you" + notLed(reasons), Unsuited.hint(reasons));
	}

	private static String notLed(List<Unfit> reasons) {
		return " is to be led into the pen (" + Unsuited.counted(reasons) + ")";
	}

	/** Why the player does not go on with what they hold on leads already, or null when that is nothing, or one animal of the kind. */
	public static ToolResult refusal(String kind, List<Held> held) {
		if (held.isEmpty() || held.size() == 1 && held.getFirst().kind().equals(kind)) return null;
		String all = held.stream().map(one -> one.kind() + " at " + one.pos()).collect(Collectors.joining(", "));
		String reason = "you hold the lead of " + all + " already, and this tool leads one animal at a time";
		return ToolResult.error(ErrorCode.NOT_ALLOWED, reason, hint(held));
	}

	/** This tool does not bring in one that is too wide either, so that has to come off the lead. */
	private static String hint(List<Held> held) {
		if (held.size() > 1) return "ask the user to take all but one off the lead, then call it again";
		Held one = held.getFirst();
		return PenRules.tooWide(one.kind(), one.width()) == null ? "call it with kind=" + one.kind() + " first" : "ask the user to take it off the lead, then call it again";
	}
}
