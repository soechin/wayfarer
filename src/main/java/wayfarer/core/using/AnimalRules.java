package wayfarer.core.using;

import wayfarer.core.observe.SeenMob;
import wayfarer.core.observe.Unsuited;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Which of several animals of a kind, or of the piglins, an item is used on, or which pet is told something, and what to say when it is none of them. */
public final class AnimalRules {
	/** Why an item is not used on an animal now, or why a pet is not told something. */
	public enum Unfit implements Unsuited.Reason {
		YOUNG("too young", null),
		SHEARED("sheared already", "the wool comes back when a sheep eats grass"),
		ON_A_LEAD("on a lead", "a click would only take the lead off"),
		/** Only armadillos do that. Vanilla: undead mobs scare them, and players who sprint or ride ({@code Armadillo.isScaredBy}). */
		ROLLED_UP("rolled up", "it unrolls some seconds after no undead mob and no sprinting or riding player is near"),
		/** Vanilla: 600 game ticks after it was fed, or 6000 after it had young ({@code Animal.setInLove} and {@code finalizeSpawnChildFromBreeding}). */
		NOT_HUNGRY("not hungry", "an animal eats again within 5 minutes after it was fed or had young"),
		UNMOVED("no reaction", "the server may not allow it here"),
		/** Only those that can be tamed have this one and the next. The owner does not matter: what tames an animal does nothing to one that is tamed. */
		TAMED("tamed already", null),
		/** Vanilla: a wolf stays angry for up to 39 seconds after it has given up whom it attacks ({@code Wolf.PERSISTENT_ANGER_TIME}). */
		ANGRY("angry", "a wolf is calm again at most 39 seconds after it has given up whom it attacks: call use again then", true),
		/** Only piglins have this one and the next ones. */
		BRUTE("a piglin_brute", "a piglin_brute never barters, and attacks everybody"),
		/** Vanilla: it stays angry for 600 ticks ({@code PiglinAi.ANGER_DURATION}). */
		ATTACKING("attacking somebody", "a piglin that a player has made angry is calm again after 30 seconds: call barter again then", true),
		/** Vanilla: for 119 ticks ({@code PiglinAi.ADMIRE_DURATION}). */
		BUSY("busy with other gold", "a piglin looks at gold for 6 seconds: call barter again after that", true),
		/** Only pets have this one and the next ones. */
		WILD("not tame", "use tames a wolf with bone, a cat with cod or salmon, and a parrot with seeds"),
		NOT_YOURS("somebody else's", null),
		NOT_HURT("not hurt", "a pet is healed only when it is hurt, and get_surroundings tells its health then"),
		OBEYS("doing so already", null),
		/** Vanilla: {@code SitWhenOrderedToGoal.canUse}, and for a parrot {@code Parrot.mobInteract}. */
		NOT_ON_GROUND("not on dry ground", "a pet does so only on dry ground: call order_pet again when it is there", true);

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

	/** What the player wants an animal for, in the words of the replies. */
	public interface Wish {
		/** What it has to be, such as {@code cow}. */
		String kind();

		/** Such as {@code to use wheat on}. */
		String purpose();

		/** Whether a grown one is taken before a young one that is nearer. */
		boolean grownFirst();

		/** What to say when it is none of those around. There is at least one. */
		ToolResult none(List<Candidate> animals);
	}

	/** To use an item on it. Design choice: a young one that is fed only grows faster, and nothing is bred. Cost: a grown one is taken even if it does not eat now. */
	private record Use(String item, String kind) implements Wish {
		@Override
		public String purpose() {
			return "to use " + item + " on";
		}

		@Override
		public boolean grownFirst() {
			return true;
		}

		@Override
		public ToolResult none(List<Candidate> animals) {
			return nobody(item + " does nothing now to the " + kind + " near you", animals);
		}
	}

	/**
	 * An animal of the kind that was asked for.
	 *
	 * @param young whether it is not grown up
	 * @param unfit why the item is not used on it now, or null
	 */
	public record Candidate(SeenMob mob, boolean young, Unfit unfit) {
		double distance() {
			return mob.distance();
		}
	}

