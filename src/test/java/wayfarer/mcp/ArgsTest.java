package wayfarer.mcp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArgsTest {
	@Test
	void readsWholeNumbers() throws Exception {
		assertEquals(-2, integer("{\"x\":-2}"));
		assertEquals(2, integer("{\"x\":2.0}"), "written with a fraction");
	}

	@Test
	void refusesWhatIsNotAWholeNumber() {
		for (String value : List.of("2.5", "\"2\"", "1e12", "{}")) {
			assertEquals("x must be a whole number", refusal("{\"x\":" + value + "}"), value);
		}
	}

	@Test
	void namesTheMissingArgument() {
		assertEquals("missing x", refusal("{}"));
		assertEquals("missing x", refusal("{\"x\":null}"));
	}

	@Test
	void readsText() throws Exception {
		assertEquals("dirt", Args.text(JsonParser.parseString("{\"block\":\" dirt \"}").getAsJsonObject(), "block"));
	}

	@Test
	void refusesWhatIsNotAText() {
		for (String value : List.of("2", "\" \"", "{}")) {
			assertEquals("block must be a text that is not empty", textRefusal("{\"block\":" + value + "}"), value);
		}
		assertEquals("missing block", textRefusal("{}"));
		assertEquals("missing block", textRefusal("{\"block\":null}"));
	}

	@Test
	void readsTextsSeparatedByCommas() throws Exception {
		assertEquals(List.of("dirt", "iron_ingot"), texts("{\"put\":\"dirt, iron_ingot,dirt\"}"));
		assertEquals(List.of("dirt"), texts("{\"put\":\"dirt\"}"));
		assertEquals(List.of(), texts("{}"));
	}

	@Test
	void refusesACommaWithNothingBesideIt() {
		for (String value : List.of("dirt,", ",dirt", "dirt, ,clay", ",")) {
			String args = "{\"put\":\"" + value + "\"}";
			assertEquals("put must have something before and after each comma", assertThrows(Args.Invalid.class, () -> texts(args), args).getMessage());
		}
	}

	@Test
	void readsYesOrNo() throws Exception {
		assertTrue(flag("{\"take_off\":true}"));
		assertFalse(flag("{\"take_off\":false}"));
		assertFalse(flag("{\"take_off\":null}"));
	}

	@Test
	void refusesWhatIsNeitherYesNorNo() {
		for (String value : List.of("1", "\"true\"", "{}")) {
			String args = "{\"take_off\":" + value + "}";
			assertEquals("take_off must be true or false", assertThrows(Args.Invalid.class, () -> flag(args), args).getMessage());
		}
	}

	@Test
	void anOptionalArgumentMayBeLeftOut() throws Exception {
		assertNull(Args.optionalInteger(new JsonObject(), "x"));
		assertNull(Args.optionalText(new JsonObject(), "x"));
		assertFalse(Args.flag(new JsonObject(), "x"));
	}

	@Test
	void schemaRequiresEveryPropertyThatIsNotOptional() {
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("east"));
		props.add("y", Args.integerSchema("up"));
		props.add("z", Args.integerSchema("south"));
		assertEquals(JsonParser.parseString("[\"x\",\"z\"]"), Args.schema(props, "y").get("required"));
	}

	private static int integer(String args) throws Args.Invalid {
		return Args.integer(JsonParser.parseString(args).getAsJsonObject(), "x");
	}

	private static List<String> texts(String args) throws Args.Invalid {
		return Args.optionalTexts(JsonParser.parseString(args).getAsJsonObject(), "put");
	}

	private static boolean flag(String args) throws Args.Invalid {
		return Args.flag(JsonParser.parseString(args).getAsJsonObject(), "take_off");
	}

	private static String textRefusal(String args) {
		return assertThrows(Args.Invalid.class, () -> Args.text(JsonParser.parseString(args).getAsJsonObject(), "block"), args).getMessage();
	}

	private static String refusal(String args) {
		return assertThrows(Args.Invalid.class, () -> integer(args), args).getMessage();
	}
}
