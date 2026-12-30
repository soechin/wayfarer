package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import wayfarer.client.attacking.Bow.Mark;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.shooting.Aim;
import wayfarer.core.shooting.ShotProgress;
import wayfarer.core.shooting.ShotRules;
import wayfarer.core.shooting.ShotTarget;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Future;

/** Shoots with the bow at what is no mob. For mobs there is {@link Attacking}. Client thread only. */
public final class Shooting {
	/** How many arrows one call shoots at most. */
	public static final int MAX_COUNT = ShotProgress.most(Bow.DRAWN);

	private final PlayerControl control;

	public Shooting(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player can hit that from where they stand, and starts it until {@code cancelled} is done.
	 *
	 * @param count how many arrows to shoot at most, up to {@link #MAX_COUNT}
	 */
	public Started start(ShotTarget target, int count, Future<?> cancelled) {
		ToolResult refused = control.unavailableToSpectators("shoot");
		if (refused == null) refused = target.refusal();
		if (refused != null) return Started.answered(refused);
		LocalPlayer player = Minecraft.getInstance().player;
		refused = Bow.unarmed(player);
		if (refused != null) return Started.answered(refused);
		return target.isCrystal() ? atCrystal(player, count, cancelled) : atBlock(player, new BlockPos(target.x(), target.y(), target.z()), count, cancelled);
	}

	/** At the nearest one that the player can hit without harm. When there is none, the answer is about the nearest one. */
	private Started atCrystal(LocalPlayer player, int count, Future<?> cancelled) {
		List<EndCrystal> near = TargetCrystal.around(player).stream().filter(one -> one.distanceTo(player) <= Aim.FARTHEST)
			.sorted(Comparator.comparing(player::distanceToSqr)).toList();
		if (near.isEmpty()) return Started.answered(ShotRules.noCrystal());
		return near.stream().map(one -> new TargetCrystal(player, one)).filter(one -> one.refusal() == null && Bow.aim(player, one.mark()) != null).findFirst()
			.map(one -> control.start(player, new ShootingAt(player, one, count), cancelled))
			.orElseGet(() -> Started.answered(whyNot(player, new TargetCrystal(player, near.getFirst()))));
	}

	private Started atBlock(LocalPlayer player, BlockPos pos, int count, Future<?> cancelled) {
		if (BlockSurroundings.nothing(player.level(), pos)) {
			return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no block at " + BlockSurroundings.text(pos),
				"look for one with find_blocks, and give its position"));
		}
		TargetBlock block = new TargetBlock(player, pos);
		if (block.refusal() != null || Bow.aim(player, block.mark()) == null) return Started.answered(whyNot(player, block));
		return control.start(player, new ShootingAt(player, block, count), cancelled);
	}

	/** Why the player cannot shoot at it from here. */
	static ToolResult whyNot(LocalPlayer player, Target target) {
		Mark mark = target.mark();
		return target.refusal() != null ? target.refusal() : ShotRules.outOfReach(target.name(), Bow.obstacle(player, mark));
	}
}
