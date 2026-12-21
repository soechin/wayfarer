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
		Path f = RuntimeFile.write(dir.resolve("home"), 1234, TOKEN);
		assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(f)));
		JsonObject o = read(f);
		assertEquals(1234, o.get("port").getAsInt());
		assertEquals(TOKEN, o.get("token").getAsString());
		assertEquals("http://127.0.0.1:1234/mcp", o.get("url").getAsString());
		assertEquals(ProcessHandle.current().pid(), o.get("pid").getAsLong());
	}

	@Test
	void deleteOnlyRemovesTheFileItStillOwns(@TempDir Path dir) throws Exception {
		String newer = McpServer.newToken();
		Path f = RuntimeFile.write(dir, 1234, TOKEN);
		RuntimeFile.write(dir, 2345, newer);

		RuntimeFile.delete(dir, TOKEN);
		assertEquals(2345, read(f).get("port").getAsInt(), "an older token must not remove the newer file");

		JsonObject other = read(f);
		other.addProperty("pid", ProcessHandle.current().pid() + 1);
		Files.writeString(f, other.toString());
		RuntimeFile.delete(dir, newer);
		assertTrue(Files.exists(f), "another process's file must not be removed");

		RuntimeFile.write(dir, 2345, newer);
		RuntimeFile.delete(dir, newer);
		assertFalse(Files.exists(f));
	}

	@Test
	void deleteIgnoresMissingOrBrokenFiles(@TempDir Path dir) throws Exception {
		RuntimeFile.delete(dir.resolve("missing"), TOKEN);
		Files.writeString(dir.resolve(RuntimeFile.NAME), "[1]");
		RuntimeFile.delete(dir, TOKEN);
		Files.writeString(dir.resolve(RuntimeFile.NAME), "{not json");
		RuntimeFile.delete(dir, TOKEN);
		assertTrue(Files.exists(dir.resolve(RuntimeFile.NAME)));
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
