package wayfarer.core.building;

import wayfarer.core.mining.Lode;
import wayfarer.core.observe.AreaList;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.NaturalBlocks;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** What comes of digging a block, so that the player stops before the inventory has no room for it. */
public final class DugItems {
	/** Vanilla (loot tables of the blocks): those of the ground and the rock that drop something else than themselves, or sometimes. */
	private static final Set<String> VARY = Set.of("gravel", "clay", "snow", "snow_block", "powder_snow", "sculk_vein", "glowstone", "amethyst_cluster");

	/**
	 * Vanilla (loot tables of the blocks): of those that players build with, the ones that drop something else than themselves, or more than one item. What is
	 * seldom built with is left out, such as living coral. Cost: with a full inventory, what such a block drops can be left lying.
	 */
	private static final Set<String> OTHERS = Set.of("bookshelf", "composter", "dirt_path", "farmland", "gilded_blackstone", "nether_gold_ore", "sea_lantern");
	/** The same for those that drop nothing, and the light in a portal, which goes with its frame. */
	private static final Set<String> NOTHING = Set.of("cake", "glass", "glass_pane", "nether_portal");
	private static final String STAINED = "_stained_";
	/**
	 * Derived: an item that lies there vanishes after 6,000 ticks (vanilla {@code ItemEntity.LIFETIME}). Picked up when it has lain there for as long as one
	 * call takes, it still has 3,200 left, which is 160 seconds for the time between two calls and for the way to it. So work that one call finishes is not
	 * held up. Cost: in longer work the player goes around the whole place about once in each further call.
	 */
	static final int SAVED_AFTER = WorkProgress.MAX_TICKS;

	private DugItems() {
	}

	/**
	 * The id of the item that the block with this id drops without silk touch, or none for one that drops now this and now that, or several, such as leaves,
	 * grass and gravel.
	 */
	public static Optional<String> of(String id) {
		Lode lode = Lode.of(id);
		if (lode != null) return Optional.of(lode.drop());
		boolean always = (NaturalBlocks.GROUND.contains(id) || NaturalBlocks.STONE.contains(id)) && !VARY.contains(id);
		return always ? Optional.of(FloorBlocks.like(id)) : Optional.empty();
	}

	/**
	 * The same for a block that somebody may have placed.
	 *
	 * @param item id of the item that places it
	 */
	public static Optional<String> of(String id, String item) {
		if (NaturalBlocks.ALL.contains(id)) return of(id);
		return OTHERS.contains(id) || item.equals(AreaList.AIR) ? Optional.empty() : Optional.of(item);
	}

	/** Whether a block drops nothing, whatever tool breaks it. Cost: one with silk touch gets glass, for which there may be no room then. */
	public static boolean isLost(String id) {
		return NOTHING.contains(id) || id.contains(STAINED);
	}

	/** Whether to pick up an item before anything else is done, because it has lain there for so many ticks. */
	public static boolean vanishesSoon(int age) {
		return age >= SAVED_AFTER;
	}

	/** How many of its item a block drops that stands like this. Vanilla: two slabs in one place are a double one, and there can be up to 4 candles or sea pickles. */
	public static int count(Map<String, String> state) {
		if ("double".equals(state.get("type"))) return 2;
		return Integer.parseInt(state.getOrDefault("candles", state.getOrDefault("pickles", "1")));
	}
}
