package wayfarer.core.notes;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

/**
 * Tells the worlds on servers apart by what the player sees before joining, because a server does not say which world it has. Each has a key
 * that is the same the next time and can be the name of a folder on every system, whatever is in the name of the world.
 */
public final class ServerKey {
	private ServerKey() {
	}

	/**
	 * A world that somebody has opened to LAN. Its address is left out, because the port is another one each time it is opened. So two worlds
	 * with the same name of the same player have one key.
	 *
	 * @param name what the list of servers shows: the name of the player who opened it and that of the world
	 */
	public static String lan(String name) {
		return "lan-" + hash(name);
	}

	/**
	 * A Realm. Its address is left out, too: the player never sees it, and the game asks for it anew before it joins.
	 *
	 * @param name what the list of Realms shows
	 */
	public static String realm(String name) {
		return "realm-" + hash(name);
	}

	/** Any other server. The player can give it any name in the list, so only the address counts, with capital letters or without. */
	public static String server(String host, int port) {
		return "server-" + hash(host.toLowerCase(Locale.ROOT) + ":" + port);
	}

	/** Always the same letters and digits for the same text, and others for another one. */
	private static String hash(String text) {
		return UUID.nameUUIDFromBytes(text.getBytes(StandardCharsets.UTF_8)).toString();
	}
}
