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

/** Takes water or lava with a bucket, or pours it. */
record Bucket(BucketItem bucket) implements Use {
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
		if (bucket == Items.BUCKET) return Taking.press(player, pos);
		if (!SneakInput.lowered(player) || !Beside.leadsTo(pos, Sight.met(player, bucket.getFluidContext()))) return false;
		((UseKey) Minecraft.getInstance()).wayfarer$useInHand();
		return true;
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
		Aim aim = Taking.aim(player, pos, Items.BUCKET);
		if (aim.at() == null) return aim;
		ToolResult refused = Beside.refusal(player, pos, Beside.place(player, pos, false, Blocks.AIR.defaultBlockState(), true));
		if (refused != null) return Aim.no(refused);
		ToolResult noRoom = Taking.noRoom(player, Items.BUCKET, new ItemStack(after(player.level().getBlockState(pos))));
		return noRoom != null ? Aim.no(noRoom) : aim;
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
