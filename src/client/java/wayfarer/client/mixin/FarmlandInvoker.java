package wayfarer.client.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmlandBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Asks vanilla which farmland stays wet. */
@Mixin(FarmlandBlock.class)
public interface FarmlandInvoker {
	/** Whether there is water near enough to the farmland at {@code pos}. */
	@Invoker("isNearWater")
	static boolean wayfarer$isNearWater(LevelReader level, BlockPos pos) {
		throw new AssertionError("the mixin puts its own code here");
	}
}
