package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.hoglin.HoglinBase;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.control.UseKey;
import wayfarer.core.attacking.Footwork;
import wayfarer.core.attacking.Melee;
import wayfarer.core.attacking.ShieldTiming;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The shield in the off hand of the player, which they raise between two hits. Client thread only.
 *
 * <p>Vanilla: an item in use keeps the player from hitting ({@code Minecraft.handleKeybinds}). But they can lower it, hit and raise it again in
 * the same tick, so it costs no hit. It blocks 5 ticks after that ({@code BlocksAttacks.blockDelaySeconds}), and only what comes from the
 * front.
 */
final class Shield {
	/** Vanilla: a creeper explodes this many ticks after it began to swell ({@code Creeper.DEFAULT_MAX_SWELL}). */
	private static final int FUSE = 30;
	/** Vanilla: when it counts as swollen altogether ({@code Creeper.getSwelling}). */
	private static final int SWOLLEN = FUSE - 2;

	/** Vanilla: how far from its body a mob hits as a rule ({@code Mob.DEFAULT_ATTACK_REACH}). */
	static final double MOB_REACH = Math.sqrt(2.04) - 0.6;
	/** Derived: the client sees a blow a tick after it, and the server hears of what the player does then in the next one. */
	private static final int SEEN_LATE = 2;

	private final LocalPlayer player;
	private final ShieldTiming timing = new ShieldTiming();
	/** When each mob has hit last, in game time. */
	private final Map<Mob, Long> blows = new HashMap<>();
	/** Those that the player has seen hitting in the last tick. */
	private Set<Mob> hitting = Set.of();

	Shield(LocalPlayer player) {
		this.player = player;
	}

	/** Takes note of which of these mobs hit; to be called in every tick. */
	void watch(Collection<Mob> mobs) {
		Set<Mob> now = mobs.stream().filter(Shield::isHitting).collect(Collectors.toSet());
		now.stream().filter(mob -> !hitting.contains(mob)).forEach(mob -> blows.put(mob, player.level().getGameTime()));
		hitting = now;
	}

	/** Vanilla: hoglins and zoglins have no arm to swing. */
	private static boolean isHitting(Mob mob) {
		return mob.isSwinging() || mob instanceof HoglinBase hoglin && hoglin.getAttackAnimationRemainingTicks() > 0;
	}

	/** For how many ticks the mob cannot hit, because the player has just seen it hit. */
	int quiet(Mob mob) {
		return blows.containsKey(mob) ? (int) Math.max(0, blows.get(mob) + Melee.BETWEEN_BLOWS - SEEN_LATE - player.level().getGameTime()) : 0;
	}

	/**
	 * Whether the player may hit now, for which they are open for a moment.
	 *
	 * @param danger whether something can hurt them meanwhile
	 */
	boolean mayHit(boolean danger) {
		return !isUp() || timing.mayHit(danger);
	}

	/** In how many ticks it blocks when the player stands behind it from now on, or {@link Footwork#UNGUARDED}. */
	int untilUp() {
		if (isUp()) return Math.max(0, ShieldTiming.OPEN - player.getTicksUsingItem());
		return isReady(player) ? ShieldTiming.OPEN : Footwork.UNGUARDED;
	}

	/** In how many ticks a creeper that swells explodes. */
	static int untilBlast(Creeper creeper) {
		return FUSE - Math.round(creeper.getSwelling(1) * SWOLLEN);
	}

	/** Whether the player holds one that can be raised. Vanilla: after the hit of an axe it cannot for 5 seconds. */
	static boolean isReady(LocalPlayer player) {
		ItemStack held = player.getOffhandItem();
		return held.has(DataComponents.BLOCKS_ATTACKS) && !player.getCooldowns().isOnCooldown(held);
	}

	/** Raises it in the coming tick, or keeps it raised, unless the player uses something else. */
	void raise() {
		if (isUp()) key().wayfarer$hold();
		else if (isReady(player)) key().wayfarer$useOffHand();
	}

	/** Lowers it at once. */
	void lower() {
		if (isUp()) key().wayfarer$letGo();
	}

	private boolean isUp() {
		return player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND && player.getUseItem().has(DataComponents.BLOCKS_ATTACKS);
	}

	private static UseKey key() {
		return (UseKey) Minecraft.getInstance();
	}
}
