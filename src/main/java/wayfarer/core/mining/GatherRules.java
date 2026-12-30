package wayfarer.core.mining;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.NaturalBlocks;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What {@code mine} digs a {@link Tunnel} for when the AI names no place but a kind of block: what the ground and the rock are made of. What has something
 * beside it that may be built stays. Cost: what players build of these kinds alone, such as a wall of sandstone, counts as natural.
 */
public final class GatherRules {
	/**
	 * Design choice: how many blocks from where they are the player goes to begin a tunnel, and how many stairs they dig down to it, so that it is near what
	 * the AI has planned around that place. Derived: that far takes 4 seconds to walk (4.63 ticks for a block), a tenth of the time for one call. Cost: for
	 * what is farther away the AI goes first.
	 */
	public static final int NEAR = 16;
	/** Vanilla (loot tables of the blocks): these drop nothing without silk touch, and with it themselves. */
	private static final Set<String> WITH_SILK_TOUCH = Set.of("packed_ice", "blue_ice", "brittle_ice", "sculk");
	/** The same for what lies or grows on others. No tunnel is dug for it. Powder snow never drops anything. */
	private static final Set<String> DROP_NOTHING = Set.of("powder_snow", "sculk_vein", "small_amethyst_bud", "medium_amethyst_bud", "large_amethyst_bud");
	private static final Set<String> KINDS = Stream.of(NaturalBlocks.GROUND, NaturalBlocks.STONE).flatMap(Set::stream)
		.filter(id -> !DROP_NOTHING.contains(id)).collect(Collectors.toUnmodifiableSet());

	private GatherRules() {
	}

	/**
	 * Why the kind of block with this id is not gathered, or null if it is.
	 *
	 * @param silkTouch whether the player digs it with a tool that has silk touch
	 */
	public static ToolResult refusal(String id, boolean silkTouch) {
		if (WITH_SILK_TOUCH.contains(id) && !silkTouch) {
			return refused(id + " drops nothing without silk touch", "when you carry a tool with silk_touch, call mine with block=" + id + " and enchantment=silk_touch");
		}
		if (KINDS.contains(id)) return null;
		if (Lode.of(id) != null) {
			return refused("mine takes " + id + " as a whole vein or tree, and needs the place of one block of it",
				"call find_blocks with blocks=" + id + ", then call mine with the x, y and z of one of them and count");
		}
		Optional<String> from = KINDS.stream().filter(kind -> FloorBlocks.like(kind).equals(id)).findFirst();
		return refused("without x, y and z, mine takes only what the ground and the rock are made of and what drops something, such as stone, dirt, sand, gravel and clay, not "
			+ id, from.map(kind -> "call mine with block=" + kind + ", which drops " + id).orElse("call break_block for each block of it"));
	}

	/**
	 * The ids of the blocks to take for the one with this id: all that drop the same, such as grass_block for dirt. Otherwise the player would dig the dirt
	 * away under the grass and not get at what has dropped there.
	 */
	public static Set<String> alike(String id) {
		return KINDS.stream().filter(kind -> FloorBlocks.like(kind).equals(FloorBlocks.like(id))).collect(Collectors.toUnmodifiableSet());
	}

	private static ToolResult refused(String reason, String hint) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, reason, hint);
	}
}
