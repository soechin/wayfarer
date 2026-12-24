package wayfarer.core.observe;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.Kv;

/**
 * What of the player's condition the AI is told only when there is something to tell: the air when it is not full, and the experience
 * when there is any.
 *
 * @param air     in ticks. Vanilla lets it fall a little below 0 before it hurts ({@code LivingEntity.shouldTakeDrowningDamage})
 * @param fullAir in ticks
 * @param level   of experience
 * @param points  of experience since that level
 * @param needed  how many of them lead from that level to the next
 */
public record Condition(int air, int fullAir, int level, int points, int needed) {
	public Kv addTo(Kv line) {
		boolean experienced = level > 0 || points > 0;
		return line.put("air", air < fullAir ? Math.max(air, 0) / WaitLimits.SECOND + "s" : null)
			.put("level", experienced ? level : null)
			.put("xp", experienced ? points + "/" + needed : null);
	}
}
