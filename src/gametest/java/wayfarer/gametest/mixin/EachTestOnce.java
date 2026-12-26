package wayfarer.gametest.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.impl.client.gametest.FabricClientGameTestRunner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wayfarer.gametest.SharedTests;

/** Leaves out the tests that are not this game's to run. The test framework can only choose by mod. */
@Mixin(FabricClientGameTestRunner.class)
public abstract class EachTestOnce {
	@SuppressWarnings("unused") // Mixin calls it
	@WrapOperation(method = "lambda$start$0", at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/api/client/gametest/v1/FabricClientGameTest;"
		+ "runTest(Lnet/fabricmc/fabric/api/client/gametest/v1/context/ClientGameTestContext;)V"))
	private static void wayfarer$run(FabricClientGameTest test, ClientGameTestContext ctx, Operation<Void> original) {
		if (SharedTests.takes(test.getClass().getSimpleName())) original.call(test, ctx);
	}
}
