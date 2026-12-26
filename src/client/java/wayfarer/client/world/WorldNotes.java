package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.level.storage.LevelResource;
import wayfarer.core.notes.NotesNews;
import wayfarer.core.notes.ServerKey;
import wayfarer.notes.Notebook;
import wayfarer.notes.WorldFolder;

import java.util.OptionalInt;

/** Finds the notes of the world that the player is in. Client thread only; what it finds is read and written on others. */
public final class WorldNotes {
	private WorldNotes() {
	}

	/** Null where there is no {@link #folder}. */
	public static Notebook here(Minecraft mc) {
		WorldFolder folder = folder(mc);
		return folder == null ? null : new Notebook(folder);
	}

	/** Null on a server that the game knows nothing of: vanilla always does, but another mod can connect without telling. */
	private static WorldFolder folder(Minecraft mc) {
		if (mc.getSingleplayerServer() != null) return WorldFolder.ofSave(mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT));
		ServerData server = mc.getCurrentServer();
		return server == null ? null : WorldFolder.ofServer(mc.gameDirectory.toPath(), key(server));
	}

	/** A world on LAN whose address the player has typed in is {@code OTHER}, like every server that is not from a list of the game's own. */
	private static String key(ServerData server) {
		return switch (server.type()) {
			case LAN -> ServerKey.lan(server.name);
			case REALM -> ServerKey.realm(server.name);
			case OTHER -> {
				ServerAddress address = ServerAddress.parseString(server.ip);
				yield ServerKey.server(address.getHost(), address.getPort());
			}
		};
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
