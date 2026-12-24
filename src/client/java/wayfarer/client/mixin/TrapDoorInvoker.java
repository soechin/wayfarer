package wayfarer.client.mixin;

import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Tells what a trapdoor is made of, which vanilla keeps to itself, unlike for a door. */
@Mixin(TrapDoorBlock.class)
public interface TrapDoorInvoker {
	/** It says, among other things, whether the trapdoor opens by hand. */
	@Invoker("getType")
	BlockSetType wayfarer$type();
}
