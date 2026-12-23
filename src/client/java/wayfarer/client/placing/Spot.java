package wayfarer.client.placing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.mixin.BlockItemInvoker;
import wayfarer.client.world.Sight;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a sneaking player clicks so that a block comes to a certain place.
 *
 * @param hit      the point to click on
 * @param placed   what vanilla would put there, or null if the block does not hold there or something is in the way
 * @param bodyInIt whether it does so only once the player's body is out of the place
 */
record Spot(BlockHitResult hit, BlockState placed, boolean bodyInIt) {
	/** Far more than the height of a body and of a block, so that they do not touch. */
	private static final double AWAY = 100;

	/** The blocks beside a place in the order in which they are tried: a slab against the one above would hang from it. */
	private static final Direction[] BESIDE = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST,
		Direction.UP};

	/** The eyes of the player when sneaking, before and while they do. */
	static Vec3 eye(LocalPlayer player) {
		return player.isShiftKeyDown() ? player.getEyePosition() : player.position().add(0, player.getEyeHeight(Pose.CROUCHING), 0);
	}

	/**
	 * The first spot from which the block comes to {@code pos} and holds there, otherwise the first from which it comes there,
	 * or null if the player sees none. Vanilla alone decides where a click puts a block.
	 */
	static Spot find(LocalPlayer player, BlockPos pos, ItemStack item) {
		Spot first = null;
		for (BlockHitResult hit : hits(player, pos)) {
			Spot spot = click(player, pos, item, hit);
			if (spot == null) continue;
			if (spot.placed() != null) return spot;
			if (first == null) first = spot;
		}
		return first;
	}

	/**
	 * What a click on {@code hit} does, or null if the block comes elsewhere. Vanilla goes by where the player looks, for
	 * example to turn a bed, so they look there while it is asked.
	 */
	private static Spot click(LocalPlayer player, BlockPos pos, ItemStack item, BlockHitResult hit) {
		BlockItem block = (BlockItem) item.getItem();
		float pitch = player.getXRot();
		float yaw = player.getYRot();
		Vec2 aim = hit.getLocation().subtract(eye(player)).rotation();
		player.setXRot(aim.x);
		player.setYRot(aim.y);
		try {
			BlockPlaceContext context = block.updatePlacementContext(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, item, hit));
			if (context == null || !context.canPlace() || !context.getClickedPos().equals(pos)) return null;
			BlockState placed = ((BlockItemInvoker) block).wayfarer$placementState(context);
			return placed == null ? new Spot(hit, withoutBody(player, block, context), true) : new Spot(hit, placed, false);
		} finally {
			player.setXRot(pitch);
			player.setYRot(yaw);
		}
	}

	/** What vanilla would put there if the player's body, which can keep a block out, were somewhere else. */
	private static BlockState withoutBody(LocalPlayer player, BlockItem block, BlockPlaceContext context) {
		AABB body = player.getBoundingBox();
		player.setBoundingBox(body.move(0, AWAY, 0));
		try {
			return ((BlockItemInvoker) block).wayfarer$placementState(context);
		} finally {
			player.setBoundingBox(body);
		}
	}

	/** What the player can click on: what is in the place, such as grass, and the sides of the blocks around it. */
	private static List<BlockHitResult> hits(LocalPlayer player, BlockPos pos) {
		List<BlockHitResult> hits = new ArrayList<>();
		for (Direction side : Direction.values()) {
			BlockHitResult hit = Sight.side(player, eye(player), pos, side);
			if (hit != null) hits.add(hit);
		}
		for (Direction beside : BESIDE) {
			BlockHitResult hit = Sight.side(player, eye(player), pos.relative(beside), beside.getOpposite());
			if (hit != null) hits.add(hit);
		}
		return hits;
	}
}