	/**
	 * What to click on.
	 *
	 * @param refused the reply when it is no animal, otherwise null
	 * @param animal  the index of the animal among the candidates; -1 when refused
	 * @param others  the indexes of those that the player could click on from another place, when they can click on none from here; otherwise empty
	 * @param tooFar  whether that is because the first of these is too far away
	 */
	public record Choice(ToolResult refused, int animal, List<Integer> others, boolean tooFar) {
	}

	private AnimalRules() {
	}

	/** To use an item on an animal of the kind. */
	public static Wish toUse(String item, String kind) {
		return new Use(item, kind);
	}

	/**
	 * Of those that nothing speaks against and that the player can click on, takes the nearest, or the nearest grown one before any young one.
	 *
	 * @param animals all of the kind that are around
	 * @param reach   how far the player reaches from their eyes, in blocks
	 */
	public static Choice choose(Wish wish, List<Candidate> animals, double reach) {
		Comparator<Candidate> last = Comparator.comparing(animal -> isLast(wish, animal));
		List<Integer> fit = IntStream.range(0, animals.size()).filter(i -> animals.get(i).unfit() == null).boxed()
			.sorted(Comparator.comparing(animals::get, last.thenComparing(Candidate::distance))).toList();
		if (fit.isEmpty()) return new Choice(animals.isEmpty() ? SeenMob.none(wish.kind()) : wish.none(animals), -1, List.of(), false);
		return fit.stream().filter(i -> animals.get(i).mob().inSight()).findFirst().map(i -> new Choice(null, i, List.of(), false))
			.orElseGet(() -> outOfReach(wish, animals, fit, reach));
	}

	private static boolean isLast(Wish wish, Candidate animal) {
		return wish.grownFirst() && animal.young();
	}

	/** Nobody goes to a young one when there is a grown one that comes first. */
	private static Choice outOfReach(Wish wish, List<Candidate> animals, List<Integer> fit, double reach) {
		Candidate next = animals.get(fit.getFirst());
		return new Choice(next.mob().outOfReach(wish.kind(), wish.purpose(), reach), -1,
			fit.stream().filter(i -> isLast(wish, animals.get(i)) == isLast(wish, next)).toList(), next.mob().isTooFar());
	}

	/**
	 * What to say when one that runs away from the player is so far away that it does not notice what they have in hand.
	 *
	 * @param near how many blocks away from it they may stand at most
	 */
	public static ToolResult shy(String item, String kind, SeenMob next, int near) {
		return next.tooFar(kind, toUse(item, kind).purpose(), "a wild one runs away from you, and comes to you when you stand still at most " + near
			+ " blocks away with " + item + " in hand");
	}

	/** What to say when such a one has noticed it, but has not come so near that the player could click on it. */
	public static ToolResult nobodyComes(String item, String kind, int seconds) {
		return ToolResult.error(ErrorCode.NOT_USED, "no " + kind + " came near enough in " + seconds + " seconds, although you stood still with " + item
			+ " in hand", "call use again, or go to another one with goto first");
	}

	/**
	 * What to say when nothing came of it with as many as are tried, but there is another one. The hint makes that one the nearest.
	 *
	 * @param next the position of its feet, such as {@code 1,2,3}
	 */
	public static ToolResult triedEnough(String item, String kind, int tried, String next) {
		return ToolResult.error(ErrorCode.NOT_USED, "nothing came of using " + item + " on " + tried + " " + kind + " near you",
			"go next to the one at " + next + " with goto, then call use again");
	}

	/**
	 * What to say when it is none of those around, so that no other one near is worth going to.
	 *
	 * @param what the first words, such as {@code wheat does nothing now to the cow near you}
	 */
	static ToolResult nobody(String what, List<Candidate> animals) {
		List<Unfit> reasons = animals.stream().map(Candidate::unfit).toList();
		Candidate nearest = animals.stream().min(Comparator.comparing(Candidate::distance)).orElseThrow();
		return ToolResult.error(ErrorCode.NOT_ALLOWED, what + " (" + Unsuited.counted(reasons) + "); the nearest is at " + nearest.mob().pos(), Unsuited.hint(reasons));
	}
}
