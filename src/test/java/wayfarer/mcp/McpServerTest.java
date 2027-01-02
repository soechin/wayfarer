package wayfarer.mcp;

import wayfarer.core.control.Control;
import wayfarer.core.notes.NotesNews;
import wayfarer.core.observe.SkyNews;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Picture;
import wayfarer.core.result.ToolResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.BindException;
import java.net.ConnectException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class McpServerTest {
	private static final String INIT = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-06-18\","
		+ "\"capabilities\":{},\"clientInfo\":{\"name\":\"t\",\"version\":\"1\"}}}";
	private static final String LIST = "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}";

	private final HttpClient http = HttpClient.newHttpClient();
	private final CountDownLatch blocked = new CountDownLatch(1);
	private final CountDownLatch release = new CountDownLatch(1);
	private final NotesNews notes = new NotesNews();
	private final Control control = new Control();
	private ToolRegistry registry;
	private McpServer server;
	private String token;
	private String auth;
	private URI uri;

	@BeforeEach
	void setUp() throws Exception {
		registry = new ToolRegistry(control, new SkyNews(), notes);
		JsonObject text = new JsonObject();
		text.add("text", Args.textSchema("What to return"));
		registry.register("echo", "Return the arguments", ToolRegistry.Hints.READ, Args.schema(text, "text"), a -> ToolResult.ok("echo:" + a));
		registry.register("fail", "Always fails", ToolRegistry.Hints.READ, ToolRegistry.noArgs(),
			_ -> ToolResult.error(ErrorCode.INVALID_ARGUMENT, "nope"));
		registry.register("block", "Waits until released", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> {
			blocked.countDown();
			release.await(10, TimeUnit.SECONDS);
			return ToolResult.ok("done");
		});
		token = McpServer.newToken();
		auth = "Bearer " + token;
		server = new McpServer(registry, token, "test");
		uri = URI.create("http://127.0.0.1:" + server.start(0) + "/mcp");
	}

	@AfterEach
	void tearDown() {
		release.countDown();
		server.close();
	}

	private HttpResponse<String> post(String body, String sid, String auth, String origin) throws Exception {
		var b = HttpRequest.newBuilder(uri).POST(HttpRequest.BodyPublishers.ofString(body))
			.header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream");
		if (auth != null) b.header("Authorization", auth);
		if (sid != null) b.header("Mcp-Session-Id", sid);
		if (origin != null) b.header("Origin", origin);
		return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> post(String body, String sid) throws Exception {
		return post(body, sid, auth, null);
	}

	private static JsonObject json(HttpResponse<String> r) {
		return JsonParser.parseString(r.body()).getAsJsonObject();
	}

	private String initialize() throws Exception {
		var r = post(INIT, null);
		assertEquals(200, r.statusCode());
		assertEquals("2025-06-18", json(r).getAsJsonObject("result").get("protocolVersion").getAsString());
		return r.headers().firstValue("Mcp-Session-Id").orElseThrow();
	}

	private JsonObject call(String sid, String tool) throws Exception {
		return call(sid, 3, tool);
	}

	private JsonObject call(String sid, int id, String tool) throws Exception {
		return json(post("{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"tools/call\",\"params\":{\"name\":\"" + tool + "\"}}", sid));
	}

	private CompletableFuture<JsonObject> callInBackground(String sid, String tool) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				return call(sid, tool);
			} catch (Exception e) {
				throw new RuntimeException(e);
			}
		});
	}

	/** Starts a call that ends only when it is cancelled, and waits until it runs; {@code signal} gets what tells it so. */
	private CompletableFuture<JsonObject> callUntilCancelled(String sid, AtomicReference<CompletableFuture<Void>> signal) throws Exception {
		registry.register("wait", "Waits until cancelled", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), (_, cancelled) -> {
			signal.set(cancelled.toCompletableFuture());
			blocked.countDown();
			signal.get().get(20, TimeUnit.SECONDS);
			return ToolResult.ok("stopped");
		});
		CompletableFuture<JsonObject> call = callInBackground(sid, "wait");
		assertTrue(blocked.await(5, TimeUnit.SECONDS), "the call is running");
		return call;
	}

	private HttpResponse<String> cancel(String sid, String id) throws Exception {
		return post("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/cancelled\",\"params\":{\"requestId\":" + id + "}}", sid);
	}

	private static String text(JsonObject result) {
		return result.getAsJsonArray("content").get(0).getAsJsonObject().get("text").getAsString();
	}

	@Test
	void rejectsMissingOrWrongToken() throws Exception {
		assertEquals(401, post(INIT, null, null, null).statusCode());
		assertEquals(401, post(INIT, null, "Bearer wrong", null).statusCode());
		assertEquals(401, post(INIT, null, "Basic " + token, null).statusCode());
	}

	@Test
	void rejectsForeignOrigins() throws Exception {
		assertEquals(403, post(INIT, null, auth, "https://evil.example").statusCode());
		assertEquals(403, post(INIT, null, auth, "http://localhost.evil.example").statusCode());
		assertEquals(403, post(INIT, null, auth, "not a uri").statusCode());
		assertEquals(200, post(INIT, null, auth, "http://localhost:3000").statusCode());
		assertEquals(200, post(INIT, null, auth, "http://127.0.0.1").statusCode());
		assertEquals(200, post(INIT, null, auth, "http://[::1]:3000").statusCode());
	}

	@Test
	void initializeDescribesTheServer() throws Exception {
		JsonObject result = json(post(INIT, null)).getAsJsonObject("result");
		assertEquals("wayfarer", result.getAsJsonObject("serverInfo").get("name").getAsString());
		assertEquals("test", result.getAsJsonObject("serverInfo").get("version").getAsString());
		assertFalse(result.getAsJsonObject("capabilities").getAsJsonObject("tools").get("listChanged").getAsBoolean());
	}

	@Test
	void unknownOrMissingProtocolFallsBackToTheNewest() throws Exception {
		for (String params : new String[]{"{\"protocolVersion\":\"1999-01-01\"}", "{}"}) {
			var r = post("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":" + params + "}", null);
			assertEquals(McpServer.SUPPORTED_PROTOCOLS.getFirst(),
				json(r).getAsJsonObject("result").get("protocolVersion").getAsString(), params);
		}
	}

	@Test
	void malformedRequestsAreClientErrors() throws Exception {
		assertEquals(400, post("{not json", null).statusCode());
		assertEquals(400, post("[{\"jsonrpc\":\"2.0\"}]", null).statusCode(), "no batches");
		assertEquals(400, post("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":7}", null).statusCode());
		assertEquals(400, post("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":{}}}", null).statusCode());
		assertEquals(400, post("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"clientInfo\":\"x\"}}", null).statusCode());
		assertEquals(400, post("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"clientInfo\":{\"name\":[1]}}}", null).statusCode());
		assertEquals(400, post("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"clientInfo\":{\"version\":2}}}", null).statusCode());
		assertEquals(413, post("\"" + "x".repeat((1 << 20) + 1) + "\"", null).statusCode());
	}

	@Test
	void requestsNeedTheCurrentSession() throws Exception {
		assertEquals(400, post(LIST, null).statusCode());
		String first = initialize();
		assertEquals(400, post(LIST, null).statusCode());
		String second = initialize();
		assertEquals(404, post(LIST, first).statusCode());
		assertEquals(200, post(LIST, second).statusCode());
	}

	@Test
	void theProtocolVersionHeaderMustBeSupported() throws Exception {
		String sid = initialize();
		for (String version : McpServer.SUPPORTED_PROTOCOLS) assertEquals(200, listWithVersion(sid, version).statusCode(), version);
		assertEquals(400, listWithVersion(sid, "1999-01-01").statusCode());
	}

	private HttpResponse<String> listWithVersion(String sid, String version) throws Exception {
		return http.send(HttpRequest.newBuilder(uri).POST(HttpRequest.BodyPublishers.ofString(LIST)).header("Authorization", auth)
			.header("Mcp-Session-Id", sid).header("MCP-Protocol-Version", version).build(), HttpResponse.BodyHandlers.ofString());
	}

	@Test
	void deleteEndsTheSession() throws Exception {
		String sid = initialize();
		var delete = HttpRequest.newBuilder(uri).DELETE().header("Authorization", auth);
		assertEquals(200, http.send(delete.copy().header("Mcp-Session-Id", "other").build(), HttpResponse.BodyHandlers.ofString()).statusCode());
		assertEquals(200, post(LIST, sid).statusCode(), "deleting another session leaves this one");
		assertEquals(200, http.send(delete.copy().header("Mcp-Session-Id", sid).build(), HttpResponse.BodyHandlers.ofString()).statusCode());
		assertEquals(400, post(LIST, sid).statusCode());
		assertEquals(200, http.send(HttpRequest.newBuilder(uri).DELETE().header("Authorization", auth).build(),
			HttpResponse.BodyHandlers.ofString()).statusCode());
	}

	@Test
	void otherMethodsAreNotAllowed() throws Exception {
		var put = HttpRequest.newBuilder(uri).PUT(HttpRequest.BodyPublishers.noBody()).header("Authorization", auth).build();
		var r = http.send(put, HttpResponse.BodyHandlers.ofString());
		assertEquals(405, r.statusCode());
		assertEquals("GET, POST, DELETE", r.headers().firstValue("Allow").orElseThrow());
	}

	@Test
	void theAiIsThereForAsLongAsItListens() throws Exception {
		var listening = listen(initialize());
		assertEquals(200, listening.statusCode());
		assertEquals("text/event-stream", listening.headers().firstValue("Content-Type").orElseThrow());
		try (InputStream stream = listening.body()) {
			assertEquals(':', stream.read(), "a comment and no message");
			assertTrue(control.plays());
		}
		waitUntilNobodyPlays();
	}

	@Test
	void aNewSessionEndsTheStreamOfTheOldOne() throws Exception {
		try (InputStream stream = listen(initialize()).body()) {
			initialize();
			stream.readAllBytes();
			waitUntilNobodyPlays();
		}
	}

	@Test
	void whenTheClientHasGoneItsCallsStop() throws Exception {
		String sid = initialize();
		CompletableFuture<JsonObject> call;
		try (InputStream _ = listen(sid).body()) {
			call = callUntilCancelled(sid, new AtomicReference<>());
		}
		assertEquals("stopped", text(call.get(15, TimeUnit.SECONDS).getAsJsonObject("result")));
	}

	@Test
	void aClientThatListensAnewKeepsItsCalls() throws Exception {
		String sid = initialize();
		AtomicReference<CompletableFuture<Void>> signal = new AtomicReference<>();
		CompletableFuture<JsonObject> call;
		try (InputStream _ = listen(sid).body()) {
			call = callUntilCancelled(sid, signal);
		}
		waitUntilNobodyListens();
		try (InputStream _ = listen(sid).body()) {
			Thread.sleep(McpServer.COMES_BACK + 500);
			assertFalse(signal.get().isDone());
		}
		cancel(sid, "3");
		call.get(5, TimeUnit.SECONDS);
	}

	@Test
	void listeningNeedsTheCurrentSession() throws Exception {
		assertEquals(400, listen(null).statusCode());
		String old = initialize();
		initialize();
		assertEquals(404, listen(old).statusCode());
		assertFalse(control.plays());
	}

	private HttpResponse<InputStream> listen(String sid) throws Exception {
		var get = HttpRequest.newBuilder(uri).GET().header("Accept", "text/event-stream").header("Authorization", auth);
		if (sid != null) get.header("Mcp-Session-Id", sid);
		return http.send(get.build(), HttpResponse.BodyHandlers.ofInputStream());
	}

	/** The same after a call, for a while after which an AI counts as there without a stream as well. */
	private void waitUntilNobodyListens() throws InterruptedException {
		for (int tick = 0; tick < 1000; tick++) control.playing().tick(false);
		waitUntilNobodyPlays();
	}

	/** The server sees it with one of the next comments that it sends, every 2 seconds. */
	private void waitUntilNobodyPlays() throws InterruptedException {
		for (int i = 0; i < 100 && control.plays(); i++) Thread.sleep(100);
		assertFalse(control.plays());
	}

	@Test
	void notificationsAndClientResponsesAreAccepted() throws Exception {
		String sid = initialize();
		assertEquals(202, post("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}", sid).statusCode());
		assertEquals(202, post("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/x\",\"id\":null}", sid).statusCode());
		assertEquals(202, post("{\"jsonrpc\":\"2.0\",\"id\":7,\"result\":{}}", null).statusCode());
	}

	@Test
	void repliesAreJsonRpcWithTheIdOfTheRequest() throws Exception {
		String sid = initialize();
		assertEquals(new JsonObject(), reply(sid, "\"p\"", "ping").get("result"));
		assertEquals(-32601, reply(sid, "4", "resources/list").getAsJsonObject("error").get("code").getAsInt(), "an unknown method");
	}

	/** Sends a request and checks what every reply has in common. */
	private JsonObject reply(String sid, String id, String method) throws Exception {
		var r = post("{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"" + method + "\"}", sid);
		assertEquals("application/json; charset=utf-8", r.headers().firstValue("Content-Type").orElseThrow(), method);
		assertEquals("2.0", json(r).get("jsonrpc").getAsString(), method);
		assertEquals(JsonParser.parseString(id), json(r).get("id"), method);
		return json(r);
	}

	@Test
	void listsAndCallsTools() throws Exception {
		String sid = initialize();
		var tools = json(post(LIST, sid)).getAsJsonObject("result").getAsJsonArray("tools");
		assertEquals(3, tools.size());
		assertEquals("echo", tools.get(0).getAsJsonObject().get("name").getAsString());

		JsonObject ok = json(post("{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\"echo\",\"arguments\":{\"text\":\"嗨\"}}}",
			sid)).getAsJsonObject("result");
		assertFalse(ok.get("isError").getAsBoolean());
		assertEquals("echo:{\"text\":\"嗨\"}", text(ok));
		assertEquals("text", ok.getAsJsonArray("content").get(0).getAsJsonObject().get("type").getAsString());
		assertFalse(ok.has("structuredContent"));

		assertEquals("echo:{}", text(call(sid, "echo").getAsJsonObject("result")), "missing arguments mean none");

		JsonObject fail = call(sid, "fail").getAsJsonObject("result");
		assertTrue(fail.get("isError").getAsBoolean());
		assertEquals("ERR INVALID_ARGUMENT | nope", text(fail));
	}

	@Test
	void aPictureComesAfterTheText() throws Exception {
		registry.register("show", "Shows a picture", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ToolResult.ok("OK", new Picture("image/jpeg", "AAAA")));
		JsonObject shown = call(initialize(), "show").getAsJsonObject("result");
		assertEquals(JsonParser.parseString("[{\"type\":\"text\",\"text\":\"OK\"},{\"type\":\"image\",\"data\":\"AAAA\",\"mimeType\":\"image/jpeg\"}]"), shown.get("content"));
	}

	@Test
	void badToolCallsAreJsonRpcErrors() throws Exception {
		String sid = initialize();
		assertEquals(-32602, call(sid, "nope").getAsJsonObject("error").get("code").getAsInt());
		JsonObject noName = json(post("{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":1}}", sid));
		assertEquals("missing tool name", noName.getAsJsonObject("error").get("message").getAsString());
	}

	@Test
	void aBugInTheServerIsAnswered() throws Exception {
		registry.register("silent", "Returns no reply at all", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> null);
		var r = post("{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\"silent\"}}", initialize());
		assertEquals(500, r.statusCode());
		assertEquals(-32603, json(r).getAsJsonObject("error").get("code").getAsInt());
	}

	@Test
	void aLongCallDoesNotBlockOthers() throws Exception {
		String sid = initialize();
		CompletableFuture<JsonObject> slow = callInBackground(sid, "block");
		assertTrue(blocked.await(5, TimeUnit.SECONDS), "the long call is running");
		assertEquals("echo:{}", text(call(sid, 4, "echo").getAsJsonObject("result")));
		assertFalse(slow.isDone());
		release.countDown();
		assertEquals("done", text(slow.get(5, TimeUnit.SECONDS).getAsJsonObject("result")));
	}

	@Test
	void cancellingStopsTheCallWithThatIdOnly() throws Exception {
		String sid = initialize();
		AtomicReference<CompletableFuture<Void>> signal = new AtomicReference<>();
		CompletableFuture<JsonObject> call = callUntilCancelled(sid, signal);
		assertEquals(202, cancel(sid, "99").statusCode());
		assertFalse(signal.get().isDone(), "an unknown id cancels nothing");
		assertEquals(202, cancel(sid, "3").statusCode());
		assertEquals("stopped", text(call.get(5, TimeUnit.SECONDS).getAsJsonObject("result")));
	}

	@Test
	void aCallWithTheIdOfARunningOneIsRefused() throws Exception {
		String sid = initialize();
		CompletableFuture<JsonObject> call = callUntilCancelled(sid, new AtomicReference<>());
		assertEquals(-32600, call(sid, "echo").getAsJsonObject("error").get("code").getAsInt());
		cancel(sid, "3");
		assertEquals("stopped", text(call.get(5, TimeUnit.SECONDS).getAsJsonObject("result")), "the first one can still be cancelled");
		assertEquals("echo:{}", text(call(sid, "echo").getAsJsonObject("result")), "once it is over, its id is free");
	}

	@Test
	void anAiThatConnectsHearsOfTheNotes() throws Exception {
		notes.enter(() -> OptionalInt.of(3));
		for (int ai = 0; ai < 2; ai++) {
			String sid = initialize();
			assertEquals("echo:{}\nevents\n- notes n=3", text(call(sid, "echo").getAsJsonObject("result")));
			assertEquals("echo:{}", text(call(sid, "echo").getAsJsonObject("result")));
		}
	}

	@Test
	void aNewSessionStopsTheCallsOfTheOldOne() throws Exception {
		CompletableFuture<JsonObject> call = callUntilCancelled(initialize(), new AtomicReference<>());
		initialize();
		assertEquals("stopped", text(call.get(5, TimeUnit.SECONDS).getAsJsonObject("result")));
	}

	@Test
	void aNewSessionStopsACallThatIsJustStarting() throws Exception {
		String sid = initialize();
		registry.register("wait", "Waits until cancelled", ToolRegistry.Hints.READ, ToolRegistry.noArgs(), (_, cancelled) -> {
			cancelled.toCompletableFuture().get(5, TimeUnit.SECONDS);
			return ToolResult.ok("stopped");
		});
		CompletableFuture<JsonObject> call;
		// Looking up the tool needs this lock: it holds the call between the check of its session and its start.
		synchronized (registry) {
			call = callInBackground(sid, "wait");
			waitUntilAServerThreadIsBlocked();
			initialize();
		}
		assertEquals("stopped", text(call.get(10, TimeUnit.SECONDS).getAsJsonObject("result")));
	}

	private static void waitUntilAServerThreadIsBlocked() throws InterruptedException {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
		while (Thread.getAllStackTraces().keySet().stream()
			.noneMatch(t -> t.getName().startsWith("wayfarer-mcp-") && t.getState() == Thread.State.BLOCKED)) {
			assertTrue(System.nanoTime() < deadline, "the call should have come to the tool");
			Thread.sleep(1);
		}
	}

	@Test
	void endingTheSessionStopsItsCalls() throws Exception {
		String sid = initialize();
		CompletableFuture<JsonObject> call = callUntilCancelled(sid, new AtomicReference<>());
		http.send(HttpRequest.newBuilder(uri).DELETE().header("Authorization", auth).header("Mcp-Session-Id", sid).build(),
			HttpResponse.BodyHandlers.ofString());
		assertEquals("stopped", text(call.get(5, TimeUnit.SECONDS).getAsJsonObject("result")));
	}

	@Test
	void otherComputersCannotConnect() throws Exception {
		// What they would connect to: an address of this computer in its network.
		var address = NetworkInterface.networkInterfaces().flatMap(NetworkInterface::inetAddresses)
			.filter(a -> a instanceof Inet4Address && !a.isLoopbackAddress()).findFirst();
		assumeTrue(address.isPresent(), "this computer is in no network");
		try (Socket socket = new Socket()) {
			assertThrows(IOException.class, () -> socket.connect(new InetSocketAddress(address.get(), uri.getPort()), 1000));
		}
	}

	@Test
	void startsOnTheNextFreePortAndOnlyOnce() throws Exception {
		int used = uri.getPort();
		try (McpServer other = new McpServer(registry, token, "test")) {
			int port = other.start(used);
			assertNotEquals(used, port);
			assertThrows(IllegalStateException.class, () -> other.start(used));
		}
	}

	@Test
	void failsWhenEveryPortIsTaken() throws Exception {
		try (ServerSocket taken = new ServerSocket(65535, 1, InetAddress.getByName("127.0.0.1"));
			McpServer other = new McpServer(registry, token, "test")) {
			assertThrows(BindException.class, () -> other.start(taken.getLocalPort()));
		}
	}

	@Test
	void tokensAreLongAndRandom() {
		assertThrows(IllegalArgumentException.class, () -> {
			try (var _ = new McpServer(registry, "short", "test")) {
				// The constructor throws before there is anything to close.
			}
		});
		assertThrows(IllegalArgumentException.class, () -> {
			try (var _ = new McpServer(registry, null, "test")) {
				// The constructor throws before there is anything to close.
			}
		});
		assertEquals(64, McpServer.newToken().length());
		assertNotEquals(McpServer.newToken(), McpServer.newToken());
	}

	@Test
	void closeStopsTheServer() {
		server.close();
		assertThrows(ConnectException.class, () -> post(INIT, null));
	}
}
