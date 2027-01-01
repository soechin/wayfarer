package wayfarer.core.others;

import wayfarer.core.attacking.HuntProgress;
import wayfarer.core.observe.SeenPlayer;
import wayfarer.core.result.Kv;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Mobs that attack other players near: the AI hears of each fight once, and not of each hit. */
public final class Assaults {
	/**
	 * Design choice: as far as the player goes for a mob in one call to attack, which takes them about 7 seconds, see there. Cost: of a fight farther away the AI does
	 * not hear.
	 */
	static final double NEAR = HuntProgress.FARTHEST;

	/**
	 * Design choice: as long after the last hit a fight is over as vanilla counts it ({@code CombatTracker.RESET_COMBAT_STATUS_TIME}). Cost: of a mob that hits the
	 * same player again sooner the AI does not hear once more.
	 */
	private final int over;
	/** When each of those who are in a fight was hit last. */
	private final Map<String, Long> hits = new HashMap<>();

	/** @param over after how many ticks without a hit a fight is over */
	public Assaults(int over) {
		this.over = over;
	}

	/**
	 * Takes note that a mob has hit that player.
	 *
	 * @param distance how far away that is
	 * @return whether a fight begins with it that the AI is to hear of
	 */
	public boolean begins(String name, double distance, long tick) {
		if (distance > NEAR && !hits.containsKey(name)) return false;
		return hits.put(name, tick) == null;
	}

	/** Those who were in a fight that is over by now. */
	public List<String> over(long tick) {
		List<String> safe = hits.entrySet().stream().filter(hit -> tick - hit.getValue() >= over).map(Map.Entry::getKey).sorted().toList();
		safe.forEach(hits::remove);
		return safe;
	}

	/** Takes note that the fight of that player is over in another way. */
	public void ends(String name) {
		hits.remove(name);
	}

	/**
	 * What the AI hears of a fight, as seen from (x, y, z).
	 *
	 * @param who the player who is attacked, as they are now
	 * @param by  the kind of the mob that has hit them last
	 */
	public static Matter matter(SeenPlayer who, String by, double x, double y, double z) {
		return new Matter(who.seenFrom(Kv.of("player_attacked").put("name", who.name()).put("by", by), x, y, z).toString(), "to help them, call attack with that mob");
	}
}
