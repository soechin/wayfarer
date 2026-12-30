package wayfarer.core.farming;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The crops that {@code farm} looks after, by their ids (without {@code minecraft:}): each grows in one block until it is ripe, drops what it gives when it
 * is broken, and is planted again from what it has dropped. Vanilla: {@code loot_table/blocks}, and {@code supports_crops} and
 * {@code supports_nether_wart} in {@code tags/block}. Others do not go by the same rule: a ripe torchflower or pitcher plant drops no seeds, berries are
 * picked from a bush that stays, melons and pumpkins grow beside their stem, and sugar cane grows upward.
 */
public enum Crop {
	WHEAT("wheat", "wheat_seeds", "wheat", true),
	CARROTS("carrots", "carrot", "carrot", true),
	POTATOES("potatoes", "potato", "potato", true),
	BEETROOTS("beetroots", "beetroot_seeds", "beetroot", true),
	NETHER_WART("nether_wart", "nether_wart", "nether_wart", false);

	/** The ids of all that is planted, for texts. */
	public static final String SEEDS = Stream.of(values()).map(Crop::seed).collect(Collectors.joining(", "));
	/** What a hoe makes of the ground, on which all crops grow but nether wart. */
	static final String FARMLAND = "farmland";
	static final String SOUL_SAND = "soul_sand";
	/** Potatoes drop one now and then. */
	private static final String POISONOUS_POTATO = "poisonous_potato";

	private final String block;
	private final String seed;
	private final String product;
	private final boolean onFarmland;

	Crop(String block, String seed, String product, boolean onFarmland) {
		this.block = block;
		this.seed = seed;
		this.product = product;
		this.onFarmland = onFarmland;
	}

	/** The one that is this block, or null if none is. */
	public static Crop ofBlock(String id) {
		return Stream.of(values()).filter(crop -> crop.block.equals(id)).findFirst().orElse(null);
	}

	/** The one that is planted with this item, or null if none is. */
	static Crop ofSeed(String id) {
		return Stream.of(values()).filter(crop -> crop.seed.equals(id)).findFirst().orElse(null);
	}

	/** Whether one of them drops the item, so that it is picked up in a field. */
	public static boolean gives(String item) {
		return item.equals(POISONOUS_POTATO) || Stream.of(values()).anyMatch(crop -> crop.drops().contains(item));
	}

	/** The id of the block. */
	public String block() {
		return block;
	}

	/** The id of the item to plant. */
	public String seed() {
		return seed;
	}

	/** The ids of what a ripe one drops as a rule. */
	public List<String> drops() {
		return Stream.of(product, seed).distinct().toList();
	}

	/** The id of the block that it grows on. */
	String soil() {
		return onFarmland ? FARMLAND : SOUL_SAND;
	}

	/** Whether that is made of other ground with a hoe. Such crops need light as well (vanilla: {@code CropBlock.canSurvive}). */
	boolean isTilled() {
		return onFarmland;
	}
}
