package wayfarer.core.notes;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerKeyTest {
	@Test
	void theSameWorldHasTheSameKeyAfterARestart() {
		// Written out, because another way to count them would lose all notes that are there.
		assertEquals("lan-887a8477-f96e-32a1-b4e9-9be2a87f2825", ServerKey.lan("Steve - New World"));
		assertEquals("realm-5b06db3c-6d29-3be2-981a-ccd188f608fe", ServerKey.realm("Our Realm"));
		assertEquals("server-bebda4b8-592f-3026-91a1-66dc519b0277", ServerKey.server("play.example.com", 25565));
	}

	@Test
	void anotherWorldHasAnotherKey() {
		assertNotEquals(ServerKey.lan("Steve - New World"), ServerKey.lan("Alex - New World"));
		assertNotEquals(ServerKey.lan("Steve - New World"), ServerKey.lan("Steve - New World (1)"));
		assertNotEquals(ServerKey.server("play.example.com", 25565), ServerKey.server("play.example.com", 25566));
		assertNotEquals(ServerKey.server("play.example.com", 25565), ServerKey.server("example.com", 25565));
		assertEquals(3, Set.of(ServerKey.lan("a:1"), ServerKey.realm("a:1"), ServerKey.server("a", 1)).size(), "the same text of another kind");
	}

	@Test
	void capitalLettersInAnAddressDoNotCount() {
		assertEquals(ServerKey.server("play.example.com", 25565), ServerKey.server("Play.Example.COM", 25565));
	}

	@Test
	void aKeyCanBeTheNameOfAFolderWhateverIsInTheName() {
		for (String name : List.of("", "..", "../../saves", "C:\\a|b?*\"<>\n", "床 é", "x".repeat(300))) {
			for (String key : List.of(ServerKey.lan(name), ServerKey.realm(name), ServerKey.server(name, 1))) {
				assertTrue(key.matches("[a-z0-9-]{1,43}"), key);
			}
		}
	}
}
