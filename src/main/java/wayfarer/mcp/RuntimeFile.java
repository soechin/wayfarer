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
import java.time.Instant;
import java.util.Optional;

/**
 * Writes the MCP port and token to {@code runtime.json} (mode 0600) so the AI side can find the running game.
 */
public final class RuntimeFile {
	public static final String NAME = "runtime.json";

	public static final String HOME_PROPERTY = "wayfarer.home";

	/** When the process of the game began, because another one can have its number once it is gone. */
	private static final String STARTED = "started";

	/**
	 * The folder set by {@code -Dwayfarer.home}, or empty when it is not set.
	 * There is no default, so the token is never written to a folder that the user did not choose.
	 */
	public static Optional<Path> home() {
		String home = System.getProperty(HOME_PROPERTY);
		return home == null || home.isBlank() ? Optional.empty() : Optional.of(Path.of(home));
	}

	private final Path home;
	private final String token;
	/** What was in the file before, or null when there was none. */
	private final byte[] before;

	private RuntimeFile(Path home, String token, byte[] before) {
		this.home = home;
		this.token = token;
		this.before = before;
	}

	/** Writes it for this game, in place of that of a game that was started before. */
	public static RuntimeFile write(Path home, int port, String token) throws IOException {
		Files.createDirectories(home);
		JsonObject o = new JsonObject();
		o.addProperty("port", port);
		o.addProperty("token", token);
		o.addProperty("url", "http://127.0.0.1:" + port + "/mcp");
		o.addProperty("pid", ProcessHandle.current().pid());
		o.addProperty(STARTED, started(ProcessHandle.current()));

		Path target = home.resolve(NAME);
		try (var channel = lockChannel(home); var _ = channel.lock()) {
			byte[] before = Files.isRegularFile(target) ? Files.readAllBytes(target) : null;
			replace(home, new GsonBuilder().setPrettyPrinting().create().toJson(o).getBytes(StandardCharsets.UTF_8));
			return new RuntimeFile(home, token, before);
		}
	}

	public Path path() {
		return home.resolve(NAME);
	}

	private static void replace(Path home, byte[] bytes) throws IOException {
		Path target = home.resolve(NAME);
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

	/**
	 * Removes the file only if this process with this token still owns it; a newer game may have replaced it. When the game whose file was there before still
	 * runs, that one comes back, so that the AI finds it again.
	 */
	public void delete() {
		if (!Files.isRegularFile(path())) return;
		try (var channel = lockChannel(home); var _ = channel.lock()) {
			JsonObject info = parse(Files.readAllBytes(path()));
			if (!new JsonPrimitive(ProcessHandle.current().pid()).equals(info.get("pid")) || !new JsonPrimitive(token).equals(info.get("token"))) return;
			if (before != null && isRunning(before)) replace(home, before);
			else Files.deleteIfExists(path());
		} catch (IOException | JsonParseException ignored) {
			// Cleanup on exit may fail; the next start overwrites the file anyway.
		}
	}

	/** Whether the game that wrote it still runs; one that crashed has left its file behind. */
	private static boolean isRunning(byte[] file) {
		try {
			JsonObject info = parse(file);
			return info.get("pid") instanceof JsonPrimitive pid && pid.isNumber()
				&& ProcessHandle.of(pid.getAsLong()).filter(process -> new JsonPrimitive(started(process)).equals(info.get(STARTED))).isPresent();
		} catch (JsonParseException _) {
			return false;
		}
	}

	/** In milliseconds since 1970, or 0 where the system does not tell. */
	private static long started(ProcessHandle process) {
		return process.info().startInstant().map(Instant::toEpochMilli).orElse(0L);
	}

	private static JsonObject parse(byte[] file) {
		return JsonParser.parseString(new String(file, StandardCharsets.UTF_8)) instanceof JsonObject info ? info : new JsonObject();
	}

	private static FileChannel lockChannel(Path home) throws IOException {
		// The lock file stays at one path so two processes always lock the same file.
		return FileChannel.open(home.resolve("runtime.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
	}
}
