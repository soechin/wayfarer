package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.SneakInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Sight;
import wayfarer.core.items.Room;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.BucketRules;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** What an empty bucket and a glass bottle have in common: a source to take from, and room for what is full then. Client thread only. */
final class Taking {
	/**
	 * Derived: how far from water that flows its source is looked for. Vanilla: it loses 1 of its {@link FluidState#AMOUNT_FULL} with each
	 * block to a side, or more ({@code FlowingFluid.getDropOff}). Cost: the source of water that has come down before can be farther.
	 */
	private static final int FLOW = FluidState.AMOUNT_FULL - 1;
	/** Design choice: how many sources an error names, so that there is a choice. Cost: of a lake the AI hears only of this shore. */
	private static final int SOURCES = 3;

	private Taking() {
	}

	/** Where to look to take from the source at {@code pos}, or why that is not possible. A bucket takes lava, too, and a bottle does not. */
	static Use.Aim aim(LocalPlayer player, BlockPos pos, Item empty) {
		Vec3 eye = SneakInput.eyes(player);
		BlockState there = player.level().getBlockState(pos);
		boolean source = isSourceFor(empty, there);
		Sight sight = source ? Sight.ofSource(player, eye, pos) : Sight.of(player, eye, pos);
		ToolResult obstacle = sight.obstacle(player, pos);
		if (obstacle != null) return Use.Aim.no(obstacle);
		if (!source) {
			boolean flows = takes(empty, there);
			return Use.Aim.no(BucketRules.noSource(Carried.id(empty), BlockSurroundings.name(player.level(), pos), flows,
				sources(player, eye, pos, empty, flows ? there : null)));
		}
		ToolResult untouchable = sight.untouchable(player, pos);
		return untouchable != null ? Use.Aim.no(untouchable) : new Use.Aim(sight.aim(), null);
	}

	private static boolean isSourceFor(Item empty, BlockState state) {
		return takes(empty, state) && BlockSurroundings.isSource(state);
	}

	/** Whether it is a liquid that the item takes, though perhaps no source. */
	private static boolean takes(Item empty, BlockState state) {
		return state.getBlock() instanceof LiquidBlock && (empty == Items.BUCKET || state.is(Blocks.WATER));
	}

	/**
	 * The sources that the player sees near {@code pos}, nearest to it first.
	 *
	 * @param like of the same as this, or null for all that the item takes
	 */
	private static List<String> sources(LocalPlayer player, Vec3 eye, BlockPos pos, Item empty, BlockState like) {
		Set<BlockPos> seen = new LinkedHashSet<>();
		for (BlockPos near : BlockPos.withinBoxByManhattanDistance(pos, FLOW, FLOW, FLOW)) {
			BlockState state = player.level().getBlockState(near);
			if (!isSourceFor(empty, state) || like != null && !state.is(like.getBlock())) continue;
			BlockPos source = Sight.source(player, eye, near);
			if (source != null && seen.add(source) && seen.size() == SOURCES) break;
		}
		return seen.stream().map(source -> BlockSurroundings.name(player.level(), source)).toList();
	}

	/**
	 * Uses the item in hand in the coming tick if it takes from {@code pos} then; answers whether it does. Vanilla: it looks for its target
	 * by itself, so the crosshair does not matter. The server does so again, and from higher eyes it would meet a place farther away.
	 */
	static boolean press(LocalPlayer player, BlockPos pos) {
		BlockHitResult met = Sight.met(player, ClipContext.Fluid.SOURCE_ONLY);
		if (!SneakInput.lowered(player) || met.getType() != HitResult.Type.BLOCK || !met.getBlockPos().equals(pos)) return false;
		((UseKey) Minecraft.getInstance()).wayfarer$useInHand();
		return true;
	}

	/** Why the player cannot fill an empty one, or null. A single one is changed for the full one, but of a stack, one more slot is needed. */
	static ToolResult noRoom(LocalPlayer player, Item empty, ItemStack full) {
		ItemStack stack = player.getInventory().getItem(Carried.slot(player, one -> one.is(empty)));
		if (stack.getCount() == 1 || Carried.tooMuch(player, Stream.of(full)) == null) return null;
		return ToolResult.error(ErrorCode.NOT_USED, "there is no room for " + Carried.id(full.getItem()) + " in the inventory", Room.MAKE);
	}
}
