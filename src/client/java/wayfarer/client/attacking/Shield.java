package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.hoglin.HoglinBase;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.control.UseKey;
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
	private static final double MOB_REACH = Math.sqrt(2.04) - 0.6;
	/**
	 * Design choice: a mob can be this much nearer than the client knows, because the server tells it only every 3 ticks ({@code
	 * EntityType.updateInterval}). Cost: the player waits for the blow of some that stand too far away.
	 */
	private static final double NEARER = 0.5;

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

	/** Whether the player may hit now, in which they are open to these mobs for a moment. */
	boolean mayLower(Collection<Mob> mobs) {
		if (!isUp()) return true;
		long now = player.level().getGameTime();
		int untilBlast = mobs.stream().filter(mob -> mob instanceof Creeper creeper && creeper.getSwellDir() > 0)
			.mapToInt(mob -> FUSE - Math.round(((Creeper) mob).getSwelling(1) * SWOLLEN)).min().orElse(FUSE);
		return timing.mayLower(mobs.stream().filter(this::isAtPlayer).map(mob -> blows.containsKey(mob) ? (int) (now - blows.get(mob)) : ShieldTiming.NEVER)
			.toList(), untilBlast);
	}

	private boolean isAtPlayer(Mob mob) {
		return mob.getBoundingBox().inflate(MOB_REACH + NEARER, NEARER, MOB_REACH + NEARER).intersects(player.getBoundingBox());
	}

	/** Whether the player holds one that can be raised. Vanilla: after the hit of an axe it cannot for 5 seconds. */
	static boolean isReady(LocalPlayer player) {
		ItemStack held = player.getOffhandItem();
		return held.has(DataComponents.BLOCKS_ATTACKS) && !player.getCooldowns().isOnCooldown(held);
	}

	/** Turns it toward the mob. Vanilla: an enderman does not come as long as the player looks into its eyes ({@code Enderman.isBeingStaredBy}). */
	void turnTo(Mob mob) {
		if (isReady(player)) player.lookAt(EntityAnchorArgument.Anchor.EYES, mob.position());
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
