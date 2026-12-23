package wayfarer.client.world;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Fall;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.placing.PlaceRules;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads from the world what the rules for breaking and placing have to know about a block. */
public final class BlockSurroundings {
	/** Design choice: far enough to meet the block that the feet touch, and less than any difference between two floors. */
	private static final double JUST_BELOW = 0.001;

	private BlockSurroundings() {
	}

	public static BreakRules.Block of(LocalPlayer player, BlockPos pos) {
		AABB body = player.getBoundingBox();
		// The player falls together with what they ride, and gets hurt with it.
		Entity carrier = player.getRootVehicle();
		LevelWith after = Collapse.after(player.level(), pos, left(player.level(), pos));
		boolean buries = player.level().getBlockState(pos).isSuffocating(player.level(), pos) && body.intersects(new AABB(pos));
		boolean falls = stands(carrier, player.level()) && !stands(carrier, after);
		return new BreakRules.Block(falls ? falling(after, carrier.getBoundingBox(), pos, true) : null, falls ? fall(carrier, after) : null, buries,
			fluid(after, pos), falling(after, body, pos, false));
	}

	/**
	 * What the rules have to know about the place at {@code pos}.
	 *
	 * @param block   id of the block to place
	 * @param taken   whether vanilla does not replace what is there
	 * @param placed  the block as vanilla would put it there, or null if it would not
	 * @param jump    whether the player has to jump out of the place first
	 * @param jumping whether they do so already
	 * @param out     the way in which they have to lean out over the edge first, or null
	 */
	public static PlaceRules.Place place(LocalPlayer player, BlockPos pos, String block, boolean taken, BlockState placed, boolean jump,
			boolean jumping, Direction out) {
		Level level = player.level();
		AABB body = out == null ? player.getBoundingBox() : wayOut(player, pos, out);
		return new PlaceRules.Place(block, taken ? id(level.getBlockState(pos)) : null,
			level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos), placed != null && !jump,
			placed == null || !jump ? null : jumping ? new PlaceRules.Jump(true, null, null) : jump(player, pos, placed),
			out == null || placed == null ? null
				: new PlaceRules.Lean(inTheWay(player, body), pos.getY() + placed.getCollisionShape(level, pos).max(Direction.Axis.Y) > player.getY()),
			!level.getEntities(player, new AABB(pos), entity -> entity.blocksBuilding).isEmpty(),
			placed == null ? null : fallsWhenPlaced(level, body, pos, placed));
	}

	/** What the rules have to know about a jump on the spot that brings {@code placed} at {@code pos} below the player. */
	private static PlaceRules.Jump jump(LocalPlayer player, BlockPos pos, BlockState placed) {
		double rise = pos.getY() + placed.getCollisionShape(player.level(), pos).max(Direction.Axis.Y) - player.getY();
		Cell floor = new LevelGrid(Minecraft.getInstance().level).cell(placed, pos);
		return new PlaceRules.Jump(player.onGround() && rise <= Body.JUMP_HEIGHT, ceiling(player, rise), floor.top() == 0 ? id(placed) : null);
	}

	/**
	 * What a jump on the spot takes the body into, or null. The player sneaks while they jump, and stands up on the block that is
	 * {@code rise} above the feet.
	 */
	private static String ceiling(LocalPlayer player, double rise) {
		AABB standing = standing(player);
		double jumping = Body.JUMP_HEIGHT + player.getDimensions(Pose.CROUCHING).height();
		return inTheWay(player, standing.setMaxY(player.getY() + Math.max(rise + standing.getYsize(), jumping)));
	}

	/** Where the body can get when it leans out over the edge toward {@code pos}: with its other side still on the block. */
	private static AABB wayOut(LocalPlayer player, BlockPos pos, Direction out) {
		AABB standing = standing(player);
		double middle = edge(pos.relative(out, -1), out) + out.getAxisDirection().getStep() * standing.getXsize() / 2;
		return standing.minmax(standing.move(Vec3.ZERO.with(out.getAxis(), middle - player.position().get(out.getAxis()))));
	}

	/** Where the side of a block's place is, on the axis of that side. */
	public static double edge(BlockPos pos, Direction side) {
		return pos.get(side.getAxis()) + (side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
	}

	private static AABB standing(LocalPlayer player) {
		return player.getDimensions(Pose.STANDING).makeBoundingBox(player.position());
	}

	/** The first thing on the way that the body cannot pass or must not get into, such as lava, or null. */
	private static String inTheWay(LocalPlayer player, AABB way) {
		LevelGrid grid = new LevelGrid(Minecraft.getInstance().level);
		for (BlockPos at : BlockPos.betweenClosed(way)) {
			Cell cell = grid.cell(at.getX(), at.getY(), at.getZ());
			if (cell.kind() == Cell.Kind.OPEN || !way.intersects(new AABB(at))) continue;
			VoxelShape shape = player.level().getBlockState(at).getCollisionShape(player.level(), at);
			boolean solid = cell.kind() != Cell.Kind.HARMFUL && !shape.isEmpty();
			if (!solid || Shapes.joinIsNotEmpty(shape.move(at), Shapes.create(way), BooleanOp.AND)) return name(player.level(), at);
		}
		return null;
	}

	/** What would come down on the body, which can be the block itself, or null. */
	private static String fallsWhenPlaced(Level level, AABB body, BlockPos pos, BlockState placed) {
		if (comesDown(level, pos, placed) && inColumn(body, pos) && pos.getY() >= body.minY) return id(placed);
		return falling(Collapse.after(level, pos, placed), body, pos, false);
	}

	/** Whether {@code placed} would not stay at {@code pos}, as sand without a block below. */
	public static boolean comesDown(Level level, BlockPos pos, BlockState placed) {
		return Collapse.falls(placed) && !(placed.getBlock() instanceof SpeleothemBlock)
			&& FallingBlock.isFree(level.getBlockState(pos.below()));
	}

	/** Whether some part of the body is right above the block, right below it, or in it. */
	private static boolean inColumn(AABB body, BlockPos pos) {
		return body.maxX > pos.getX() && body.minX < pos.getX() + 1 && body.maxZ > pos.getZ() && body.minZ < pos.getZ() + 1;
	}

	/** Block id without {@code minecraft:}. One of another mod keeps its namespace, so it is never taken for a vanilla block. */
	public static String id(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toShortString();
	}

	/** The properties of a block, such as which way it faces, with their values, as they are written in commands. */
	public static Map<String, String> properties(BlockState state) {
		Map<String, String> properties = new LinkedHashMap<>();
		state.getValues().forEach(value -> properties.put(value.property().getName(), value.valueName()));
		return properties;
	}

	/**
	 * Id of the block that holds the player up: a slab the feet are in, or at an edge the block beside them. When nothing does,
	 * the block at the bottom of the feet, such as air or water.
	 */
	public static String under(LocalPlayer player) {
		return id(player.level().getBlockState(player.getOnPos()));
	}

	/** Such as {@code oak_log at 1,2,3}. */
	public static String name(BlockGetter level, BlockPos pos) {
		return id(level.getBlockState(pos)) + " at " + text(pos);
	}

	/** As positions are written in replies. */
	public static String text(BlockPos pos) {
		return Coords.block(pos.getX(), pos.getY(), pos.getZ());
	}

	/** Whether there is only air, water or lava: the crosshair goes through them. */
	public static boolean nothing(Level level, BlockPos pos) {
		return level.getBlockState(pos).getShape(level, pos).isEmpty();
	}

	/**
	 * Water or lava in or beside one of the places that become empty when the block breaks, or null. Below something that comes off,
	 * such as a vine that hangs down to a pond, it does not matter: it does not flow up.
	 */
	private static String fluid(LevelWith after, BlockPos broken) {
		for (BlockPos pos : after.emptied()) {
			String found = name(after.level().getFluidState(pos));
			for (Direction side : Direction.values()) {
				if (found == null && (side != Direction.DOWN || pos.equals(broken))) found = name(after.level().getFluidState(pos.relative(side)));
			}
			if (found != null) return found + " in or beside " + (pos.equals(broken) ? "it" : name(after.level(), pos));
		}
		return null;
	}

	private static String name(FluidState fluid) {
		return fluid.isEmpty() ? null : id(fluid.createLegacyBlock());
	}

	/** The first block that comes down onto the body after the one at {@code changed}, or from under it, or null. */
	private static String falling(LevelWith after, AABB body, BlockPos changed, boolean under) {
		for (BlockPos pos : after.emptied()) {
			if (!pos.equals(changed) && inColumn(body, pos) && pos.getY() < body.minY == under
				&& Collapse.falls(after.level().getBlockState(pos))) return name(after.level(), pos);
		}
		return null;
	}

	/** Whether the block at {@code pos} is right below some part of the feet. */
	public static boolean standsOn(LocalPlayer player, BlockPos pos) {
		VoxelShape shape = player.level().getBlockState(pos).getCollisionShape(player.level(), pos);
		return Shapes.joinIsNotEmpty(shape.move(pos), Shapes.create(justBelow(player)), BooleanOp.AND);
	}

	/** Whether a block holds it up. */
	private static boolean stands(Entity entity, CollisionGetter level) {
		return !level.noBlockCollision(entity, justBelow(entity));
	}

	/** Not a part of the body: what that is in already, such as a gate that closed on the player, does not hold it. */
	private static AABB justBelow(Entity entity) {
		AABB body = entity.getBoundingBox();
		return body.setMinY(body.minY - JUST_BELOW).setMaxY(body.minY);
	}

	/**
	 * What breaking the block leaves there. Vanilla: ice on a block or on water becomes water, but brittle ice nothing
	 * ({@code IceBlock.playerDestroy}).
	 * Cost: it does not with silk touch or in the Nether, and is taken for water all the same.
	 */
	private static BlockState left(Level level, BlockPos broken) {
		BlockState below = level.getBlockState(broken.below());
		boolean melts = below.is(BlockTags.ICE_MELTS_WHEN_DESTROYED_ABOVE) || !below.getFluidState().isEmpty();
		return melts && level.getBlockState(broken).getBlock() instanceof IceBlock ice ? ice.meltsInto() : Blocks.AIR.defaultBlockState();
	}

	/** What is bad about the fall of a player, or of what they ride, that has lost the floor, or null. */
	private static String fall(Entity carrier, LevelWith after) {
		AABB body = carrier.getBoundingBox();
		LevelGrid blocks = new LevelGrid(Minecraft.getInstance().level);
		Grid left = (x, y, z) -> {
			BlockPos at = new BlockPos(x, y, z);
			BlockState changed = after.changes().get(at);
			return changed == null ? blocks.cell(x, y, z) : blocks.cell(changed, at);
		};
		int y = Mth.ceil(body.minY) - 1;
		List<Pos> floor = BlockPos.betweenClosedStream(Mth.floor(body.minX), y, Mth.floor(body.minZ), Mth.floor(body.maxX), y,
			Mth.floor(body.maxZ)).filter(pos -> inColumn(body, pos)).map(pos -> new Pos(pos.getX(), pos.getY(), pos.getZ())).toList();
		return Fall.danger(left, floor, body.minY, pos -> name(after, new BlockPos(pos.x(), pos.y(), pos.z())));
	}
}
