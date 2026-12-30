package wayfarer.client.penning;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.MobSight;
import wayfarer.core.penning.Enclosure;
import wayfarer.core.penning.Footprint;
import wayfarer.core.penning.Gate;
import wayfarer.core.result.Kv;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who has been in a pen since a call began, so that it can tell at the end who has got out. When the player sets out far away, the server tells of the animals
 * there only as they come nearer. Client thread only.
 */
final class Herd {
	private final Level level;
	private final Enclosure pen;
	private final Gate gate;
	/** By their id, because one that the client has lost sight of meanwhile is another object after that. */
	private final Map<UUID, Mob> seen = new LinkedHashMap<>();

	Herd(Level level, Enclosure pen, Gate gate) {
		this.level = level;
		this.pen = pen;
		this.gate = gate;
	}

	/** To be called in every tick. */
	void tick() {
		PenWorld.in(level, pen).forEach(mob -> seen.put(mob.getUUID(), mob));
	}

	/** How many are in the pen now. */
	int count() {
		return (int) PenWorld.around(level, pen).filter(this::isIn).count();
	}

	/** Whether it is in the pen, or gets back into it out of the closed gate. */
	private boolean isIn(Mob mob) {
		Footprint body = PenWorld.footprint(mob);
		return pen.holds(body) || !PenWorld.isOpen(level, gate) && gate.letsIn(body, body);
	}

	/**
	 * Those that have been in it and live, but are somewhere else now, such as {@code sheep pos=1,2,3}.
	 *
	 * @param animal the one that the call is about, of which the reply tells anyway
	 */
	List<String> escaped(Mob animal) {
		return seen.values().stream().filter(mob -> mob != animal && mob.isAlive() && !isIn(mob))
			.map(mob -> Kv.of(MobSight.id(mob.getType())).put("pos", BlockSurroundings.text(mob.blockPosition())).toString()).toList();
	}
}
