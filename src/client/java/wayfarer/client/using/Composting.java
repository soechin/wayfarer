package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.TargetRules;
import wayfarer.core.using.UseRules;

/**
 * Puts a plant into a composter, or takes the bone meal out of a full one, which a player does with whatever they have in hand. Vanilla:
 * {@code ComposterBlock.useItemOn} and {@code useWithoutItem}.
 */
record Composting(Item item) implements OnTheBlock {
	static boolean isAt(BlockState state) {
		return state.is(Blocks.COMPOSTER);
	}

	@Override
	public boolean sneaks() {
		return false;
	}

	@Override
	public ToolResult refusal(LocalPlayer player, BlockPos pos) {
		BlockState state = player.level().getBlockState(pos);
		boolean full = isAt(state) && level(state) >= ComposterBlock.MAX_LEVEL;
		return TargetRules.composter(Carried.id(item), BlockSurroundings.name(player.level(), pos),
			full || isAt(state) && new ItemStack(item).has(DataComponents.COMPOSTABLE));
	}

	/** {@inheritDoc} Vanilla: once the last plant is in, it takes a second until there is bone meal, and until then a click does nothing. */
	@Override
	public Aim aim(LocalPlayer player, BlockPos pos) {
		Aim aim = OnTheBlock.super.aim(player, pos);
		return aim.at() != null && level(player.level().getBlockState(pos)) == ComposterBlock.MAX_LEVEL ? new Aim(null, null) : aim;
	}

	/** {@inheritDoc} Vanilla: a plant is used up also when by chance it does not fill the composter any further. */
	@Override
	public boolean worked(Result result) {
		return OnTheBlock.super.worked(result) || result.usedUp();
	}

	/** {@inheritDoc} Once it is full, another click would take the bone meal out. */
	@Override
	public boolean goesOn(Result result) {
		return !drops(result) && isAt(result.now()) && level(result.now()) < ComposterBlock.MAX_LEVEL;
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		reply.put("now", BlockSurroundings.described(result.now())).put("changed", result.changed() ? null : false)
			.put("left", drops(result) ? null : Carried.count(player, item)).quote("hint", result.changed() ? null : UseRules.unchanged(BlockSurroundings.id(result.now())));
	}

	/** {@inheritDoc} That is the bone meal, when it was full. */
	@Override
	public boolean drops(Result result) {
		return level(result.before()) == ComposterBlock.READY;
	}

	private static int level(BlockState composter) {
		return composter.getValue(ComposterBlock.LEVEL);
	}
}
