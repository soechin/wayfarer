package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Edge;
import wayfarer.core.nav.Fall;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.placing.PlaceRules;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Reads from the world what the rules for breaking, switching and placing have to know about a block. */
public final class BlockSurroundings {
	/** Design choice: far enough to meet the block that the feet touch, and less than any difference between two floors. */
	private static final double JUST_BELOW = 0.001;

	private BlockSurroundings() {
	}

	/**
	 * What the rules have to know about a block that breaks.
	 *
	 * @param careful whether water or lava right below the block counts as well, although it does not flow up. Design choice: it does for what digs
	 *                where it likes, because the hole leads into it and what drops can burn. Cost: ore above water stays until the AI names it to
	 *                {@code break_block}.
	 */
	public static BreakRules.Block of(LocalPlayer player, BlockPos pos, boolean careful) {
		LevelWith after = Collapse.after(player.level(), pos, left(player.level(), pos));
		boolean buries = player.level().getBlockState(pos).isSuffocating(player.level(), pos) && player.getBoundingBox().intersects(new AABB(pos));
		return of(player, pos, after, buries, fluid(after, pos, careful));
	}

	/**
	 * The same for a block that becomes {@code changed} instead of breaking, such as a trapdoor that opens. Design choice: water and lava do not
	 * count, because the block still keeps them out. Cost: what comes off or down with it can let some out all the same.
	 */
	public static BreakRules.Block changing(LocalPlayer player, BlockPos pos, BlockState changed) {
		return of(player, pos, Collapse.after(player.level(), pos, changed), false, null);
	}

	private static BreakRules.Block of(LocalPlayer player, BlockPos pos, LevelWith after, boolean buries, String fluid) {
		// The player falls together with what they ride, and gets hurt with it.
		Entity carrier = player.getRootVehicle();
		AABB carried = carrier.getBoundingBox();
		LevelWith holding = withoutOpen(after);
		boolean hangs = !stands(carrier, carried, player.level()) && cobweb(carrier, player.level()) != null && cobweb(carrier, holding) == null;
		boolean falls = (hangs || stands(carrier, carried, player.level())) && !stands(carrier, carried, holding);
		return new BreakRules.Block(falls ? falling(after, carried, pos, true) : null, falls ? fall(player, carrier, holding, hangs) : null, buries, fluid,
			falling(after, player.getBoundingBox(), pos, false));
	}

	/**
	 * Design choice: a trapdoor or gate that is open once the block has changed counts as gone, because the body falls past it. Cost: an open
	 * trapdoor in the upper half of its block can still hold a player who stands right at its hinge, and that is taken for a fall, too.
	 */
	private static LevelWith withoutOpen(LevelWith after) {
		Map<BlockPos, BlockState> left = new HashMap<>(after.changes());
		left.replaceAll((_, state) -> state.getValueOrElse(BlockStateProperties.OPEN, false) ? Blocks.AIR.defaultBlockState() : state);
		return new LevelWith(after.level(), left);
	}

	/** Whether {@code placed} would hold at {@code pos} if these blocks were there. */
	public static boolean holds(Level level, Map<BlockPos, BlockState> there, BlockPos pos, BlockState placed) {
		return placed.canSurvive(new LevelWith(level, there), pos);
	}

	/**
	 * Whether {@link BreakRules} let the player break the block, if they can. Whether they can as well says {@link Tools}.
	 *
	 * @param careful as for {@link #of}
	 */
	public static boolean mayBreak(LocalPlayer player, BlockPos pos, boolean careful) {
		return !outside(player.level(), pos) && BreakRules.refusal(of(player, pos, careful)) == null;
	}

