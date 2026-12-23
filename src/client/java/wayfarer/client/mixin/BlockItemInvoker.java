package wayfarer.client.mixin;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Asks vanilla what a click would place, without placing it. */
@Mixin(BlockItem.class)
public interface BlockItemInvoker {
	/** The block as it would be placed, or null if it does not hold there or something is in the way. */
	@Invoker("getPlacementState")
	BlockState wayfarer$placementState(BlockPlaceContext context);
}
