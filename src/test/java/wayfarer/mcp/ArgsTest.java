package wayfarer.mcp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
	void schemaRequiresEveryProperty() {
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("east"));
		props.add("z", Args.integerSchema("south"));
		assertEquals(JsonParser.parseString("[\"x\",\"z\"]"), Args.schema(props).get("required"));
	}

	private static int integer(String args) throws Args.Invalid {
		return Args.integer(JsonParser.parseString(args).getAsJsonObject(), "x");
	}

	private static String refusal(String args) {
		return assertThrows(Args.Invalid.class, () -> integer(args), args).getMessage();
	}
}
