package wayfarer.core.eating;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** What of the things to eat and drink that the player carries they may have now, and which effects it gave them. */
public final class EatRules {
	/**
	 * The one harmful effect that is worth it. Vanilla: rotten flesh and raw chicken give it for 600 ticks ({@code Consumables}), each of
	 * which adds 0.005 exhaustion ({@code HungerMobEffect.applyEffectTick}), and 4 of that cost one food point ({@code FoodData.tick}).
	 * Derived: so it costs 600 * 0.005 / 4 = 0.75 food points, and they give 4 and 2.
	 */
	private static final String HUNGER = "hunger";
	private static final String GET_SOME = "get something to eat or drink first";

	/**
	 * A kind of thing to eat or drink.
	 *
	 * @param name      what the AI calls it: the id, and for a potion which one it is as well, such as {@code potion[healing]}
	 * @param anyTime   whether the player can have it when they are not hungry
	 * @param harm      ids of the harmful effects it can give
	 * @param teleports whether it takes the player to another place
	 * @param secret    whether it has effects that the player is not shown
	 */
	public record Food(String id, String name, boolean anyTime, List<String> harm, boolean teleports, boolean secret) {
		/** Why the player should not have it, or null. */
		private String danger() {
			if (secret) return name + " does not show which effect it has, and that can be poison";
			if (teleports) return name + " teleports you to a random place nearby, which can be a dangerous one";
			List<String> bad = harm.stream().filter(effect -> !effect.equals(HUNGER)).toList();
			return bad.isEmpty() ? null : name + " can give you " + String.join(", ", bad);
		}
	}

	/**
	 * What to have.
	 *
	 * @param answer the reply when there is nothing to have, otherwise null
	 * @param food   null with an answer
	 */
	public record Choice(ToolResult answer, Food food) {
	}

	/**
	 * An effect on the player.
	 *
	 * @param level 0 for the weakest, as vanilla counts
	 * @param ticks how long it still lasts
	 */
	public record Effect(String id, int level, int ticks) {
	}

	private EatRules() {
	}

	/**
	 * Finds what the AI has asked for. Of several kinds with the same id, those that are harmful do not count, and the AI must say which of
	 * the others it wants: they do different things, and one that is drunk is gone.
	 *
	 * @param wanted  the id, or the name, of what to have
	 * @param edible  whether something with this id can be eaten or drunk at all
	 * @param carried everything to eat or drink in the inventory
	 * @param hungry  whether the player can eat what is not for any time
	 */
	public static Choice choose(String wanted, boolean edible, List<Food> carried, boolean hungry) {
		List<Food> asked = carried.stream().filter(food -> food.id().equals(wanted) || food.name().equals(wanted)).distinct().toList();
		if (asked.isEmpty()) return new Choice(edible ? missing(wanted, carried) : notFood(wanted, carried), null);
		List<Food> good = good(asked);
		if (good.isEmpty()) {
			return new Choice(ToolResult.error(ErrorCode.NOT_ALLOWED, asked.getFirst().danger(), "eat or drink something else"), null);
		}
		if (good.stream().map(Food::name).distinct().count() > 1) {
			return new Choice(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "you carry several kinds of " + wanted + ": " + names(good),
				"give one of these as item"), null);
		}
		Food food = good.getFirst();
		if (!hungry && !food.anyTime()) {
			return new Choice(ToolResult.error(ErrorCode.NOT_ALLOWED, "you are not hungry, and can eat " + food.name() + " only when you are",
				"go on, and eat when food in get_status is lower"), null);
		}
		return new Choice(null, food);
	}

	private static ToolResult notFood(String wanted, List<Food> carried) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, wanted + " is nothing to eat or drink from the hand" + others(carried),
			good(carried).isEmpty() ? GET_SOME : "name something to eat or drink");
	}

	private static ToolResult missing(String wanted, List<Food> carried) {
		return ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + wanted + others(carried),
			good(carried).isEmpty() ? GET_SOME : "eat something you carry, or get it first");
	}

	/** Tells what else there is, without what is harmful. */
	private static String others(List<Food> carried) {
		List<Food> good = good(carried);
		return good.isEmpty() ? "; you carry nothing good to eat or drink" : "; you carry to eat or drink: " + names(good);
	}

	private static List<Food> good(List<Food> foods) {
		return foods.stream().filter(food -> food.danger() == null).toList();
	}

	private static String names(List<Food> foods) {
		return foods.stream().map(Food::name).distinct().collect(Collectors.joining(", "));
	}

	/**
	 * The effects that the player has now and did not have before, or only weaker or for a shorter time, each with its seconds, such as
	 * {@code absorption:120s,regeneration:5s}; null if there are none.
	 */
	public static String gained(List<Effect> before, List<Effect> now) {
		String gained = now.stream()
			.filter(effect -> before.stream().noneMatch(had -> had.id().equals(effect.id()) && had.level() >= effect.level() && had.ticks() >= effect.ticks()))
			.sorted(Comparator.comparing(Effect::id))
			.map(effect -> effect.id() + ":" + Math.round((double) effect.ticks() / WaitLimits.SECOND) + "s").collect(Collectors.joining(","));
		return gained.isEmpty() ? null : gained;
	}
}
