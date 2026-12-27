package wayfarer.client.placing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.SneakInput;
import wayfarer.client.mixin.BlockItemInvoker;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Brink;
import wayfarer.client.world.Sight;
import wayfarer.core.placing.PlaceRules;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Where a sneaking player clicks so that a block comes to a certain place.
 *
 * @param eye      where the player looks at it from
 * @param brink    the edge over which to lean out to get the eyes there, or null if they are there
 * @param hit      the point to click on
 * @param placed   what vanilla would put there, or null if the block does not hold there or something is in the way
 * @param bodyInIt whether it does so only once the player's body is out of the place
 * @param half     what keeps the other half of the block out when vanilla would put nothing there, or null
 */
record Spot(Vec3 eye, Brink brink, BlockHitResult hit, BlockState placed, boolean bodyInIt, PlaceRules.Half half) {
	/** Far more than the height of a body and of a block, so that they do not touch. */
	private static final double AWAY = 100;

	/** The blocks beside a place in the order in which they are tried: a slab against the one above would hang from it. */
	private static final Direction[] BESIDE = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST,
		Direction.UP};

	/**
	 * The first spot from which the block comes to {@code pos}, holds there and stands as wanted; otherwise the first from which it
	 * holds in some other way, or does not hold; or null if the player sees none. Vanilla alone decides where a click puts a block and
	 * how it stands.
	 */
	static Spot find(LocalPlayer player, BlockPos pos, ItemStack item, Predicate<BlockState> wanted) {
		Spot best = null;
		for (Iterator<Spot> spots = all(player, pos, item).iterator(); spots.hasNext();) {
			Spot spot = spots.next();
			if (spot.isAs(wanted)) return spot;
			if (best == null || best.placed() == null && spot.placed() != null) best = spot;
		}
		return best;
	}

	/** How the block can stand at {@code pos}, whatever is wanted. */
	static List<Map<String, String>> ways(LocalPlayer player, BlockPos pos, ItemStack item) {
		return all(player, pos, item).filter(spot -> spot.placed() != null).map(spot -> BlockSurroundings.properties(spot.placed())).toList();
	}

	/**
	 * The spots to click on from where the player stands, and then from the edge of the blocks they stand on: first of those that are beside {@code pos},
	 * because from the middle of a block they do not see its sides, and then of all of them, from where they see more of what is around. At a corner, they can
	 * see something to click on over one edge, but the place only over the other one, so that this one counts. Each is looked for only when it is asked for.
	 */
	private static Stream<Spot> all(LocalPlayer player, BlockPos pos, ItemStack item) {
		return Stream.<Supplier<Stream<Spot>>>of(() -> from(player, SneakInput.eyes(player), null, pos, item),
			() -> Direction.Plane.HORIZONTAL.stream().flatMap(out -> fromEdge(player, new Brink(pos.relative(out, -1), out), pos, item)),
			() -> BlockSurroundings.brinks(player).filter(brink -> !brink.beyond().equals(pos)).flatMap(brink -> fromEdge(player, brink, pos, item))
				.filter(spot -> Sight.hidden(player, spot.eye(), pos, true) == null))
			.flatMap(Supplier::get);
	}

	private static Stream<Spot> fromEdge(LocalPlayer player, Brink brink, BlockPos pos, ItemStack item) {
		AABB body = BlockSurroundings.atEdge(player, brink);
		return body == null ? Stream.empty() : from(player, SneakInput.eyes(player, body.getBottomCenter()), brink, pos, item);
	}

	/** What the player can click on with the eyes there: what is in the place, such as grass, and the sides of the blocks around it. */
	private static Stream<Spot> from(LocalPlayer player, Vec3 eye, Brink brink, BlockPos pos, ItemStack item) {
		return Stream.concat(Stream.of(Direction.values()).flatMap(side -> Sight.side(player, eye, pos, side).stream()),
			Stream.of(BESIDE).flatMap(beside -> Sight.side(player, eye, pos.relative(beside), beside.getOpposite()).stream()))
			.map(hit -> click(player, eye, brink, pos, item, hit)).filter(Objects::nonNull);
	}

	/** Whether the block holds there and stands as wanted. */
	boolean isAs(Predicate<BlockState> wanted) {
		return placed != null && wanted.test(placed);
	}

	/** How the player has to look to see it from {@code eye}. */
	Vec3 look() {
		return hit.getLocation().subtract(eye);
	}

	/**
	 * What a click on {@code hit} does, or null if the block comes elsewhere. Vanilla goes by where the player looks, for
	 * example to turn a bed, so they look there while it is asked.
	 */
	static Spot click(LocalPlayer player, Vec3 eye, Brink brink, BlockPos pos, ItemStack item, BlockHitResult hit) {
		BlockItem block = (BlockItem) item.getItem();
		return looking(player, hit.getLocation().subtract(eye), () -> {
			BlockPlaceContext context = block.updatePlacementContext(new Sneaking(player, item, hit));
			if (context == null || !context.canPlace() || !context.getClickedPos().equals(pos)) return null;
			BlockState placed = ((BlockItemInvoker) block).wayfarer$placementState(context);
			return placed == null ? new Spot(eye, brink, hit, withoutBody(player, block, context), true, half(block, context)) : new Spot(eye, brink, hit, placed, false, null);
		});
	}

	/** What is where the other half of a bed, a door or a tall plant would come, if vanilla does not replace that, or null. */
	private static PlaceRules.Half half(BlockItem item, BlockPlaceContext context) {
		BlockState block = item.getBlock().defaultBlockState();
		boolean lies = block.hasProperty(BlockStateProperties.BED_PART);
		if (!lies && !block.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) return null;
		BlockPos other = context.getClickedPos().relative(lies ? context.getHorizontalDirection() : Direction.UP);
		BlockState there = context.getLevel().getBlockState(other);
		return there.canBeReplaced(context) ? null : new PlaceRules.Half(BlockSurroundings.text(other), BlockSurroundings.id(there), lies);
	}

	/** See {@link Placing#imagined}. */
	static BlockState imagined(LocalPlayer player, ItemStack item, BlockHitResult hit, Vec3 look, boolean itself) {
		return looking(player, look, () -> {
			Sneaking context = new Sneaking(player, item, hit);
			if (!itself) context.beside();
			return context.replacingClickedOnBlock() == itself ? withoutBody(player, (BlockItem) item.getItem(), context) : null;
		});
	}

	private static <T> T looking(LocalPlayer player, Vec3 look, Supplier<T> asked) {
		float pitch = player.getXRot();
		float yaw = player.getYRot();
		Vec2 aim = look.rotation();
		player.setXRot(aim.x);
		player.setYRot(aim.y);
		try {
			return asked.get();
		} finally {
			player.setXRot(pitch);
			player.setYRot(yaw);
		}
	}

	/** A click by a player who sneaks, as they do by the time they click. A chest for example goes by it. */
	private static final class Sneaking extends BlockPlaceContext {
		Sneaking(LocalPlayer player, ItemStack item, BlockHitResult hit) {
			super(player, InteractionHand.MAIN_HAND, item, hit);
		}

		/** Brings the block beside the one clicked on, as if that were there. */
		void beside() {
			replaceClicked = false;
		}

		@Override
		public boolean isSecondaryUseActive() {
			return true;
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
}
