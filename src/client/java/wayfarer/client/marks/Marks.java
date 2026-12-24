package wayfarer.client.marks;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import wayfarer.client.control.Watchable;

import java.util.function.Supplier;

/** Shows in the world what the player is doing for the AI or against mobs, only for the player who watches, and only while it goes on. */
public final class Marks {
	/** How many game ticks after the end the last mark is gone. */
	public static final int LIFETIME = WayMarks.LIFETIME;

	private final Supplier<Watchable> watched;
	private final WayMarks way = new WayMarks();
	private final WorkMarks work = new WorkMarks();

	private Marks(Supplier<Watchable> watched) {
		this.watched = watched;
	}

	/** @param watched says what the player is doing, or null */
	public static void register(Supplier<Watchable> watched) {
		Marks marks = new Marks(watched);
		ClientTickEvents.END_CLIENT_TICK.register(marks::tick);
		LevelRenderEvents.COLLECT_SUBMITS.register(marks.work::draw);
	}

	private void tick(Minecraft mc) {
		// The key that hides the HUD (F1) hides the marks, too.
		Watchable now = mc.player == null || mc.gui.hud.isHidden() ? null : watched.get();
		FoeMark.set(now == null ? null : now.foe());
		work.show(mc.level, now == null ? null : now.work());
		// Particles stand still then, and would pile up.
		if (now == null || mc.isPaused() || !mc.level.tickRateManager().runsNormally()) return;
		work.light();
		if (now.way() != null) way.light(mc, now.way());
	}
}
