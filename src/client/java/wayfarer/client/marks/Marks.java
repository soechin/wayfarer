package wayfarer.client.marks;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.PictureCamera;
import wayfarer.client.control.Watchable;
import wayfarer.core.marks.Lingering;
import wayfarer.core.nav.Way;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Shows in the world what the player is doing for the AI or against mobs, only for the player who watches, and only while it goes on. */
public final class Marks {
	private final Supplier<Watchable> watched;
	private final BooleanSupplier paused;
	private final WayMarks wayMarks = new WayMarks();
	private final WorkMarks workMarks = new WorkMarks();
	private final Lingering<Watchable.Work> lingering = new Lingering<>();
	/** Where the player is walking, or null. */
	private Way way;

	private Marks(Supplier<Watchable> watched, BooleanSupplier paused) {
		this.watched = watched;
		this.paused = paused;
	}

	/**
	 * @param watched says what the player is doing, or null
	 * @param paused  says whether the AI is paused
	 */
	public static void register(Supplier<Watchable> watched, BooleanSupplier paused) {
		Marks marks = new Marks(watched, paused);
		ClientTickEvents.END_CLIENT_TICK.register(marks::tick);
		LevelExtractionEvents.END_EXTRACTION.register(marks::follow);
		LevelRenderEvents.COLLECT_SUBMITS.register(marks::draw);
	}

	private void tick(Minecraft mc) {
		// The key that hides the HUD (F1) hides the marks, too.
		boolean hidden = mc.player == null || mc.gui.hud.isHidden();
		// Nothing lingers after a pause: the player has the world for themselves at once.
		if (hidden || paused.getAsBoolean()) lingering.clear();
		Watchable now = hidden ? null : watched.get();
		FoeMark.set(now == null ? null : now.foe());
		way = now == null ? null : now.way();
		Watchable.Work work = now == null ? null : now.work();
		workMarks.show(mc.level, lingering.show(work), work);
	}

	/** In every frame, so that the line on the floor moves along with the player as smoothly as they walk. */
	private void follow(LevelExtractionContext context) {
		Vec3 feet = way == null ? Vec3.ZERO : Minecraft.getInstance().player.getPosition(context.deltaTracker().getGameTimeDeltaPartialTick(false));
		wayMarks.show(way, feet, context.camera().position());
	}

	private void draw(LevelSubmitContext context) {
		if (PictureCamera.isAimed()) return;
		wayMarks.draw(context);
		workMarks.draw(context);
	}
}
