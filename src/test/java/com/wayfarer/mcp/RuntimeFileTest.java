package com.wayfarer.mcp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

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
	void homeComesFromTheSystemPropertyOrTheUserHome() {
		String old = System.getProperty("wayfarer.home");
		try {
			System.setProperty("wayfarer.home", "/tmp/wayfarer-test-home");
			assertEquals(Path.of("/tmp/wayfarer-test-home"), RuntimeFile.defaultHome());
			System.setProperty("wayfarer.home", " ");
			assertEquals(Path.of(System.getProperty("user.home"), ".wayfarer"), RuntimeFile.defaultHome());
		} finally {
			if (old == null) System.clearProperty("wayfarer.home");
			else System.setProperty("wayfarer.home", old);
		}
	}

	private static JsonObject read(Path f) throws Exception {
		return JsonParser.parseString(Files.readString(f)).getAsJsonObject();
	}
}
