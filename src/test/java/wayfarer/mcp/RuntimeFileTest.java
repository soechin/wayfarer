package wayfarer.mcp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuntimeFileTest {
	private static final String TOKEN = McpServer.newToken();

	@Test
	void writesPortTokenAndUrlReadableOnlyByTheOwner(@TempDir Path dir) throws Exception {
		Path f = RuntimeFile.write(dir.resolve("home"), 1234, TOKEN).path();
		assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(f)));
		JsonObject o = read(f);
		assertEquals(1234, o.get("port").getAsInt());
		assertEquals(TOKEN, o.get("token").getAsString());
		assertEquals("http://127.0.0.1:1234/mcp", o.get("url").getAsString());
		assertEquals(ProcessHandle.current().pid(), o.get("pid").getAsLong());
	}

	@Test
	void deleteOnlyRemovesTheFileItStillOwns(@TempDir Path dir) throws Exception {
		RuntimeFile older = RuntimeFile.write(dir, 1234, TOKEN);
		RuntimeFile newer = RuntimeFile.write(dir, 2345, McpServer.newToken());
		older.delete();
		assertEquals(2345, read(newer.path()).get("port").getAsInt(), "an older token must not remove the newer file");

		RuntimeFile own = RuntimeFile.write(dir.resolve("own"), 1234, TOKEN);
		JsonObject written = read(own.path());
		JsonObject other = written.deepCopy();
		other.addProperty("pid", ProcessHandle.current().pid() + 1);
		Files.writeString(own.path(), other.toString());
		own.delete();
		assertTrue(Files.exists(own.path()), "another process's file must not be removed");

		Files.writeString(own.path(), written.toString());
		own.delete();
		assertFalse(Files.exists(own.path()));
		own.delete();
		assertFalse(Files.exists(own.path()));
	}

	@Test
	void theGameFromBeforeIsFoundAgainIfItStillRuns(@TempDir Path dir) throws Exception {
		RuntimeFile older = RuntimeFile.write(dir, 1234, TOKEN);
		RuntimeFile.write(dir, 2345, McpServer.newToken()).delete();
		assertEquals(1234, read(older.path()).get("port").getAsInt());
		assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(older.path())));

		Process crashed = new ProcessBuilder("true").start();
		crashed.waitFor();
		JsonObject left = read(older.path());
		left.addProperty("pid", crashed.pid());
		JsonObject reused = read(older.path());
		reused.addProperty("started", reused.get("started").getAsLong() - 1);
		for (String before : new String[]{left.toString(), reused.toString(), "{}", "[1]", "{not json"}) {
			Files.writeString(older.path(), before);
			RuntimeFile.write(dir, 2345, McpServer.newToken()).delete();
			assertFalse(Files.exists(older.path()), before);
		}
	}

	@Test
	void deleteIgnoresBrokenFiles(@TempDir Path dir) throws Exception {
		RuntimeFile own = RuntimeFile.write(dir, 1234, TOKEN);
		for (String broken : new String[]{"[1]", "{not json"}) {
			Files.writeString(own.path(), broken);
			own.delete();
			assertTrue(Files.exists(own.path()), broken);
		}
	}

	@Test
	void homeComesOnlyFromTheSystemProperty() {
		String old = System.getProperty(RuntimeFile.HOME_PROPERTY);
		try {
			System.setProperty(RuntimeFile.HOME_PROPERTY, "/tmp/wayfarer-test-home");
			assertEquals(Optional.of(Path.of("/tmp/wayfarer-test-home")), RuntimeFile.home());
			System.setProperty(RuntimeFile.HOME_PROPERTY, " ");
			assertEquals(Optional.empty(), RuntimeFile.home());
			System.clearProperty(RuntimeFile.HOME_PROPERTY);
			assertEquals(Optional.empty(), RuntimeFile.home());
		} finally {
			if (old == null) System.clearProperty(RuntimeFile.HOME_PROPERTY);
			else System.setProperty(RuntimeFile.HOME_PROPERTY, old);
		}
	}

	private static JsonObject read(Path f) throws Exception {
		return JsonParser.parseString(Files.readString(f)).getAsJsonObject();
	}
}