	/** Whether the place is above, below or beyond the border of the world, where vanilla lets no player change a block ({@code ServerLevel.mayInteract}). */
	public static boolean outside(Level level, BlockPos pos) {
		return level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos);
	}

	/**
	 * What the rules have to know about the place at {@code pos}.
	 *
	 * @param block   id of the block to place
	 * @param taken   whether vanilla does not replace what is there
	 * @param placed  the block as vanilla would put it there, or null if it would not
	 * @param jump    whether the player has to jump out of the place first
	 * @param jumping whether they do so already
	 * @param brink   the edge over which they have to lean out first, or null
	 * @param half    what keeps the other half of the block out, or null
	 */
	public static PlaceRules.Place place(LocalPlayer player, BlockPos pos, String block, boolean taken, BlockState placed, boolean jump,
			boolean jumping, Brink brink, PlaceRules.Half half) {
		AABB body = brink == null ? player.getBoundingBox() : wayOut(player, brink);
		AABB end = brink == null ? body : atEdge(player, brink);
		double top = placed == null ? 0 : pos.getY() + placed.getCollisionShape(player.level(), pos).max(Direction.Axis.Y);
		if (jump && placed != null) end = body.move(0, top - player.getY(), 0);
		LevelWith after = placed == null ? null : Collapse.after(player.level(), pos, placed);
		boolean falls = after != null && stands(player, body, player.level()) && !stands(player, end, after);
		return new PlaceRules.Place(block, taken ? id(player.level().getBlockState(pos)) : null,
			outside(player.level(), pos), placed != null && !jump,
			placed == null || !jump ? null : jumping ? new PlaceRules.Jump(true, true, null, null) : jump(player, pos, placed, top - player.getY()),
			brink == null || placed == null ? null : new PlaceRules.Lean(leansInto(player, body, end), top > end.minY && end.intersects(new AABB(pos).expandTowards(0, 1, 0))),
			placed != null && !jump && end.intersects(new AABB(pos)) && cell(player, placed, pos).kind() == Cell.Kind.HARMFUL ? id(placed) : null,
			!player.level().getEntities(player, new AABB(pos), entity -> entity.blocksBuilding).isEmpty(),
			falls ? falling(after, end, pos, true) : null, after == null ? null : fallsWhenPlaced(after, body, pos, placed), half);
	}

	/**
	 * What the rules have to know about a jump on the spot that brings {@code placed} at {@code pos}, with its top {@code rise} above
	 * the feet, below the player.
	 */
	private static PlaceRules.Jump jump(LocalPlayer player, BlockPos pos, BlockState placed, double rise) {
		double height = Body.jumpHeight(player.getJumpBoostPower());
		return new PlaceRules.Jump(Mth.floor(player.getX()) == pos.getX() && Mth.floor(player.getZ()) == pos.getZ(),
			player.onGround() && rise <= height, ceiling(player, rise, height), cell(player, placed, pos).top() == 0 ? id(placed) : null);
	}

	/** What {@code placed} would mean for walking at {@code pos}. */
	private static Cell cell(LocalPlayer player, BlockState placed, BlockPos pos) {
		return new LevelGrid(player).cell(placed, pos);
	}

	/**
	 * What a jump on the spot takes the body into, or null. The player sneaks while they jump, and stands up on the block that is
	 * {@code rise} above the feet.
	 */
	private static String ceiling(LocalPlayer player, double rise, double height) {
		AABB standing = standing(player);
		double jumping = height + player.getDimensions(Pose.CROUCHING).height();
		return inTheWay(player, standing.setMaxY(player.getY() + Math.max(rise + standing.getYsize(), jumping)));
	}

	/** Where the body can get when it leans out over that edge: with its other side still on the block. */
	private static AABB wayOut(LocalPlayer player, Brink brink) {
		AABB standing = standing(player);
		Direction out = brink.out();
		double middle = edge(brink.floor(), out) + out.getAxisDirection().getStep() * standing.getXsize() / 2;
		return standing.minmax(standing.move(Vec3.ZERO.with(out.getAxis(), middle - player.position().get(out.getAxis()))));
	}

	/** The edges of the blocks under the player over which they can lean out as they stand: there is nothing beside the block, and nothing in the way of the body. */
	public static Stream<Brink> brinks(LocalPlayer player) {
		LevelGrid grid = new LevelGrid(player);
		return BlockPos.betweenClosedStream(below(standing(player), player.maxUpStep())).map(BlockPos::immutable)
			.flatMap(floor -> Direction.Plane.HORIZONTAL.stream().map(out -> new Brink(floor, out)))
			.filter(brink -> grid.cell(pos(brink.beyond())).kind() == Cell.Kind.OPEN && atEdge(player, brink) != null
				&& leansInto(player, wayOut(player, brink), atEdge(player, brink)) == null);
	}

	/**
	 * The body of the player once they see the side of a block below them from over its edge, or null if it does not
	 * hold them there. It can be lower than their feet by a step, which they go down on the way, as from stone onto a slab or off a
	 * carpet.
	 */
	public static AABB atEdge(LocalPlayer player, Brink brink) {
		return atEdge(player, player.position(), brink);
	}

	/** The same for when they stand at {@code feet}. */
	public static AABB atEdge(LocalPlayer player, Vec3 feet, Brink brink) {
		BlockPos floor = brink.floor();
		Direction out = brink.out();
		AABB body = standing(player).move(feet.subtract(player.position()));
		float step = player.maxUpStep();
		VoxelShape shape = player.level().getBlockState(floor).getCollisionShape(player.level(), floor).move(floor);
		if (!Shapes.joinIsNotEmpty(shape, Shapes.create(below(body, step)), BooleanOp.AND)) return null;
		double middle = edge(floor, out) + out.getAxisDirection().getStep() * Edge.OUT;
		AABB over = body.move(Vec3.ZERO.with(out.getAxis(), middle - feet.get(out.getAxis())));
		double down = Shapes.collide(Direction.Axis.Y, over, player.level().getBlockCollisions(player, over.expandTowards(0, -step, 0)), -step);
		return down > -step ? over.move(0, down, 0) : null;
	}

	/** What the body gets into on the {@code way} to the edge or at its {@code end}, which can be lower, or null. */
	private static String leansInto(LocalPlayer player, AABB way, AABB end) {
		String into = inTheWay(player, way);
		return into != null ? into : inTheWay(player, end);
	}

	/** Where the side of a block's place is, on the axis of that side. */
	private static double edge(BlockPos pos, Direction side) {
		return pos.get(side.getAxis()) + (side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
	}

	/** The body of the player when they stand up. Whoever has just placed a block still sneaks, and is lower than that. */
	public static AABB standing(LocalPlayer player) {
		return player.getDimensions(Pose.STANDING).makeBoundingBox(player.position());
	}

	/** The first thing on the way that the body cannot pass or must not get into, such as lava, or null. */
	private static String inTheWay(LocalPlayer player, AABB way) {
		LevelGrid grid = new LevelGrid(player);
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
	private static String fallsWhenPlaced(LevelWith after, AABB body, BlockPos pos, BlockState placed) {
		if (comesDown(after, pos, placed) && inColumn(body, pos) && pos.getY() >= body.minY) return id(placed);
		return falling(after, body, pos, false);
	}

	/** Whether {@code placed} would not stay at {@code pos}, as sand without a block below, or on one that comes down because of it. */
	public static boolean comesDown(Level level, BlockPos pos, BlockState placed) {
		// What never falls is asked for much more often, and needs no look at what goes with it.
		return Collapse.falls(placed) && comesDown(Collapse.after(level, pos, placed), pos, placed);
	}

	private static boolean comesDown(LevelWith after, BlockPos pos, BlockState placed) {
		return Collapse.falls(placed) && !(placed.getBlock() instanceof SpeleothemBlock) && FallingBlock.isFree(after.getBlockState(pos.below()));
	}

	/** Whether some part of the body is right above the block, right below it, or in it. */
	private static boolean inColumn(AABB body, BlockPos pos) {
		return body.maxX > pos.getX() && body.minX < pos.getX() + 1 && body.maxZ > pos.getZ() && body.minZ < pos.getZ() + 1;
	}

	/** The block with this id, with or without {@code minecraft:}, or null if there is none. */
	public static Block block(String id) {
		Identifier identifier = Identifier.tryParse(id);
		return identifier == null ? null : BuiltInRegistries.BLOCK.getOptional(identifier).orElse(null);
	}

	/** The same position for the rules, which know nothing of Minecraft. */
	public static Pos pos(BlockPos pos) {
		return new Pos(pos.getX(), pos.getY(), pos.getZ());
	}

	/** And back again. */
	public static BlockPos at(Pos pos) {
		return new BlockPos(pos.x(), pos.y(), pos.z());
	}

	/** Block id without {@code minecraft:}. One of another mod keeps its namespace, so it is never taken for a vanilla block. */
	public static String id(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toShortString();
	}

	/** The block with all its properties, as in commands: {@code wheat[age=5]}. */
	public static String described(BlockState state) {
		return BlockStateParser.serialize(state).replaceFirst("^minecraft:", "");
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

	/**
	 * Id of the biome at the player's feet, or null while the world there is not loaded. Vanilla then takes it for plains
	 * ({@code ClientLevel.getUncachedBiome}).
	 */
	public static String biome(LocalPlayer player) {
		BlockPos feet = player.blockPosition();
		boolean loaded = player.level().getChunkSource().hasChunk(SectionPos.blockToSectionCoord(feet.getX()), SectionPos.blockToSectionCoord(feet.getZ()));
		return loaded ? Registered.id(player.level().getBiome(feet)) : null;
	}

	/** Such as {@code oak_log at 1,2,3}. */
	public static String name(BlockGetter level, BlockPos pos) {
		return id(level.getBlockState(pos)) + " at " + text(pos);
	}

	/** As positions are written in replies. */
	public static String text(BlockPos pos) {
		return Coords.block(pos.getX(), pos.getY(), pos.getZ());
	}

	/** Whether an empty bucket takes it: a source of water or lava. Vanilla: {@code LiquidBlock.pickupBlock}. */
	public static boolean isSource(BlockState state) {
		return state.getBlock() instanceof LiquidBlock && state.getFluidState().isSource();
	}

	/**
	 * Whether the water there carries along what floats in it. Vanilla: a source does so, too, with lower water beside it ({@code FlowingFluid.getFlow}).
	 */
	public static boolean flows(BlockGetter level, BlockPos water) {
		return level.getFluidState(water).getFlow(level, water).lengthSqr() > 0;
	}

	/** Whether there is only air, water or lava: the crosshair goes through them. */
	public static boolean nothing(Level level, BlockPos pos) {
		return level.getBlockState(pos).getShape(level, pos).isEmpty();
	}

	/**
	 * Water or lava in or beside one of the places that become empty when the block breaks, or null. Below something that comes off,
	 * such as a vine that hangs down to a pond, it does not matter: it does not flow up.
	 *
	 * @param careful whether it matters below the block itself
	 */
	private static String fluid(LevelWith after, BlockPos broken, boolean careful) {
		for (BlockPos pos : after.emptied()) {
			String found = name(after.level().getFluidState(pos));
			for (Direction side : Direction.values()) {
				if (found == null && (side != Direction.DOWN || careful && pos.equals(broken))) found = name(after.level().getFluidState(pos.relative(side)));
			}
			if (found != null) return found + " in or beside " + (pos.equals(broken) ? "it" : name(after.level(), pos));
		}
		return null;
	}

	/** The lava into which something falls straight down from {@code pos}, as {@code lava at 1,2,3}, or null. */
	public static String lavaBelow(Level level, BlockPos pos) {
		BlockPos at = pos.below();
		while (!level.isOutsideBuildHeight(at) && level.getFluidState(at).isEmpty() && level.getBlockState(at).getCollisionShape(level, at).isEmpty()) at = at.below();
		return level.getBlockState(at).is(Blocks.LAVA) ? name(level, at) : null;
	}

	/** Id of the water or lava, or null if there is none. */
	public static String name(FluidState fluid) {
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

	/** Whether a block holds up the player, or what they ride. */
	public static boolean stands(LocalPlayer player) {
		Entity carrier = player.getRootVehicle();
		return stands(carrier, carrier.getBoundingBox(), player.level());
	}

	/**
	 * Whether a block holds the entity up when its body is there. Vanilla ({@code Entity.collideWithShapes}): one that reaches higher than its
	 * feet, such as a trapdoor that opened beside it, does not.
	 */
	private static boolean stands(Entity entity, AABB body, CollisionGetter level) {
		return Shapes.collide(Direction.Axis.Y, body, level.getBlockCollisions(entity, below(body, JUST_BELOW)), -JUST_BELOW) > -JUST_BELOW;
	}

	/**
	 * The cobweb in which the player hangs, or what they ride, or null. Of several, the one nearest to the eyes, because a look out of one meets that first.
	 */
	public static BlockPos cobweb(LocalPlayer player) {
		return cobweb(player.getRootVehicle(), player.level());
	}

	/** Vanilla: whoever is in one sinks slowly ({@code WebBlock.entityInside}), but not a player who flies ({@code Player.makeStuckInBlock}). */
	private static BlockPos cobweb(Entity entity, BlockGetter level) {
		if (entity instanceof Player player && player.getAbilities().flying) return null;
		Vec3 eye = entity.getEyePosition();
		return BlockPos.betweenClosedStream(entity.getBoundingBox()).filter(pos -> level.getBlockState(pos).is(Blocks.COBWEB) && entity.getBoundingBox()
			.intersects(new AABB(pos))).map(BlockPos::immutable).min(Comparator.comparingDouble(pos -> new AABB(pos).distanceToSqr(eye))).orElse(null);
	}

	/** Not a part of the body: what that is in already, such as a gate that closed on the player, does not hold it. */
	private static AABB below(AABB body, double depth) {
		return body.setMinY(body.minY - depth).setMaxY(body.minY);
	}

	/** The places that become empty when the block breaks: its own, and those of the blocks that come down or off with it. */
	public static List<BlockPos> goesWith(Level level, BlockPos pos) {
		return goesWith(level, pos, left(level, pos));
	}

	/** The same when it becomes {@code changed} instead of breaking, without its own place. */
	public static List<BlockPos> goesWith(Level level, BlockPos pos, BlockState changed) {
		return Collapse.after(level, pos, changed).emptied();
	}

	/** Whether the block falls when nothing holds it. */
	public static boolean falls(BlockState state) {
		return Collapse.falls(state);
	}

	/** Id of the water that breaking the block leaves there, as ice does, or null. Vanilla: none in creative mode ({@code ServerPlayerGameMode.destroyBlock}). */
	public static String fluidLeft(Player player, BlockPos broken) {
		return player.hasInfiniteMaterials() ? null : name(left(player.level(), broken).getFluidState());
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

	/**
	 * What is bad about the fall of a player, or of what they ride, that has lost the floor, or null.
	 *
	 * @param hangs whether they hung in a cobweb rather than stood on a floor. Design choice: another one below catches them then, so that they can get out of
	 *              several, one after the other. Cost: none, they are stuck already.
	 */
	private static String fall(LocalPlayer player, Entity carrier, LevelWith after, boolean hangs) {
		AABB body = carrier.getBoundingBox();
		LevelGrid blocks = new LevelGrid(player);
		Grid left = (x, y, z) -> {
			BlockPos at = new BlockPos(x, y, z);
			BlockState changed = after.changes().get(at);
			Cell cell = changed == null ? blocks.cell(x, y, z) : blocks.cell(changed, at);
			return hangs && cell.kind() == Cell.Kind.COBWEB ? Cell.SOLID : cell;
		};
		int y = Mth.ceil(body.minY) - 1;
		List<Pos> floor = BlockPos.betweenClosedStream(Mth.floor(body.minX), y, Mth.floor(body.minZ), Mth.floor(body.maxX), y,
			Mth.floor(body.maxZ)).filter(pos -> inColumn(body, pos)).map(BlockSurroundings::pos).toList();
		return Fall.danger(left, floor, body.minY, pos -> name(after, at(pos)));
	}
}
