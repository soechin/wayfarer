package wayfarer.client.tools;

import net.minecraft.world.entity.player.Player;

/** What the AI reads in the same words about every block that changes an item: an enchanting table, an anvil, a grindstone and a smithing table. */
final class BenchText {
	/** Derived: vanilla's reach from the eyes, 4.5 blocks, rounded down, because the AI counts whole blocks. Cost: some places in reach are farther away. */
	private static final int REACH = (int) Player.DEFAULT_BLOCK_INTERACTION_RANGE;

	/** What goes in. */
	static final String INVENTORY = "It uses what is in your inventory; take off with equip what you wear. ";
	/** For {@code apply}. */
	static final String PREVIEW = "Call it without apply first: it answers done=false and tells what would come out, and nothing is spent. When that is "
		+ "what you want, call it with the same arguments and apply=true. ";
	/** After the sentence that says which one of several it changes, and how the reply shows that. */
	static final String ANOTHER = "To change another one, first put this one into a chest.";
	/** For the argument {@code apply}. */
	static final String APPLY = "true to do it; leave it out to only see what would come out";

	private BenchText() {
	}

	/** Where to stand. */
	static String reach(String block) {
		return "Stand at most " + REACH + " blocks away from the " + block + " and in sight of it. ";
	}
}
