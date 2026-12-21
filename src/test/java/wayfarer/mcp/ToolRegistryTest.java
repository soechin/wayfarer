package wayfarer.mcp;

import wayfarer.core.control.Control;
import com.google.gson.JsonObject;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolRegistryTest {
	private final Control control = new Control();
	private final ToolRegistry registry = new ToolRegistry(control);

	@Test
	void pausedRefusesWithoutRunningTheHandler() {
		boolean[] ran = {false};
		registry.register("surroundings", "Surroundings", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			ran[0] = true;
			return ToolResult.ok("OK");
		});
		control.togglePause();
		assertEquals(ErrorCode.PAUSED, registry.call("surroundings", null).code());
		assertFalse(ran[0]);
		assertEquals(ErrorCode.INVALID_ARGUMENT, registry.call("nope", null).code(), "an unknown tool is reported as unknown");
		control.togglePause();
		assertTrue(registry.call("surroundings", null).ok());
		assertTrue(ran[0]);
	}

	@Test
	void listsToolsInRegistrationOrderWithSchemaAndAnnotations() {
		registry.register("status", "Where am I", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		registry.register("act", "Do something", new ToolRegistry.Hints(false, true, false, false), ToolRegistry.noArgs(),
			_ -> ToolResult.ok("OK"));
		var list = registry.listJson();
		assertEquals(2, list.size());

		JsonObject status = list.get(0).getAsJsonObject();
		assertEquals("status", status.get("name").getAsString());
		assertEquals("Where am I", status.get("description").getAsString());
		assertEquals("object", status.getAsJsonObject("inputSchema").get("type").getAsString());
		assertFalse(status.getAsJsonObject("inputSchema").get("additionalProperties").getAsBoolean());
		JsonObject read = status.getAsJsonObject("annotations");
		assertTrue(read.get("readOnlyHint").getAsBoolean());
		assertFalse(read.has("destructiveHint"), "read-only tools need no destructiveHint");

		JsonObject act = list.get(1).getAsJsonObject().getAsJsonObject("annotations");
		assertFalse(act.get("readOnlyHint").getAsBoolean());
		assertTrue(act.get("destructiveHint").getAsBoolean());
		assertFalse(act.get("idempotentHint").getAsBoolean());
		assertFalse(act.get("openWorldHint").getAsBoolean());
	}

	@Test
	void rejectsBadOrDuplicateNames() {
		registry.register("status", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		assertThrows(IllegalArgumentException.class,
			() -> registry.register("status", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK")));
		assertThrows(IllegalArgumentException.class,
			() -> registry.register("Bad-Name", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK")));
	}

	@Test
	void callPassesArgumentsAndNeverNull() {
		registry.register("echo", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), a -> ToolResult.ok("args=" + a));
		assertEquals("args={}", registry.call("echo", null).text());
		JsonObject args = new JsonObject();
		args.addProperty("x", 1);
		assertEquals("args={\"x\":1}", registry.call("echo", args).text());
	}

	@Test
	void badArgumentsAreInvalidArguments() {
		registry.register("goto", "d", ToolRegistry.Hints.MOVE, ToolRegistry.noArgs(),
			a -> ToolResult.ok("x=" + Args.integer(a, "x")));
		JsonObject args = new JsonObject();
		args.addProperty("x", 2.0);
		assertEquals("x=2", registry.call("goto", args).text(), "a whole number written with a fraction is fine");
		args.addProperty("x", 2.5);
		assertEquals("ERR INVALID_ARGUMENT | x must be a whole number", registry.call("goto", args).text());
		args.addProperty("x", "2");
		assertEquals("ERR INVALID_ARGUMENT | x must be a whole number", registry.call("goto", args).text());
		args.addProperty("x", 1e12);
		assertEquals("ERR INVALID_ARGUMENT | x must be a whole number", registry.call("goto", args).text());
		assertEquals("ERR INVALID_ARGUMENT | missing x", registry.call("goto", new JsonObject()).text());
	}

	@Test
	void schemaRequiresEveryProperty() {
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("east"));
		JsonObject schema = Args.schema(props);
		assertEquals("integer", schema.getAsJsonObject("properties").getAsJsonObject("x").get("type").getAsString());
		assertEquals("x", schema.getAsJsonArray("required").get(0).getAsString());
		assertFalse(schema.get("additionalProperties").getAsBoolean());
	}

	@Test
	void unknownToolIsAnInvalidArgument() {
		ToolResult r = registry.call("nope", new JsonObject());
		assertEquals(ErrorCode.INVALID_ARGUMENT, r.code());
		assertEquals("ERR INVALID_ARGUMENT | unknown tool: nope", r.text());
	}

	@Test
	void timeoutsBecomeTimeoutErrors() {
		registry.register("slow", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			throw new TimeoutException("game did not respond");
		});
		registry.register("silent", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			throw new TimeoutException();
		});
		assertEquals("ERR TIMEOUT | game did not respond | hint=try again", registry.call("slow", null).text());
		assertEquals("ERR TIMEOUT | timed out | hint=try again", registry.call("silent", null).text());
	}

	@Test
	void otherExceptionsBecomeInternalErrors() {
		registry.register("boom", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			throw new IllegalStateException("kaboom");
		});
		registry.register("npe", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			throw new NullPointerException();
		});
		assertEquals("ERR INTERNAL | internal error: IllegalStateException (kaboom) | hint=try another approach",
			registry.call("boom", null).text());
		assertEquals("ERR INTERNAL | internal error: NullPointerException | hint=try another approach",
			registry.call("npe", null).text());
	}
}
