package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.TallFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.TargetRules;
import wayfarer.core.using.UseRules;

/** Makes a plant grow, or grass and flowers on a grass block. */
record BoneMeal() implements OnTheBlock {
	@Override
	public ToolResult refusal(LocalPlayer player, BlockPos pos) {
		BlockState state = player.level().getBlockState(pos);
		Block block = state.getBlock();
		boolean grows = onlyServerKnows(block) || block instanceof BonemealableBlock plant
			&& plant.isValidBonemealTarget(player.level(), pos, state, BonemealSource.INTERACTION);
		return TargetRules.boneMeal(BlockSurroundings.name(player.level(), pos), block instanceof BonemealableBlock, grows);
	}

	/** Vanilla: {@code isValidBonemealTarget} of these is always false on the client. Of the saplings, only {@code MangrovePropaguleBlock} tells it there, too. */
	private static boolean onlyServerKnows(Block block) {
		return block instanceof SaplingBlock && !(block instanceof MangrovePropaguleBlock) || block instanceof AzaleaBlock || block instanceof MushroomBlock;
	}

	/**
	 * {@inheritDoc} Vanilla ({@code BoneMealItem.growCrop}): it is used up also when by chance nothing grows, and a grass block stays as it
	 * is while things grow on and around it.
	 */
	@Override
	public boolean worked(Result result) {
		return OnTheBlock.super.worked(result) || result.usedUp();
	}

	/** {@inheritDoc} Vanilla ({@code TreeGrower}): these two have no tree that grows from a single sapling. */
	@Override
	public ToolResult nothing(String doing) {
		return ToolResult.error(ErrorCode.NOT_USED, "nothing came of " + doing + ", and none was used up; the server may not allow it here",
			"for dark_oak_sapling and pale_oak_sapling, plant four in a square first; for anything else, use it on another plant");
	}

	/** {@inheritDoc} Vanilla: a tall flower drops another one ({@link TallFlowerBlock#performBonemeal}). */
	@Override
	public boolean drops(Result result) {
		return result.before().getBlock() instanceof TallFlowerBlock;
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		reply.put("now", BlockSurroundings.described(result.now())).put("changed", result.changed() ? null : false)
			.put("left", Carried.count(player, Items.BONE_MEAL)).quote("hint", result.changed() ? null : UseRules.unchanged(BlockSurroundings.id(result.now())));
	}
}
