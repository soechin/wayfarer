package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Sight;
import wayfarer.client.world.Tools;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.TargetRules;

import java.util.List;

/**
 * Makes another block of the one in the place, as hoes, axes, shovels and honeycomb do. Vanilla ({@code BlockTransformer.transformBlock}):
 * which block a tool makes of which is data that the server tells the client ({@code data/minecraft/block_transformer}), so it is asked
 * here, too. The player has to sneak, because with a shield in the off hand vanilla would do nothing otherwise.
 */
record Transforming(Item item) implements Use {
	static boolean can(Item item) {
		return item instanceof HoneycombItem || new ItemStack(item).has(DataComponents.BLOCK_TRANSFORMER);
	}

	@Override
	public Aim aim(LocalPlayer player, BlockPos pos) {
		Vec3 eye = eyes(player);
		Sight sight = Sight.of(player, eye, pos);
		if (sight.aim() == null && sight.blocker() == null) return Aim.no(Sight.tooFar(player, pos));
		// Before what hides the block, because that is often what has to go from the ground, such as grass.
		List<Direction> sides = Direction.stream().filter(side -> changes(player.level(), pos, side)).toList();
		if (sides.isEmpty()) return Aim.no(nothingToDo(player, pos));
		ToolResult obstacle = sight.obstacle(player, pos);
		if (obstacle != null) return Aim.no(obstacle);
		ToolResult untouchable = sight.untouchable(player, pos);
		if (untouchable != null) return Aim.no(untouchable);
		if (sides.size() == Direction.values().length) return new Aim(sight.aim(), null);
		return sides.stream().flatMap(side -> Sight.side(player, eye, pos, side).stream()).findFirst().map(hit -> new Aim(hit.getLocation(), null))
			.orElseGet(() -> Aim.no(TargetRules.notFromBelow(Carried.id(item), BlockSurroundings.name(player.level(), pos))));
	}

	/** Whether a click on this side of the block at {@code pos} makes another one of it. */
	private boolean changes(Level level, BlockPos pos, Direction side) {
		// Vanilla has data for honeycomb, too, but only dispensers go by it.
		if (item instanceof HoneycombItem) return HoneycombItem.getWaxed(level.getBlockState(pos)).isPresent();
		return new ItemStack(item).get(DataComponents.BLOCK_TRANSFORMER).value().transforms().stream()
			.filter(change -> !change.disallowedFaces().contains(side))
			.anyMatch(change -> change.blockStateProvider().value().getOptionalState(level, level.getRandom(), pos) != null);
	}

	private ToolResult nothingToDo(LocalPlayer player, BlockPos pos) {
		BlockPos above = pos.above();
		boolean covered = isTurned(player.level().getBlockState(pos)) && !player.level().getBlockState(above).isAir();
		return TargetRules.transform(Carried.id(item), BlockSurroundings.name(player.level(), pos),
			covered ? BlockSurroundings.name(player.level(), above) : null,
			!BlockSurroundings.nothing(player.level(), above) && Tools.mayBreak(player, above));
	}

	/** Whether it is ground that the item turns when there is only air above. Vanilla: {@code hoe.json} and {@code shovel.json}. */
	private boolean isTurned(BlockState ground) {
		ItemStack stack = new ItemStack(item);
		return stack.is(ItemTags.HOES) && (ground.is(BlockTags.TURNS_INTO_FARMLAND) || ground.is(Blocks.COARSE_DIRT))
			|| stack.is(ItemTags.SHOVELS) && ground.is(BlockTags.TURNS_INTO_DIRT_PATH);
	}

	@Override
	public boolean press(LocalPlayer player, BlockPos pos) {
		BlockHitResult met = Sight.met(player, ClipContext.Fluid.NONE);
		if (met.getType() != HitResult.Type.BLOCK || !met.getBlockPos().equals(pos) || !changes(player.level(), pos, met.getDirection())) return false;
		((UseKey) Minecraft.getInstance()).wayfarer$use(pos, met.getDirection());
		return true;
	}

	/** {@inheritDoc} Vanilla: a hoe gets the roots out of the ground ({@code loot_table/till/rooted_dirt}). */
	@Override
	public boolean drops(Result result) {
		return new ItemStack(item).is(ItemTags.HOES) && result.before().is(Blocks.ROOTED_DIRT);
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		reply.put("now", BlockSurroundings.described(result.now())).put("left", new ItemStack(item).isStackable() ? Carried.count(player, item) : null);
	}
}
