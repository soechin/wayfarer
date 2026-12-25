package wayfarer.client.tools;

import net.minecraft.world.entity.player.Player;

/** What the AI reads in the same words about every block that changes an item: an enchanting table, an anvil, a grindstone and a smithing table. */
final class BenchText {
	/** Derived: vanilla's reach from the eyes, 4.5 blocks, rounded down, because the AI counts whole blocks. Cost: some places in reach are farther away. */
	private static final int REACH = (int) Player.DEFAULT_BLOCK_INTERACTION_RANGE;

	/** What goes in. */
	static final String INVENTORY = "It uses what is in your inventory. To use what you wear, or a shield in the off hand, take it off with equip first. ";
	/** For {@code apply}. */
	static final String PREVIEW = "Call it without apply first: it answers done=false and tells what would come out, and nothing is spent. When that is "
		+ "what you want, call it with the same arguments and apply=true. ";
	/** After the sentence that says which one of several it changes, and how the reply shows that. */
	static final String ANOTHER = "When you want another one, first put the others of its kind into a chest. ";
	/** The last one. Once it is done, there is often nothing left to do, and the call without {@code apply} answers with an error. */
	static final String STOPPED = "When an error says that it may be done already, call it again without apply. When that still tells the number in the "
		+ "error, call it with apply=true again. Another number, or an error about the item or what it takes, means that it is done.";
	/** For the argument {@code apply}. */
	static final String APPLY = "true to do it; leave it out to only see what would come out";

	private BenchText() {
	}

	/** Where to stand. */
	static String reach(String block) {
		return "Stand within reach of the " + block + ": at most " + REACH + " blocks away and in sight of it. Call goto first when you are farther "
			+ "away. When there is none, place one with place_block. ";
	}
}
