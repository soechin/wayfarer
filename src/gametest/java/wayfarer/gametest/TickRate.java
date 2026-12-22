package wayfarer.gametest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.SharedConstants;

/**
 * Runs the game tests faster than real time. The server gets a higher tick rate, like {@code /tick rate}; the mixins make
 * the client follow, one tick for each server tick. {@code ./gradlew runClientGameTest -PtestTickRate=20} runs at normal
 * speed. Anything timed in real time, such as an MCP call, takes more ticks when sped up.
 */
public final class TickRate implements ClientModInitializer {
	/** Ticks per second, set by build.gradle. */
	private static final int RATE = Integer.getInteger("wayfarer.test.tickRate", SharedConstants.TICKS_PER_SECOND);

	/** Whether the tests run faster than the normal game. */
	public static boolean fast() {
		return RATE > SharedConstants.TICKS_PER_SECOND;
	}

	@Override
	public void onInitializeClient() {
		if (!fast()) return;
		ServerLifecycleEvents.SERVER_STARTED.register(server -> server.tickRateManager().setTickRate(RATE));
	}
}
