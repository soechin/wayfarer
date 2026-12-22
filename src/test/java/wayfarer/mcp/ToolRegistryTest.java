package wayfarer.mcp;

import wayfarer.core.control.Control;
import com.google.gson.JsonObject;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolRegistryTest {
	private final Control control = new Control();
	private final ToolRegistry registry = new ToolRegistry(control);

	private ToolResult call(String name, JsonObject args) {
		return registry.call(name, args, new CompletableFuture<>());
	}

	@Test
	void pausedRefusesWithoutRunningTheHandler() {
		boolean[] ran = {false};
		registry.register("surroundings", "Surroundings", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			ran[0] = true;
			return ToolResult.ok("OK");
		});
		control.togglePause();
		assertEquals(ErrorCode.PAUSED, call("surroundings", null).code());
		assertFalse(ran[0]);
		assertEquals(ErrorCode.INVALID_ARGUMENT, call("nope", null).code(), "an unknown tool is reported as unknown");
		control.togglePause();
		assertTrue(call("surroundings", null).ok());
		assertTrue(ran[0]);
	}

	@Test
	void listsToolsInRegistrationOrder() {
		registry.register("status", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		registry.register("act", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		var list = registry.listJson();
		assertEquals(2, list.size());
		assertEquals("status", list.get(0).getAsJsonObject().get("name").getAsString());
		assertEquals("act", list.get(1).getAsJsonObject().get("name").getAsString());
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
		assertEquals("args={}", call("echo", null).text());
		JsonObject args = new JsonObject();
		args.addProperty("x", 1);
		assertEquals("args={\"x\":1}", call("echo", args).text());
	}

	@Test
	void badArgumentsAreInvalidArguments() {
		registry.register("goto", "d", ToolRegistry.Hints.MOVE, ToolRegistry.noArgs(), _ -> {
			throw new Args.Invalid("missing x");
		});
		assertEquals("ERR INVALID_ARGUMENT | missing x", call("goto", null).text());
	}

	@Test
	void unknownToolIsAnInvalidArgument() {
		ToolResult r = call("nope", new JsonObject());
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
		assertEquals("ERR TIMEOUT | game did not respond | hint=try again", call("slow", null).text());
		assertEquals("ERR TIMEOUT | timed out | hint=try again", call("silent", null).text());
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
			call("boom", null).text());
		assertEquals("ERR INTERNAL | internal error: NullPointerException | hint=try another approach",
			call("npe", null).text());
	}
}
