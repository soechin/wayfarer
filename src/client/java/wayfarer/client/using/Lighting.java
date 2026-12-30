package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.placing.PlaceRules;
import wayfarer.core.using.FireRules;

/**
 * Lights what burns by itself: a campfire, a candle, or the one on a cake. Vanilla: {@code FlintAndSteelItem.useOn}. That fire stays where it is, but a campfire
 * burns whoever is in it ({@code CampfireBlock.entityInside}).
 */
record Lighting() implements OnTheBlock {
	/** Whether the item is meant for the block itself, and not for the empty place beside it. */
	static boolean isFor(Item item, BlockState there) {
		return item == Items.FLINT_AND_STEEL && (there.getBlock() instanceof CampfireBlock || there.getBlock() instanceof AbstractCandleBlock);
	}

	@Override
	public ToolResult refusal(LocalPlayer player, BlockPos pos) {
		BlockState there = player.level().getBlockState(pos);
		return FireRules.itself(BlockSurroundings.name(player.level(), pos), there.getValue(BlockStateProperties.LIT),
			there.getValueOrElse(BlockStateProperties.WATERLOGGED, false), PlaceRules.refusal(lit(player, pos)));
	}

	/** {@inheritDoc} A mob that would burn in it can go away again. */
	@Override
	public Aim aim(LocalPlayer player, BlockPos pos) {
		Aim aim = OnTheBlock.super.aim(player, pos);
		boolean burnsSomeone = player.level().getBlockState(pos).getBlock() instanceof CampfireBlock && lit(player, pos).mobInside();
		return aim.at() != null && burnsSomeone ? new Aim(null, null) : aim;
	}

	private static PlaceRules.Place lit(LocalPlayer player, BlockPos pos) {
		return Beside.place(player, pos, false, player.level().getBlockState(pos).setValue(BlockStateProperties.LIT, true), true);
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		reply.put("now", BlockSurroundings.described(result.now()));
	}
}
