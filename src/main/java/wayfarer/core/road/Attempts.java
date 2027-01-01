package wayfarer.core.road;

import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Remembers what went wrong with the blocks to dig or to place, so that each is tried from other places, but not for ever. */
public final class Attempts {
	/**
	 * Design choice: whether a block may be dug or placed depends on where the player stands, such as when gravel would fall on them, so another
	 * place can help. Cost: one that fails from three places is left, although a fourth could do.
	 */
	static final int MAX_PLACES = 3;

	/** From where each block was tried in vain. */
	private final Map<Pos, Set<Pos>> tried = new HashMap<>();
	private final Map<Pos, String> reasons = new HashMap<>();
	private final Set<Pos> givenUp = new HashSet<>();
	/** Those that no way was found to. */
	private final Set<Pos> farOff = new HashSet<>();

	/** Takes note that it did not work from {@code place}. */
	public void failed(Pos block, Pos place, String why) {
		Set<Pos> places = tried.computeIfAbsent(block, _ -> new HashSet<>());
		places.add(place);
		reasons.put(block, why);
		if (places.size() == MAX_PLACES) givenUp.add(block);
	}

	/** Leaves the block, because it works from nowhere. */
	public void giveUp(Pos block, String why) {
		givenUp.add(block);
		reasons.put(block, why);
	}

	/** Takes note that there is no way to the block. It stays open, because the player can come by on the way to another one. */
	public void noWay(Pos block, String why) {
		farOff.add(block);
		reasons.put(block, why);
	}

	/** Leaves the block, because there is nowhere left to try it from. When something went wrong with it before, that stays the reason, because it says more. */
	public void nowhereLeft(Pos block, String why) {
		givenUp.add(block);
		reasons.putIfAbsent(block, why);
	}

	/** Whether the block may still be tried from somewhere. */
	public boolean isOpen(Pos block) {
		return !givenUp.contains(block);
	}

	/** Whether to look for a way to the block. */
	public boolean mayApproach(Pos block) {
		return isOpen(block) && !farOff.contains(block);
	}

	/** Whether the block may be tried from {@code place}. */
	public boolean mayTry(Pos block, Pos place) {
		return isOpen(block) && !tried.getOrDefault(block, Set.of()).contains(place);
	}

	/** What went wrong with it last, or null if nothing did. */
	public String why(Pos block) {
		return reasons.get(block);
	}
}
