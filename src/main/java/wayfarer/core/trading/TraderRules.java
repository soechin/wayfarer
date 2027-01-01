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
	/** The name of a trader who has no profession. Vanilla: the id of the kind of mob. */
	private static final String WANDERING_TRADER = "wandering_trader";
	private static final String VILLAGER = "villager";

	/** Why one of them does not trade now. Vanilla ({@code Villager.mobInteract}, {@code WanderingTrader.mobInteract}). */
	public enum Unfit implements Unsuited.Reason {
		YOUNG("too young", null),
		NITWIT("nitwit", "a nitwit never trades"),
		/**
		 * Vanilla: every 20 to 39 ticks it looks for such a block up to 48 blocks away ({@code AcquirePoi.create}). It does not walk there at night and while the
		 * others meet at the bell ({@code GoToPotentialJobSite.checkExtraStartConditions}), and has the profession 2 blocks away from it ({@code
		 * AssignProfessionFromJobSite}).
		 */
		JOBLESS("without a profession", "a villager without a profession takes one from a block for it that nobody uses, such as a composter or a lectern: when there is "
			+ "none near it, place one; by day it notices the block within 2 seconds, walks there and has the profession then, so call trade again when get_surroundings "
			+ "lists it with one, such as villager[librarian]", true),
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

		/** Whether the AI means them, or whether they can still become whom it means: a villager without a profession can get any. */
		private boolean isMeantBy(String asked) {
			return asked == null || name.equals(asked) || unfit == Unfit.JOBLESS && !asked.equals(WANDERING_TRADER);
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

	/** What to say when the AI asks for a trader that there is none of in the game. */
	public static ToolResult unknown(String asked) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no trader " + asked, "give trader: the profession that get_surroundings has in brackets, such as "
			+ "librarian for villager[librarian], or " + WANDERING_TRADER);
	}

	/**
	 * Of those that the AI means, that trade now and that the player can click on, takes the nearest.
	 *
	 * @param asked   the profession of the villager, or {@link #WANDERING_TRADER}; null for anybody
	 * @param traders all that are around
	 * @param reach   how far the player reaches from their eyes, in blocks
	 */
	public static Choice choose(String asked, List<Candidate> traders, double reach) {
		List<Integer> near = IntStream.range(0, traders.size()).filter(i -> traders.get(i).isMeantBy(asked)).boxed()
			.sorted(Comparator.comparing(i -> traders.get(i).distance())).toList();
		List<Integer> fit = near.stream().filter(i -> traders.get(i).unfit() == null).toList();
		if (near.isEmpty()) return Choice.nobody(SeenMob.none(asked == null ? VILLAGER : asked, WANDERING_TRADER.equals(asked) ? asked : VILLAGER));
		if (fit.isEmpty()) return Choice.nobody(none(asked == null ? VILLAGER : asked, near.stream().map(traders::get).toList()));
		Candidate next = traders.get(fit.getFirst());
		return fit.stream().filter(i -> traders.get(i).mob().inSight()).findFirst().map(i -> new Choice(null, i, List.of(), false))
			.orElseGet(() -> new Choice(next.outOfReach(reach), -1, fit, next.mob().isTooFar()));
	}

	/** @param near those that the AI means, the nearest first */
	private static ToolResult none(String asked, List<Candidate> near) {
		List<Unfit> reasons = near.stream().map(Candidate::unfit).toList();
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "no " + asked + " near you trades now (" + Unsuited.counted(reasons) + "); the nearest is at "
			+ near.getFirst().mob().pos(), Unsuited.hint(reasons));
	}
}
