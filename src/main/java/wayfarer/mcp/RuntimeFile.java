package wayfarer.mcp;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Optional;

/**
 * Writes the MCP port and token to {@code runtime.json} (mode 0600) so the AI side can find the running game.
 */
public final class RuntimeFile {
	public static final String NAME = "runtime.json";

	private RuntimeFile() {
	}

	public static final String HOME_PROPERTY = "wayfarer.home";

	/**
	 * The folder set by {@code -Dwayfarer.home}, or empty when it is not set.
	 * There is no default, so the token is never written to a folder that the user did not choose.
	 */
	public static Optional<Path> home() {
		String home = System.getProperty(HOME_PROPERTY);
		return home == null || home.isBlank() ? Optional.empty() : Optional.of(Path.of(home));
	}

	public static synchronized Path write(Path home, int port, String token) throws IOException {
		Files.createDirectories(home);
		JsonObject o = new JsonObject();
		o.addProperty("port", port);
		o.addProperty("token", token);
		o.addProperty("url", "http://127.0.0.1:" + port + "/mcp");
		o.addProperty("pid", ProcessHandle.current().pid());
		byte[] bytes = new GsonBuilder().setPrettyPrinting().create().toJson(o).getBytes(StandardCharsets.UTF_8);

		Path target = home.resolve(NAME);
		try (var channel = lockChannel(home); var _ = channel.lock()) {
			boolean posix = home.getFileSystem().supportedFileAttributeViews().contains("posix");
			Path tmp = posix ? Files.createTempFile(home, "runtime-", ".tmp",
				PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
				: Files.createTempFile(home, "runtime-", ".tmp");
			try {
				Files.write(tmp, bytes);
				try {
					Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
				} catch (AtomicMoveNotSupportedException e) {
					Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
				}
			} finally {
				Files.deleteIfExists(tmp);
			}
		}
		return target;
	}

	/** Removes the file only if this process with this token still owns it; a newer game may have replaced it. */
	public static synchronized void delete(Path home, String token) {
		Path target = home.resolve(NAME);
		if (!Files.isRegularFile(target)) return;
		try (var channel = lockChannel(home); var _ = channel.lock()) {
			var parsed = JsonParser.parseString(Files.readString(target, StandardCharsets.UTF_8));
			if (!parsed.isJsonObject()) return;
			var info = parsed.getAsJsonObject();
			if (new JsonPrimitive(ProcessHandle.current().pid()).equals(info.get("pid"))
				&& new JsonPrimitive(token).equals(info.get("token"))) {
				Files.deleteIfExists(target);
			}
		} catch (IOException | JsonParseException ignored) {
			// Cleanup on exit may fail; the next start overwrites the file anyway.
		}
	}

	private static FileChannel lockChannel(Path home) throws IOException {
		// The lock file stays at one path so two processes always lock the same file.
		return FileChannel.open(home.resolve("runtime.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
	}
}
