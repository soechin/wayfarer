package wayfarer.client.mixin;

import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Asks vanilla which blocks burn. */
@Mixin(FireBlock.class)
public interface FireBlockInvoker {
	/** Whether fire beside the block can burn it. */
	@Invoker("canBurn")
	boolean wayfarer$canBurn(BlockState state);
}
