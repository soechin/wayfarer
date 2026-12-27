package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.TargetRules;

/**
 * Clicks with a tool on a block that changes by itself then: a pumpkin is carved with shears, and a campfire goes out. Vanilla:
 * {@code useItemOn} of {@code PumpkinBlock} and {@code CampfireBlock}.
 */
record Reacting(Item item) implements OnTheBlock {
	static boolean reacts(Item item, BlockState state) {
		return item == Items.SHEARS ? state.is(Blocks.PUMPKIN) : new ItemStack(item).is(ItemTags.DOUSES_CAMPFIRES) && CampfireBlock.isLitCampfire(state);
	}

	@Override
	public boolean sneaks() {
		return false;
	}

	@Override
	public ToolResult refusal(LocalPlayer player, BlockPos pos) {
		return reacts(item, player.level().getBlockState(pos)) ? null
			: TargetRules.transform(Carried.id(item), BlockSurroundings.name(player.level(), pos), null, false);
	}

	/** {@inheritDoc} Vanilla: seeds come out of the pumpkin ({@code loot_table/carve/pumpkin}). */
	@Override
	public boolean drops(Result result) {
		return item == Items.SHEARS;
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		reply.put("now", BlockSurroundings.described(result.now()));
	}
}
