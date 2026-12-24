package wayfarer.client.attacking;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import wayfarer.client.attacking.Combat.Found;
import wayfarer.client.control.Action;
import wayfarer.client.world.MobSight;
import wayfarer.core.attacking.FightProgress;
import wayfarer.core.attacking.FightProgress.State;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** The player defends themselves until no mob is after them any more. Nobody waits for the reply, so that is the line of news about it. */
final class Defense implements Action {
	private final LocalPlayer player;
	private final String by;
	private final Combat combat;
	/** Whether the player had to stop although a mob was still there. */
	private boolean gaveUp;

	/** @param attackers at least one */
	Defense(LocalPlayer player, List<Mob> attackers) {
		this.player = player;
		by = attackers.stream().map(mob -> MobSight.id(mob.getType())).distinct().collect(Collectors.joining(","));
		combat = new Combat(player, null, attackers, FightProgress.COMING_BACK);
	}

	/** The kinds of mobs with which it began. */
	String by() {
		return by;
	}

	/** Those that the player has fought in vain, which is none as a rule. */
	List<Mob> undefeated() {
		return gaveUp ? combat.alive() : List.of();
	}

	@Override
	public String doing() {
		return "fighting off " + by;
	}

	@Override
	public Entity foe() {
		return combat.foe();
	}

	@Override
	public ClientInput input() {
		return combat.input();
	}

	@Override
	public int maxTicks() {
		return FightProgress.MAX_TICKS;
	}

	@Override
	public boolean outlasts(Interruption why) {
		return why == Interruption.ATTACKED;
	}

	@Override
	public ToolResult tick() {
		Found found = combat.look(Set.of());
		State state = found.more() ? combat.tick(found) : State.NONE_CAME;
		if (state == State.FIGHTING) return null;
		if (state == State.NONE_CAME) return over(combat.blewUp() ? "blew_up" : combat.killed().isEmpty() ? "gone" : null);
		gaveUp = true;
		return over(state.name().toLowerCase(Locale.ROOT));
	}

	/** Cost: a click that was sent still counts. */
	@Override
	public ToolResult interrupted(Interruption why) {
		return over(why.name().toLowerCase(Locale.ROOT));
	}

	/** @param stopped why it is over although nothing was killed or something is left, or null */
	private ToolResult over(String stopped) {
		String killed = combat.killed().stream().map(MobSight::id).distinct().collect(Collectors.joining(","));
		int count = combat.killed().size();
		return ToolResult.ok(Kv.of("attacked").put("by", by).put("killed", killed.isEmpty() ? null : killed).put("n", count > 1 ? count : null)
			.put("stopped", stopped).put("with", Weapons.name(player.getMainHandItem())).put("health", player.getHealth()));
	}
}
