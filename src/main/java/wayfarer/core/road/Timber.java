package wayfarer.core.road;

import java.util.Set;

/**
 * What there is to know of logs that are connected, to tell trees from what is built of their logs. Leaves grow on trees, but also against the wall of a house
 * beside one, and the logs of such a tree can hang together with those of the house. What a house has and a tree has not is something else that it is built of, such as its
 * floor, its door or its roof.
 *
 * <p>Design choice: as soon as anything like that touches one of the logs, all of them stay, because nothing tells where the tree ends and the house begins.
 * Cost: a tree stays that touches a fence. What is built of nothing but the same logs goes with a tree that touches it.
 *
 * @param leaves whether leaves have grown on one of the logs
 * @param built  what touches one of them and {@link #mayBeBuilt}, such as {@code oak_planks at 1,2,3}, or null
 */
public record Timber(boolean leaves, String built) {
	/** How the reason ends why logs stay. */
	public static final String MAY_BE_BUILDING = ", so it may be a part of a building";
	/**
	 * What grows on a trunk or around it although it is none of the {@link NaturalBlocks}. Vanilla: the first three are placed by {@code BeehiveDecorator},
	 * {@code CocoaDecorator} and {@code CreakingHeartDecorator}, and what the others of these place on logs is natural. Lily pads float around the trees of a swamp.
	 */
	private static final Set<String> GROWS_THERE = Set.of("bee_nest", "cocoa", "creaking_heart", "lily_pad");

	/**
	 * Whether a block can be a part of a building.
	 *
	 * @param id    its id without {@code minecraft:}
	 * @param solid whether anybody bumps into it. What nobody does is no part of a wall, a floor or a roof, such as a torch
	 */
	public static boolean mayBeBuilt(String id, boolean solid) {
		return solid && !NaturalBlocks.ALL.contains(id) && !GROWS_THERE.contains(id);
	}

	/**
	 * Why the logs may be a part of a building, or null if they are of trees.
	 *
	 * @param log how to call the one of them that it is about, such as {@code it}
	 */
	public String doubt(String log) {
		if (!leaves) return "no leaves grow on " + log + MAY_BE_BUILDING;
		return built == null ? null : built + " touches " + log + " or a log connected with it" + MAY_BE_BUILDING;
	}
}
