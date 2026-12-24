package wayfarer.core.brewing;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * What a brewing stand makes of which bottle. The server does not send it: the client only knows which items go into a brewing stand at all
 * ({@code RecipePropertySet.BREWING_INPUTS}, {@code BREWING_REAGENTS}), and learns no recipe by brewing ({@code BrewingRecipe.isSpecial}).
 */
public final class Brews {
	/**
	 * One recipe.
	 *
	 * @param from the bottle that goes in, such as {@code potion[water]}
	 * @param to   what it becomes
	 */
	public record Brew(String ingredient, String from, String to) {
	}

	/**
	 * Vanilla: {@code data/minecraft/recipe/brewing/*.json} in the jar. For each ingredient, which kind of potion becomes which other one. The
	 * same holds for a {@code potion}, a {@code splash_potion} and a {@code lingering_potion}.
	 */
	private static final Map<String, Map<String, String>> KINDS = Map.ofEntries(
		Map.entry("nether_wart", Map.of("water", "awkward")),
		Map.entry("blaze_powder", Map.of("water", "mundane", "awkward", "strength")),
		Map.entry("breeze_rod", Map.of("water", "mundane", "awkward", "wind_charged")),
		Map.entry("cobweb", Map.of("water", "mundane", "awkward", "weaving")),
		Map.entry("ghast_tear", Map.of("water", "mundane", "awkward", "regeneration")),
		Map.entry("glistering_melon_slice", Map.of("water", "mundane", "awkward", "healing")),
		Map.entry("golden_carrot", Map.of("awkward", "night_vision")),
		Map.entry("ice_ball", Map.of("water", "mundane", "awkward", "freezing")),
		Map.entry("magma_cream", Map.of("water", "mundane", "awkward", "fire_resistance")),
		Map.entry("phantom_membrane", Map.of("awkward", "slow_falling")),
		Map.entry("pufferfish", Map.of("awkward", "water_breathing")),
		Map.entry("rabbit_foot", Map.of("water", "mundane", "awkward", "leaping")),
		Map.entry("slime_block", Map.of("water", "mundane", "awkward", "oozing")),
		Map.entry("spider_eye", Map.of("water", "mundane", "awkward", "poison")),
		Map.entry("stone", Map.of("water", "mundane", "awkward", "infested")),
		Map.entry("sugar", Map.of("water", "mundane", "awkward", "swiftness")),
		Map.entry("turtle_helmet", Map.of("awkward", "turtle_master")),
		Map.entry("redstone", Map.ofEntries(
			Map.entry("water", "mundane"),
			Map.entry("fire_resistance", "long_fire_resistance"),
			Map.entry("freezing", "long_freezing"),
			Map.entry("invisibility", "long_invisibility"),
			Map.entry("leaping", "long_leaping"),
			Map.entry("night_vision", "long_night_vision"),
			Map.entry("poison", "long_poison"),
			Map.entry("regeneration", "long_regeneration"),
			Map.entry("slow_falling", "long_slow_falling"),
			Map.entry("slowness", "long_slowness"),
			Map.entry("strength", "long_strength"),
			Map.entry("swiftness", "long_swiftness"),
			Map.entry("turtle_master", "long_turtle_master"),
			Map.entry("water_breathing", "long_water_breathing"),
			Map.entry("weakness", "long_weakness"))),
		Map.entry("glowstone_dust", Map.ofEntries(
			Map.entry("water", "thick"),
			Map.entry("harming", "strong_harming"),
			Map.entry("healing", "strong_healing"),
			Map.entry("leaping", "strong_leaping"),
			Map.entry("poison", "strong_poison"),
			Map.entry("regeneration", "strong_regeneration"),
			Map.entry("slowness", "strong_slowness"),
			Map.entry("strength", "strong_strength"),
			Map.entry("swiftness", "strong_swiftness"),
			Map.entry("turtle_master", "strong_turtle_master"))),
		Map.entry("fermented_spider_eye", Map.ofEntries(
			Map.entry("water", "weakness"),
			Map.entry("healing", "harming"),
			Map.entry("strong_healing", "strong_harming"),
			Map.entry("poison", "harming"),
			Map.entry("long_poison", "harming"),
			Map.entry("strong_poison", "strong_harming"),
			Map.entry("leaping", "slowness"),
			Map.entry("long_leaping", "long_slowness"),
			Map.entry("swiftness", "slowness"),
			Map.entry("long_swiftness", "long_slowness"),
			Map.entry("night_vision", "invisibility"),
			Map.entry("long_night_vision", "long_invisibility"))));

	/** Every recipe of vanilla, also the two that make another bottle of any kind of potion. */
	public static final List<Brew> ALL = all();

	private Brews() {
	}

	private static List<Brew> all() {
		List<Brew> all = new ArrayList<>();
		Set<String> kinds = new TreeSet<>();
		KINDS.forEach((ingredient, changes) -> changes.forEach((from, to) -> {
			for (String bottle : List.of("potion", "splash_potion", "lingering_potion")) {
				all.add(new Brew(ingredient, name(bottle, from), name(bottle, to)));
			}
			kinds.addAll(List.of(from, to));
		}));
		for (String kind : kinds) {
			all.add(new Brew("gunpowder", name("potion", kind), name("splash_potion", kind)));
			all.add(new Brew("dragon_breath", name("splash_potion", kind), name("lingering_potion", kind)));
		}
		return List.copyOf(all);
	}

	private static String name(String bottle, String kind) {
		return bottle + "[" + kind + "]";
	}

	/** Which bottle a name such as {@code potion[water]} is about: {@code potion}. */
	static String bottle(String name) {
		return name.replaceFirst("\\[.*", "");
	}

	/** Whether the AI means this bottle, by the whole name or without which potion it is. */
	static boolean means(String asked, String name) {
		return name.equals(asked) || bottle(name).equals(asked);
	}

	/** What there is to make with the ingredient. */
	static List<Brew> with(String ingredient) {
		return ALL.stream().filter(brew -> brew.ingredient.equals(ingredient)).toList();
	}

	/** What a bottle is after brewing with the ingredient; the same as before if that does not change it. */
	static String after(String name, String ingredient) {
		return with(ingredient).stream().filter(brew -> brew.from.equals(name)).map(Brew::to).findFirst().orElse(name);
	}
}
