package wayfarer.mcp;

import wayfarer.core.control.Control;
import com.google.gson.JsonObject;
import wayfarer.core.hud.HudText;
import wayfarer.core.observe.DayTime;
import wayfarer.core.observe.Sky;
import wayfarer.core.observe.News;
import wayfarer.core.observe.SkyNews;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Picture;
import wayfarer.core.result.ToolResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolRegistryTest {
	private final Control control = new Control();
	private final SkyNews news = new SkyNews();
	private final ToolRegistry registry = new ToolRegistry(control, news);

	private ToolResult call(String name) {
		return registry.call(name, new JsonObject(), new CompletableFuture<>());
	}

	@Test
	void pausedRefusesWithoutRunningTheHandler() {
		boolean[] ran = {false};
		registry.register("get_surroundings", "Surroundings", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			ran[0] = true;
			return ToolResult.ok("OK");
		});
		control.togglePause();
		assertEquals(ErrorCode.PAUSED, call("get_surroundings").code());
		assertFalse(ran[0]);
		control.togglePause();
		assertTrue(call("get_surroundings").ok());
		assertTrue(ran[0]);
	}

	@Test
	void listsToolsInRegistrationOrder() {
		registry.register("get_status", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		registry.register("act", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		var list = registry.listJson();
		assertEquals(2, list.size());
		assertEquals("get_status", list.get(0).getAsJsonObject().get("name").getAsString());
		assertEquals("act", list.get(1).getAsJsonObject().get("name").getAsString());
	}

	@Test
	void theClientIsToldWhatAToolTakesAndWhetherItOnlyReads() {
		JsonObject x = new JsonObject();
		x.add("x", Args.integerSchema("Where to go"));
		registry.register("get_status", "Looks", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		registry.register("write_note", "Writes", ToolRegistry.Hints.NOTE, Args.schema(x), _ -> ToolResult.ok("OK"));
		assertEquals("[{\"name\":\"get_status\",\"description\":\"Looks\",\"inputSchema\":{\"type\":\"object\",\"properties\":{},\"additionalProperties\":false},"
			+ "\"annotations\":{\"readOnlyHint\":true,\"openWorldHint\":false}},"
			+ "{\"name\":\"write_note\",\"description\":\"Writes\",\"inputSchema\":{\"type\":\"object\",\"properties\":{\"x\":{\"type\":\"integer\",\"description\":\"Where to go\"}},"
			+ "\"required\":[\"x\"],\"additionalProperties\":false},"
			+ "\"annotations\":{\"readOnlyHint\":false,\"destructiveHint\":true,\"idempotentHint\":true,\"openWorldHint\":false}}]", registry.listJson().toString());
	}

	@Test
	void rejectsBadOrDuplicateNames() {
		registry.register("get_status", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		assertThrows(IllegalArgumentException.class,
			() -> registry.register("get_status", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK")));
		assertThrows(IllegalArgumentException.class,
			() -> registry.register("Bad-Name", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK")));
	}

	@Test
	void rejectsADescriptionThatTheClientWouldCutOff() {
		String longest = "d".repeat(ToolRegistry.MAX_DESCRIPTION_LENGTH);
		registry.register("longest", longest, ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		assertThrows(IllegalArgumentException.class,
			() -> registry.register("longer", longest + "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK")));
	}

	@Test
	void callPassesTheArguments() {
		JsonObject x = new JsonObject();
		x.add("x", Args.integerSchema("Where to go"));
		registry.register("echo", "d", ToolRegistry.Hints.READ, Args.schema(x), a -> ToolResult.ok("args=" + a));
		JsonObject args = new JsonObject();
		args.addProperty("x", 1);
		assertEquals("args={\"x\":1}", registry.call("echo", args, new CompletableFuture<>()).text());
	}

	/** Without its name being known, {@code cout} would mean that all of the item is to go. */
	@Test
	void anArgumentThatTheToolDoesNotKnowIsRefusedWithoutRunningTheHandler() {
		boolean[] ran = {false};
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("What to throw away"));
		props.add("count", Args.integerSchema("How many of it"));
		registry.register("drop", "d", ToolRegistry.Hints.USE, Args.schema(props, "count"), _ -> {
			ran[0] = true;
			return ToolResult.ok("OK");
		});
		registry.register("get_status", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		JsonObject args = new JsonObject();
		args.addProperty("item", "diamond");
		args.addProperty("cout", 1);
		assertEquals("ERR INVALID_ARGUMENT | drop has no argument cout; it takes item, count", registry.call("drop", args, new CompletableFuture<>()).text());
		assertFalse(ran[0]);
		assertEquals("ERR INVALID_ARGUMENT | get_status has no argument item, cout; it takes none",
			registry.call("get_status", args, new CompletableFuture<>()).text());
	}

	@Test
	void badArgumentsAreInvalidArguments() {
		registry.register("goto", "d", ToolRegistry.Hints.MOVE, ToolRegistry.noArgs(), _ -> {
			throw new Args.Invalid("missing x");
		});
		assertEquals("ERR INVALID_ARGUMENT | missing x", call("goto").text());
	}

	@Test
	void thePlayerIsToldOfAFailureUnlessTheAiCancelledTheCall() {
		registry.register("get_status", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		registry.register("goto", "d", ToolRegistry.Hints.MOVE, ToolRegistry.noArgs(), _ -> ToolResult.error(ErrorCode.STUCK, "stuck", ""));
		call("get_status");
		registry.call("goto", new JsonObject(), CompletableFuture.completedFuture(null));
		assertNull(control.notice().failure());
		call("goto");
		assertEquals(HudText.FAILED.of(HudText.tool("goto"), HudText.error(ErrorCode.STUCK)), control.notice().failure());
	}

	@Test
	void theNewsHearsWhenACallBeginsAndEndsWhateverComesOfIt() {
		List<String> heard = new ArrayList<>();
		ToolRegistry other = new ToolRegistry(control, new News() {
			@Override
			public void callBegins() {
				heard.add("begins");
			}

			@Override
			public void callEnds() {
				heard.add("ends");
			}

			@Override
			public List<String> take() {
				return List.of();
			}
		});
		other.register("act", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			heard.add("acts");
			return ToolResult.ok("OK");
		});
		other.call("act", new JsonObject(), new CompletableFuture<>());
		control.togglePause();
		other.call("act", new JsonObject(), new CompletableFuture<>());
		assertEquals(List.of("begins", "acts", "ends", "begins", "ends"), heard);
	}

	@Test
	void newsWaitsForASuccessAndEndsIt() {
		registry.register("get_status", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		registry.register("goto", "d", ToolRegistry.Hints.MOVE, ToolRegistry.noArgs(), _ -> ToolResult.error(ErrorCode.STUCK, "stuck", ""));
		news.see(new Sky(DayTime.DAY, Sky.Weather.CLEAR));
		assertEquals("OK", call("get_status").text());
		news.see(new Sky(DayTime.DUSK, Sky.Weather.RAIN));
		assertEquals("ERR STUCK | stuck", call("goto").text());
		assertEquals("OK\nevents\n- time_changed time=dusk\n- weather_changed weather=rain", call("get_status").text());
		assertEquals("OK", call("get_status").text());
	}

	@Test
	void newsLeavesThePictureOfASuccess() {
		Picture picture = new Picture("image/jpeg", "AAAA");
		registry.register("take_picture", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK", picture));
		news.see(new Sky(DayTime.DAY, Sky.Weather.CLEAR));
		call("take_picture");
		news.see(new Sky(DayTime.DUSK, Sky.Weather.CLEAR));
		assertEquals(ToolResult.ok("OK\nevents\n- time_changed time=dusk", picture), call("take_picture"));
	}

	@Test
	void newsWaitsWhenNobodyReadsTheSuccess() {
		registry.register("get_status", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK"));
		news.see(new Sky(DayTime.DAY, Sky.Weather.CLEAR));
		call("get_status");
		news.see(new Sky(DayTime.DUSK, Sky.Weather.CLEAR));
		assertEquals("OK", registry.call("get_status", new JsonObject(), CompletableFuture.completedFuture(null)).text());
		assertEquals("OK\nevents\n- time_changed time=dusk", call("get_status").text());
	}

	@Test
	void timeoutsBecomeTimeoutErrors() {
		registry.register("slow", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			throw new TimeoutException("game did not respond");
		});
		registry.register("silent", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			throw new TimeoutException();
		});
		assertEquals("ERR TIMEOUT | game did not respond | hint=call it again", call("slow").text());
		assertEquals("ERR TIMEOUT | timed out | hint=call it again", call("silent").text());
	}

	@Test
	void otherExceptionsBecomeInternalErrors() {
		registry.register("boom", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			throw new IllegalStateException("kaboom");
		});
		registry.register("npe", "d", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			throw new NullPointerException();
		});
		assertEquals("ERR INTERNAL | internal error: IllegalStateException (kaboom) | hint=get there in another way, such as with another tool",
			call("boom").text());
		assertEquals("ERR INTERNAL | internal error: NullPointerException | hint=get there in another way, such as with another tool",
			call("npe").text());
	}
}
