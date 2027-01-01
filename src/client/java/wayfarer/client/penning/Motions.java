package wayfarer.client.penning;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.penning.Enclosure;
import wayfarer.core.penning.Footprint;
import wayfarer.core.penning.Gate;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Who moves in and around a pen. Vanilla: the server tells of the place of a mob only in every third tick ({@code EntityType.updateInterval}), so that the last
 * tick alone does not say whether one walks. Client thread only.
 */
final class Motions {
	/** As many ticks as the gate takes to close, see {@link Gate#catches}, and this one. */
	private static final int REMEMBERED = Gate.CLOSES_IN + 1;
	/** Design choice: one that is less than that away from where it was stands. Derived: a cow walks 0.5 blocks in 6 ticks. Cost: none seen. */
	private static final double STILL = 0.02;

	/**
	 * Design choice: how long the player waits at the gate for a moment in which no animal walks. Derived: an animal sets out about every 6 seconds (vanilla
	 * {@code RandomStrollGoal}: one tick in 120) and is there after 3 or so, so that among 5 of them such a moment comes within a few seconds. Cost: in a full pen
	 * it may never come, and then they open the gate nevertheless, and one that walks can get out.
	 */
	static final int PATIENCE = 10 * WaitLimits.SECOND;

	private final LocalPlayer player;
	private final Enclosure pen;
	private final AABB area;
	/** Where they were, the oldest first. */
	private final Deque<Map<LivingEntity, Vec3>> places = new ArrayDeque<>();

	Motions(LocalPlayer player, Enclosure pen) {
		this.player = player;
		this.pen = pen;
		// Vanilla: on a slack lead, an animal is no farther away than Leashable.LEASH_ELASTIC_DIST.
		area = PenWorld.area(pen).inflate(Leashable.LEASH_ELASTIC_DIST);
	}

	/** To be called in every tick. */
	void tick() {
		places.addLast(player.level().getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive).stream().collect(Collectors.toMap(one -> one, LivingEntity::position)));
		if (places.size() > REMEMBERED) places.removeFirst();
	}

	/** Whether somebody, the player included, is in the way of the gate as it closes. */
	boolean isBlocked(Gate gate) {
		return catches(gate, player) || isTaken(gate);
	}

	/**
	 * Whether somebody other than the player is. An animal on the player's lead is not: whichever side of the planks it comes out on, it stays on the lead. Nor is
	 * one that gets back into the pen from there.
	 */
	boolean isTaken(Gate gate) {
		return !places.isEmpty() && places.getLast().keySet().stream().anyMatch(one -> one != player && catches(gate, one)
			&& !(one instanceof Mob mob && (mob.getLeashHolder() == player || gate.letsIn(PenWorld.footprint(mob), before(mob)))));
	}

	/** Whether this one is. */
	boolean catches(Gate gate, LivingEntity one) {
		return gate.catches(PenWorld.footprint(one), before(one));
	}

	/** Where it was as long ago as this remembers. */
	private Footprint before(LivingEntity one) {
		Vec3 before = places.isEmpty() ? one.position() : places.getFirst().getOrDefault(one, one.position());
		return new Footprint(before.x, before.y, before.z, one.getBbWidth() / 2);
	}

	/**
	 * Whether now is a good moment to open the gate: no animal is on its way somewhere, in the pen or on the lead. One that walks as the gate opens finds the
	 * way out at once, because as a rule it had its goal behind the fence.
	 *
	 * @param led    the one on the lead, or null
	 * @param waited for how long the player has waited for it already
	 */
	boolean isGoodToOpen(Mob led, int waited) {
		if (waited > PATIENCE) return true;
		return Stream.concat(PenWorld.in(player.level(), pen).stream(), Stream.ofNullable(led)).allMatch(this::stands);
	}

	/** Whether it does not walk just now. */
	boolean stands(Mob mob) {
		return places.size() == REMEMBERED && places.stream().allMatch(then -> then.containsKey(mob) && then.get(mob).closerThan(mob.position(), STILL));
	}
}
