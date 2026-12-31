package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.Nearby;
import wayfarer.core.control.WaitLimits;

import java.util.List;

/**
 * How the player gets at an animal that runs away from them: with what it likes in hand, they go only so near that it notices, stand still until it has come, and
 * turn to it slowly. Client thread only.
 */
final class Luring {
	/** Vanilla: an animal comes to food in the hand of a player who is at most so many blocks away ({@code Attributes.TEMPT_RANGE}). */
	static final double NOTICES = Attributes.TEMPT_RANGE.value().getDefaultValue();
	/**
	 * How near the player goes. Derived: it runs on while they walk, by more than half as far as they do, and then still has to notice them. Nearer than 7 blocks, it
	 * would run faster than they do (vanilla {@code AvoidEntityGoal.tick}).
	 */
	static final double NEAR = NOTICES - 2;
	/** Vanilla: that near to the player it stops ({@code TemptGoal.tick}), so what is between them then stays there. */
	private static final double STOPS = 2.5;
	/** Vanilla: up to 6 blocks away it is scared by a player who moves or turns ({@code TemptGoal.canContinueToUse}). Derived: one more, because it comes closer. */
	private static final double SCARED = 7;
	/**
	 * How far the player turns in a tick at most when it is that near, in degrees. Vanilla: more than 5 between two looks of it, which are 2 ticks apart, scare it
	 * ({@code TemptGoal.canContinueToUse}). Derived: so 3 of the player's ticks between them do not either, as when the game lags.
	 */
	private static final float MOST_TURN = 1.6f;
	/**
	 * Design choice: how long the player waits in a call for one to come. Derived: one that was scared runs for about 6 seconds (16 blocks at 2.5 a second), is
	 * calm again 5 seconds later (vanilla {@code TemptGoal.stop}) and needs 4 more to come, so there is time for that twice. Cost: when none can come, the AI hears
	 * it only then.
	 */
	private static final int PATIENCE = 30 * WaitLimits.SECOND;

	private Luring() {
	}

	/** Whether the animal runs away from this player. */
	static boolean isNeeded(LocalPlayer player, Animal animal) {
		return !Nearby.isTame(animal) && isNeeded(player, animal.getType());
	}

	/**
	 * Whether one of the kind that is not tame does. Vanilla: of those only cats ({@code Cat.CatAvoidEntityGoal}), and nobody runs away from whom monsters leave alone
	 * ({@code TargetingConditions.test}).
	 */
	private static boolean isNeeded(LocalPlayer player, EntityType<?> kind) {
		return kind == EntityTypes.CAT && player.canBeSeenAsEnemy() && player.level().getDifficulty() != Difficulty.PEACEFUL;
	}

	/** For how many game ticks the player waits in a call until they can click on one of the kind that is not tame. */
	static int patience(LocalPlayer player, EntityType<?> kind) {
		return isNeeded(player, kind) ? PATIENCE : WaitLimits.BLOCKED;
	}

	/** The first of these that comes to the player by itself when it is at most so many blocks away, or null. */
	static Animal coming(LocalPlayer player, List<Animal> animals, double from) {
		return animals.stream().filter(animal -> isNeeded(player, animal) && animal.closerThan(player, from) && !animal.closerThan(player, STOPS))
			.findFirst().orElse(null);
	}

	/** Turns the player toward a point, or a bit that way when the animal is so near that more would scare it. */
	static void turn(LocalPlayer player, Animal animal, Vec3 to) {
		if (!isNeeded(player, animal) || !animal.closerThan(player, SCARED)) {
			player.lookAt(EntityAnchorArgument.Anchor.EYES, to);
			return;
		}
		Vec2 aim = to.subtract(player.getEyePosition()).rotation();
		player.setYRot(Mth.approachDegrees(player.getYRot(), aim.y, MOST_TURN));
		player.setXRot(Mth.approachDegrees(player.getXRot(), aim.x, MOST_TURN));
	}
}
