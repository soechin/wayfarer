package wayfarer.core.trading;

import wayfarer.core.result.Kv;

/**
 * Whom the player trades with.
 *
 * @param name  the profession of a villager, such as {@code farmer}, or {@code wandering_trader}
 * @param level of a villager now, from 1 to 5, or null for a wandering trader, who has none
 * @param pos   where it stands, such as {@code 1,2,3}
 */
public record Trader(String name, Integer level, String pos) {
	Kv addTo(Kv line) {
		return line.put("trader", name).put("level", level).put("pos", pos);
	}
}
