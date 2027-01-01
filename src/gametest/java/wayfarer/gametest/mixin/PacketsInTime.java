package wayfarer.gametest.mixin;

import net.fabricmc.fabric.impl.client.gametest.threading.ThreadingImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.gametest.Delivery;

/**
 * Lets what the server and the client send arrive before the next tick, so that it takes the same number of ticks every time. The test framework makes
 * the two take turns, but threads of their own carry the packets. At normal speed they have most of 50 ms for that. With ticks of a millisecond or two
 * on a busy computer, a packet now and then came a tick late, and scenes in which the order matters failed. See {@link PacketsInTurn} for those that came a
 * tick early.
 */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(ThreadingImpl.class)
public abstract class PacketsInTime {
	/** Before a tick: the server hears of all that the client has sent, and handles it. */
	@Inject(method = "runTick", at = @At("HEAD"))
	private static void wayfarer$tellServer(CallbackInfo ci) {
		Delivery.toServer();
	}

	/** After a tick: the client hears of all that the server has sent, and handles it before the test looks. */
	@Inject(method = "runTick", at = @At("RETURN"))
	private static void wayfarer$tellClient(CallbackInfo ci) {
		Delivery.toClient();
	}
}
