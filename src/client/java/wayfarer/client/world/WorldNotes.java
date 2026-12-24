package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import wayfarer.core.notes.NotesNews;
import wayfarer.notes.Notebook;

import java.util.OptionalInt;

/** Finds the notes of the world that the player is in. Client thread only; what it finds is read and written on others. */
public final class WorldNotes {
	private WorldNotes() {
	}

	/** Null on a server, because the world is not on this computer. */
	public static Notebook here(Minecraft mc) {
		return mc.getSingleplayerServer() == null ? null : new Notebook(mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT));
	}

	/** Tells {@code news} when the player enters or leaves a world. */
	public static void register(NotesNews news) {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null) {
				news.forget();
			} else if (!news.inWorld()) {
				Notebook notes = here(mc);
				news.enter(notes == null ? () -> OptionalInt.of(0) : notes::count);
			}
		});
	}
}
