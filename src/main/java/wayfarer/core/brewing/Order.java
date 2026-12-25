package wayfarer.core.brewing;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What the AI wants to put into a brewing stand.
 *
 * @param ingredient the id of what to brew with, or null to put in nothing
 * @param bottles    which bottles to put in, such as {@code potion[water]}, or {@code potion} when the player carries only one kind that the
 *                   ingredient changes; null without an ingredient
 */
public record Order(String ingredient, String bottles) {
	/** What a brewing stand burns. Vanilla: the only item with {@code DataComponents.BREWING_FUEL}. */
	public static final String FUEL = "blaze_powder";

	/**
	 * What the player has once everything but the fuel is out of the brewing stand, without what is renamed.
	 *
	 * @param carried     the names of all potions that they carry already
	 * @param inside      the names of all potions that are still in the brewing stand
	 * @param ingredients how many of the ingredient, from both
	 * @param powder      how much blaze powder, from both
	 */
	public record Supplies(List<String> carried, List<String> inside, int ingredients, int powder) {
		private List<String> bottles() {
			return Stream.concat(carried.stream(), inside.stream()).toList();
		}

		/** Where these potions are, for an error, which leaves them all where they are; empty when there are none. */
		private String where(Predicate<String> which) {
			String carry = Stand.counted(carried.stream().filter(which).toList());
			String hold = Stand.counted(inside.stream().filter(which).toList());
			return Stream.of(carry == null ? null : "you carry " + carry, hold == null ? null : "the brewing_stand still holds " + hold)
				.filter(Objects::nonNull).collect(Collectors.joining("; "));
		}
	}

	/**
	 * What to do with a brewing stand.
	 *
	 * @param refused why nothing can be done, or null
	 * @param bottle  the name of the bottles to put in, or null for none
	 * @param count   how many of them
	 * @param powder  how much blaze powder to put in
	 */
	public record Load(ToolResult refused, String bottle, int count, int powder) {
		/** What is put in to burn, as {@link Stand#counted} has it, or null for nothing. It is used up at once, so the brewing stand does not show it. */
		public String fuel() {
			return powder == 0 ? null : FUEL + ":" + powder;
		}
	}

	/** Why no brewing stand does it, whatever the player carries, or null. */
	public ToolResult impossible() {
		if (ingredient == null) return null;
		if (Brews.with(ingredient).isEmpty()) {
			return ToolResult.error(ErrorCode.NO_RECIPE, "nothing is brewed with " + ingredient,
				"name another ingredient, such as nether_wart, which makes potion[awkward] of potion[water]");
		}
		return Brews.with(ingredient).stream().anyMatch(brew -> Brews.means(bottles, brew.from())) ? null : unchanged(bottles);
	}

	/** What to do with a brewing stand in which this is, if it can do it at all. */
	public Load load(Stand stand, Supplies supplies) {
		if (ingredient == null) return new Load(null, null, 0, 0);
		if (stand.brews()) {
			return refuse(ErrorCode.NOT_ALLOWED, "the brewing_stand is still brewing " + stand.made(), "use another brewing_stand, or call brew again when a reply has ended with brew_done");
		}
		List<String> asked = supplies.bottles().stream().filter(name -> Brews.means(bottles, name)).toList();
		if (asked.isEmpty()) {
			String others = supplies.where(_ -> true);
			return refuse(ErrorCode.NO_ITEM, "you carry no " + bottles + (others.isEmpty() ? "" : "; " + others),
				"name bottles that you carry, or get some first; to get potion[water], call use with glass_bottle on water");
		}
		List<String> kinds = asked.stream().distinct().filter(name -> !Brews.after(name, ingredient).equals(name)).toList();
		if (kinds.isEmpty()) return new Load(unchanged(String.join(", ", asked.stream().distinct().toList())), null, 0, 0);
		if (kinds.size() > 1) {
			return refuse(ErrorCode.INVALID_ARGUMENT, ingredient + " changes several kinds of " + bottles + ": " + supplies.where(kinds::contains),
				"give one of these as bottles");
		}
		if (supplies.ingredients == 0) return refuse(ErrorCode.NO_ITEM, "you carry no " + ingredient, "get some first");
		int powder = stand.fuel() == 0 ? 1 : 0;
		boolean same = ingredient.equals(FUEL);
		if (supplies.powder - (same ? 1 : 0) < powder) {
			return refuse(ErrorCode.NO_ITEM, "the brewing_stand has no fuel, and you carry no " + FUEL + (same ? " besides the one to brew with" : ""),
				"craft " + FUEL + " out of a blaze_rod");
		}
		String kind = kinds.getFirst();
		return new Load(null, kind, (int) Math.min(Stand.PLACES, asked.stream().filter(kind::equals).count()), powder);
	}

	/**
	 * What was moved, for an error that comes before the reply, or null if nothing was.
	 *
	 * @param took what came out, as {@link Stand#counted} has it, or null
	 */
	public String unconfirmed(String took, Load load) {
		String put = load.count == 0 ? null : "put in " + load.bottle + ":" + load.count + "," + ingredient + ":1";
		String burn = load.fuel() == null ? null : load.fuel() + " as fuel";
		String moved = Stream.of(took == null ? null : "took out " + took, put, burn).filter(Objects::nonNull).collect(Collectors.joining(" and "));
		return moved.isEmpty() ? null : "before that you " + moved + ", which the server has not confirmed";
	}

	private ToolResult unchanged(String named) {
		return ToolResult.error(ErrorCode.NO_RECIPE, ingredient + " does not change " + named + "; it changes " + changed(), "name bottles that it changes, or another ingredient");
	}

	/** Which bottles the ingredient changes: of the kind of bottle that the AI has named, if it changes any of these. */
	private String changed() {
		List<Brews.Brew> brews = Brews.with(ingredient);
		String first = brews.getFirst().from();
		if (!Brews.bottle(first).equals(Brews.bottle(brews.getFirst().to()))) return "any brewed " + Brews.bottle(first);
		String asked = Brews.bottle(bottles);
		String bottle = brews.stream().anyMatch(brew -> Brews.bottle(brew.from()).equals(asked)) ? asked : "potion";
		return brews.stream().map(Brews.Brew::from).filter(name -> Brews.bottle(name).equals(bottle)).sorted().collect(Collectors.joining(", "));
	}

	private static Load refuse(ErrorCode code, String reason, String hint) {
		return new Load(ToolResult.error(code, reason, hint), null, 0, 0);
	}
}
