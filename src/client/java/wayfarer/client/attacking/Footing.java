package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.LavaFluid;
import wayfarer.client.control.SneakInput;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.nav.Edge;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;

/**
 * Brings a player whose middle is out over a drop back onto the block that holds them up, because the next push would throw them down. They
 * are there when they place a block at the edge, or after a push. Client thread only.
 */
final class Footing {
	/** Vanilla: a fall hurts from the fourth block on ({@code Attributes.SAFE_FALL_DISTANCE}). */
	private static final int SAFE_FALL = 3;

	private final SneakInput input = new SneakInput();
	/** The block to get back onto, or null while the player stands well. */
	private Pos block;
	/** The way in which they lean out over its edge. */
	private Direction out;

	/** Presses the keys to get back. */
	SneakInput input() {
		return input;
	}

	/** Whether the player is still on the way back, and looks that way. */
	boolean isSteppingBack(LocalPlayer player) {
		input.rest();
		if (!player.onGround()) block = null;
		else if (block == null) lookDown(player);
		if (block == null) return false;
		Pos beyond = block.offset(out.getStepX(), 0, out.getStepZ());
		Motion motion = PlayerMotion.of(player);
		if (Edge.isBack(motion, block, beyond)) {
			block = null;
			return false;
		}
		player.setYRot(out.getOpposite().toYRot());
		input.walk(Edge.back(motion, block, beyond));
		return true;
	}

	/** Sees whether the player leans out over a drop, and over which edge; over a corner, one after the other. */
	private void lookDown(LocalPlayer player) {
		BlockPos held = player.mainSupportingBlockPos.orElse(null);
		BlockPos feet = player.blockPosition();
		if (held == null || !isDrop(player, feet)) return;
		int x = feet.getX() - held.getX();
		int z = feet.getZ() - held.getZ();
		out = x > 0 ? Direction.EAST : x < 0 ? Direction.WEST : z > 0 ? Direction.SOUTH : Direction.NORTH;
		block = new Pos(held.getX(), feet.getY(), held.getZ());
	}

	private static boolean isDrop(LocalPlayer player, BlockPos feet) {
		for (int down = 1; down <= SAFE_FALL; down++) {
			BlockPos below = feet.below(down);
			if (player.level().getFluidState(below).getType() instanceof LavaFluid) return true;
			if (!player.level().getBlockState(below).getCollisionShape(player.level(), below).isEmpty()) return false;
		}
		return true;
	}
}
