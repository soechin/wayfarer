package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemsAround;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.HoneyRules;

/**
 * Takes honey out of a beehive or a bee nest into a bottle, or honeycomb with shears. Vanilla: {@code BeehiveBlock.useItemOn}. Without smoke that angers all bees in
 * it and around it. Whether there are any in it, the server does not tell the client.
 */
record Harvesting(Item item) implements OnTheBlock {
	static boolean isFor(Item item, BlockState there) {
		return there.getBlock() instanceof BeehiveBlock && (item == Items.GLASS_BOTTLE || item == Items.SHEARS);
	}

	@Override
	public boolean sneaks() {
		return false;
	}

	@Override
	public ToolResult refusal(LocalPlayer player, BlockPos pos) {
		BlockState there = player.level().getBlockState(pos);
		ToolResult rule = HoneyRules.refusal(Carried.id(item), BlockSurroundings.name(player.level(), pos),
			isFor(item, there) ? there.getValue(BeehiveBlock.HONEY_LEVEL) : null, CampfireBlock.isSmokeyPos(player.level(), pos));
		return rule != null || item == Items.SHEARS ? rule : Taking.noRoom(player, Items.GLASS_BOTTLE, new ItemStack(Items.HONEY_BOTTLE));
	}

	/** {@inheritDoc} Vanilla: the honeycomb drops ({@code loot_table/harvest/beehive}), and the honey comes into the hand. */
	@Override
	public boolean drops(Result result) {
		return item == Items.SHEARS;
	}

	/** {@inheritDoc} It starts in the middle of the block, which stays there. */
	@Override
	public AABB area(BlockPos pos) {
		return ItemsAround.areaOutOf(pos);
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		reply.put("now", BlockSurroundings.described(result.now()));
		if (item == Items.GLASS_BOTTLE) reply.put("carry", Carried.id(Items.HONEY_BOTTLE)).put("left", Carried.count(player, item));
	}
}
