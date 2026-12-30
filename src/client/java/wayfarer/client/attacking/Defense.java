package wayfarer.client.attacking;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import wayfarer.client.attacking.Combat.Found;
import wayfarer.client.control.Action;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.core.attacking.FightProgress.State;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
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
	private final Phrase title;
	private final Combat combat;
	/** Those that were still after the player at the end, but out of reach. */
	private List<Mob> outOfReach = List.of();
	/** The one that hits did nothing to, or none. */
	private List<Mob> inVain = List.of();
	private boolean over;
	/** Why it is over although nothing was killed or something is left, or null. */
	private String stopped;

	/**
	 * @param attackers at least one
	 * @param toward    where the player was going, or null
	 */
	Defense(LocalPlayer player, List<Mob> attackers, Goal toward) {
		this.player = player;
		by = attackers.stream().map(mob -> MobSight.id(mob.getType())).distinct().collect(Collectors.joining(","));
		title = HudText.FIGHTING_OFF.of(HudText.all(attackers.stream().map(mob -> Names.of(mob.getType())).distinct().toList()));
		combat = new Combat(player, null, attackers, new Course(player, toward, true));
	}

	/** The kinds of mobs with which it began. */
	String by() {
		return by;
	}

	/** Those that the player has not got to, such as an archer on a pillar, or that have not come, such as a drowned that stays in the water. */
	List<Mob> outOfReach() {
		return outOfReach;
	}

	/** The one that hits did nothing to, or none. */
	List<Mob> inVain() {
		return inVain;
	}

	/** The kinds of those that the player has killed, one for each. */
	List<EntityType<?>> killed() {
		return combat.killed();
	}

	@Override
	public String doing() {
		return "fighting off " + by;
	}

	@Override
	public Phrase title() {
		return title;
	}

	@Override
	public Entity foe() {
		return combat.foe();
	}

	@Override
	public ClientInput input() {
		return combat.input();
	}

	/** It has no end of its own, and nobody waits for it. */
	@Override
	public int maxTicks() {
		return Integer.MAX_VALUE;
	}

	@Override
	public boolean outlasts(Interruption why) {
		return why == Interruption.ATTACKED;
	}

	/** One against a mob that is far away can be over in the tick of the hit that began it. */
	@Override
	public ToolResult tick() {
		if (!over) fight();
		if (!over) return null;
		if (Harm.isTold(player)) return over(stopped);
		combat.rest();
		return null;
	}

	private void fight() {
		Found found = combat.look(Set.of());
		if (!found.more() && combat.awaitsLoot()) return;
		State state = found.more() ? combat.tick(found) : State.NONE_CAME;
		if (state == State.FIGHTING) return;
		over = true;
		boolean gaveUp = state != State.NONE_CAME;
		if (state == State.NO_EFFECT || state == State.BLOCKED) inVain = List.of(combat.clicked());
		else outOfReach = found.more() ? combat.alive() : combat.archers();
		boolean stillThere = found.more() || !combat.archers().isEmpty();
		stopped = gaveUp ? state.name().toLowerCase(Locale.ROOT) : combat.gotAway() ? "got_away" : combat.blewUp() ? "blew_up"
			: stillThere ? "out_of_reach" : combat.isGone() ? "gone" : null;
	}

	/** Cost: a click that was sent still counts. */
	@Override
	public ToolResult interrupted(Interruption why) {
		return over(why.word(player));
	}

	/** @param stopped why it is over although nothing was killed or something is left, or null */
	private ToolResult over(String stopped) {
		String killed = combat.killed().stream().map(MobSight::id).distinct().collect(Collectors.joining(","));
		int count = combat.killed().size();
		String died = combat.died().stream().map(MobSight::id).distinct().collect(Collectors.joining(","));
		Kv line = Kv.of("attacked").put("by", by).put("killed", killed.isEmpty() ? null : killed).put("n", count > 1 ? count : null)
			.put("died", died.isEmpty() ? null : died)
			.put("stopped", stopped).put("with", Weapons.name(player.getMainHandItem())).put("health", player.getHealth());
		return ToolResult.ok(Interruption.OTHER_DIMENSION.equals(stopped) ? line : combat.addLootTo(line));
	}
}
