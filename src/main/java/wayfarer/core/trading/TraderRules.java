package wayfarer.core.trading;

import wayfarer.core.observe.SeenMob;
import wayfarer.core.observe.Unsuited;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Which of several villagers and wandering traders the player trades with, and what to say when it is none of them. */
public final class TraderRules {
	/** Why one of them does not trade now. Vanilla ({@code Villager.mobInteract}, {@code WanderingTrader.mobInteract}). */
	public enum Unfit implements Unsuited.Reason {
		YOUNG("too young", null),
		NITWIT("nitwit", "a nitwit never trades"),
		JOBLESS("without a profession", "to give one a profession, place a block for it near them that nobody uses, such as a composter or a lectern", true),
		ASLEEP("asleep", "a villager sleeps at night: call trade again in the morning", true);

		private final String text;
		private final String note;
		private final boolean remedy;

		Unfit(String text, String note) {
			this(text, note, false);
		}

		Unfit(String text, String note, boolean remedy) {
			this.text = text;
			this.note = note;
			this.remedy = remedy;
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
			return remedy;
		}
	}

	/**
	 * One of them.
	 *
	 * @param name  its profession, {@code wandering_trader}, or for one without a profession {@code villager}
	 * @param unfit why it does not trade now, or null
	 */
	public record Candidate(String name, SeenMob mob, Unfit unfit) {
		private double distance() {
			return mob.distance();
		}

		private ToolResult outOfReach(double reach) {
			return mob.outOfReach(name, "to trade with", reach);
		}
	}

	/**
	 * Whom to trade with.
	 *
	 * @param refused the reply when it is nobody, otherwise null
	 * @param trader  its index among the candidates; -1 when refused
	 * @param others  the indexes of those that the player could click on from another place, when they can click on nobody from here; otherwise empty
	 * @param tooFar  whether that is because the nearest of these is too far away
	 */
	public record Choice(ToolResult refused, int trader, List<Integer> others, boolean tooFar) {
		private static Choice nobody(ToolResult refused) {
			return new Choice(refused, -1, List.of(), false);
		}
	}

	private TraderRules() {
	}

	/**
	 * Of those that trade now and that the player can click on, takes the nearest.
	 *
	 * @param traders all that are around
	 * @param reach   how far the player reaches from their eyes, in blocks
	 */
	public static Choice choose(List<Candidate> traders, double reach) {
		List<Integer> near = IntStream.range(0, traders.size()).boxed().sorted(Comparator.comparing(i -> traders.get(i).distance())).toList();
		List<Integer> fit = near.stream().filter(i -> traders.get(i).unfit() == null).toList();
		if (near.isEmpty()) return Choice.nobody(SeenMob.none("villager"));
		if (fit.isEmpty()) return Choice.nobody(none(traders, traders.get(near.getFirst())));
		Candidate next = traders.get(fit.getFirst());
		return fit.stream().filter(i -> traders.get(i).mob().inSight()).findFirst().map(i -> new Choice(null, i, List.of(), false))
			.orElseGet(() -> new Choice(next.outOfReach(reach), -1, fit, next.mob().isTooFar()));
	}

	private static ToolResult none(List<Candidate> traders, Candidate nearest) {
		List<Unfit> reasons = traders.stream().map(Candidate::unfit).toList();
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "no villager near you trades now (" + Unsuited.counted(reasons) + "); the nearest is at "
			+ nearest.mob().pos(), Unsuited.hint(reasons));
	}
}
