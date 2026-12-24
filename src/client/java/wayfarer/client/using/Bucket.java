package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.SneakInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Sight;
import wayfarer.core.placing.PlaceRules;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.BucketRules;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Takes water or lava with a bucket, or pours it. */
record Bucket(BucketItem bucket) implements Use {
	/**
	 * Derived: how far from water that flows its source is looked for. Vanilla: it loses 1 of its {@link FluidState#AMOUNT_FULL} with each
	 * block to a side, or more ({@code FlowingFluid.getDropOff}). Cost: the source of water that has come down before can be farther.
	 */
	private static final int FLOW = FluidState.AMOUNT_FULL - 1;
	/** Design choice: how many sources an error names, so that there is a choice. Cost: of a lake the AI hears only of this shore. */
	private static final int SOURCES = 3;

	@Override
	public Aim aim(LocalPlayer player, BlockPos pos) {
		return bucket == Items.BUCKET ? take(player, pos) : pour(player, pos);
	}

	/**
	 * {@inheritDoc} Vanilla: a bucket looks for its target by itself, so the crosshair does not matter. The server does so again, and from
	 * higher eyes it would meet a place farther away.
	 */
	@Override
	public boolean press(LocalPlayer player, BlockPos pos) {
		if (!SneakInput.lowered(player)) return false;
		BlockHitResult met = Sight.met(player, bucket.getFluidContext());
		boolean meets = bucket == Items.BUCKET ? met.getType() == HitResult.Type.BLOCK && met.getBlockPos().equals(pos) : Beside.leadsTo(pos, met);
		if (meets) ((UseKey) Minecraft.getInstance()).wayfarer$useInHand();
		return meets;
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		FluidState fluid = result.now().getFluidState();
		Item after = after(result.before());
		// Water in lichen is what matters, and not the lichen.
		reply.put("now", fluid.isEmpty() ? BlockSurroundings.id(result.now()) : BlockSurroundings.name(fluid))
			// In creative mode a full bucket stays full.
			.put("carry", Carried.count(player, after) == 0 ? null : Carried.id(after));
	}

	/** What the bucket is afterwards, when it has been used on a place that was {@code before}. */
	private Item after(BlockState before) {
		return bucket != Items.BUCKET ? Items.BUCKET : before.is(Blocks.LAVA) ? Items.LAVA_BUCKET : Items.WATER_BUCKET;
	}

	private Aim take(LocalPlayer player, BlockPos pos) {
		Vec3 eye = SneakInput.eyes(player);
		BlockState there = player.level().getBlockState(pos);
		boolean source = BlockSurroundings.isSource(there);
		Sight sight = source ? Sight.ofSource(player, eye, pos) : Sight.of(player, eye, pos);
		ToolResult obstacle = sight.obstacle(player, pos);
		if (obstacle != null) return Aim.no(obstacle);
		if (!source) {
			boolean flows = there.getBlock() instanceof LiquidBlock;
			return Aim.no(BucketRules.noSource(BlockSurroundings.name(player.level(), pos), flows, sources(player, eye, pos, flows ? there : null)));
		}
		if (sight.aim() == null) return Aim.no(Sight.tooFar(player, pos));
		ToolResult refused = Beside.refusal(player, pos, Beside.place(player, pos, false, Blocks.AIR.defaultBlockState(), true));
		if (refused != null) return Aim.no(refused);
		ToolResult noRoom = noRoom(player, after(there));
		return noRoom != null ? Aim.no(noRoom) : new Aim(sight.aim(), null);
	}

	/** Why the player cannot fill an empty bucket, or null. A single one is changed for the full one, but of a stack, one more slot is needed. */
	static ToolResult noRoom(LocalPlayer player, Item full) {
		ItemStack empty = player.getInventory().getItem(Carried.slot(player, stack -> stack.is(Items.BUCKET)));
		if (empty.getCount() == 1 || Carried.tooMuch(player, Stream.of(new ItemStack(full))) == null) return null;
		return ToolResult.error(ErrorCode.NOT_USED, "there is no room for " + Carried.id(full) + " in the inventory",
			"place or use up something you carry first");
	}

	/**
	 * The sources that the player sees near {@code pos}, nearest to it first.
	 *
	 * @param like of the same as this, or null for water and lava
	 */
	private static List<String> sources(LocalPlayer player, Vec3 eye, BlockPos pos, BlockState like) {
		Set<BlockPos> seen = new LinkedHashSet<>();
		for (BlockPos near : BlockPos.withinBoxByManhattanDistance(pos, FLOW, FLOW, FLOW)) {
			BlockState state = player.level().getBlockState(near);
			if (!BlockSurroundings.isSource(state) || like != null && !state.is(like.getBlock())) continue;
			BlockPos source = Sight.source(player, eye, near);
			if (source != null && seen.add(source) && seen.size() == SOURCES) break;
		}
		return seen.stream().map(source -> BlockSurroundings.name(player.level(), source)).toList();
	}

	private Aim pour(LocalPlayer player, BlockPos pos) {
		FluidState poured = bucket.getContent().defaultFluidState();
		String fluid = BlockSurroundings.name(poured);
		ToolResult evaporates = BucketRules.evaporates(fluid,
			player.level().environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos));
		if (evaporates != null) return Aim.no(evaporates);
		Vec3 eye = SneakInput.eyes(player);
		BlockHitResult side = Beside.side(player, eye, pos, _ -> true);
		ToolResult hidden = Sight.hidden(player, eye, pos, side != null);
		if (hidden != null) return Aim.no(hidden);
		BlockState there = player.level().getBlockState(pos);
		// Vanilla would wash off a torch or a crop, too. Design choice: what a block does not replace, water does not either.
		PlaceRules.Place place = Beside.place(player, pos, !there.canBeReplaced(), poured.createLegacyBlock(), true);
		ToolResult refused = Beside.refusal(player, pos, place);
		if (refused != null) return Aim.no(refused);
		FluidState now = there.getFluidState();
		ToolResult rule = BucketRules.pour(fluid, now.isSource() ? BlockSurroundings.name(now) : null, hardens(player.level(), pos));
		if (rule != null) return Aim.no(rule);
		// Vanilla: a click on what is there, such as snow, pours beside it.
		if (side == null) {
			return Aim.no(ToolResult.error(ErrorCode.CANNOT_REACH, BlockSurroundings.name(player.level(), pos) + " covers what the " + fluid
				+ " would be poured against", "break it first, or pick another place"));
		}
		// Lava turns into a block, which must not bury anyone.
		boolean buries = bucket.getContent() == Fluids.LAVA && place.mobInside();
		return new Aim(buries ? null : side.getLocation(), null);
	}

	/** Whether lava becomes obsidian there at once. Vanilla: {@code LiquidBlock.shouldSpreadLiquid}. */
	private static boolean hardens(Level level, BlockPos pos) {
		return LiquidBlock.POSSIBLE_FLOW_DIRECTIONS.stream()
			.anyMatch(way -> level.getFluidState(pos.relative(way.getOpposite())).getType() instanceof WaterFluid);
	}
}
