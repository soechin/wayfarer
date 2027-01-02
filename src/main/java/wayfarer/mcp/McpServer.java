package wayfarer.mcp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import wayfarer.core.result.ToolResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * MCP Streamable HTTP server.
 * Binds only to 127.0.0.1; every request needs the Bearer token; one MCP session at a time; responses are plain JSON. The one SSE stream, for GET, carries no
 * messages: it shows that the client is still there.
 */
public final class McpServer implements AutoCloseable {
	private static final Logger LOG = LoggerFactory.getLogger("wayfarer");
	/** Newest first; an unknown requested version falls back to the first. */
	public static final List<String> SUPPORTED_PROTOCOLS = List.of("2025-11-25", "2025-06-18", "2025-03-26");
	/**
	 * Design choice: 1 MiB only stops a runaway client from filling memory. Derived: the longest call writes a whole book with write_text, 100 pages
	 * of 1024 characters. Each takes at most 6 bytes, as a JSON escape, so that is about 600 KB. Cost: a request over 1 MiB is refused with 413.
	 */
	private static final int MAX_BODY = 1 << 20;
	/**
	 * Design choice: room for other games or programs on the ports above the preferred one. Cost: the server does not
	 * start if this many ports in a row are taken.
	 */
	private static final int PORT_ATTEMPTS = 50;
	/** Derived: 32 random bytes are 256 bits, beyond guessing. */
	private static final int TOKEN_BYTES = 32;
	/** Derived: 32 hex characters carry 128 bits, the least a token may have. */
	private static final int MIN_TOKEN_LENGTH = 32;
	/**
	 * Design choice: one client usually sends one request at a time, a few at most. Cost: a ninth request in flight
	 * waits for a free thread.
	 */
	private static final int THREADS = 8;
	/** The largest TCP port number. */
	private static final int MAX_PORT = 0xFFFF;
	/** RFC 6750: the Authorization header carries {@code Bearer <token>}. */
	private static final String BEARER = "Bearer ";
	/**
	 * JSON-RPC 2.0 leaves -32000 to -32099 to the server; design choice: the first one after -32000 for an MCP
	 * session id that is no longer current.
	 */
	private static final int SESSION_EXPIRED = -32001;
	/**
	 * Design choice, in milliseconds: how often a client that listens is sent {@link #NOTHING}, because only a write that fails shows that it has gone. Measured
	 * with Claude Code 2.1.358: that is at most two of them later. Cost: until then the AI counts as playing.
	 */
	private static final long SIGN_EVERY = 2000;
	/**
	 * Derived, in milliseconds: how long a client whose stream has ended has to open another one before it counts as gone. That of the MCP SDK for TypeScript tries it
	 * after 1 second, and once more 1.5 seconds later ({@code DEFAULT_STREAMABLE_HTTP_RECONNECTION_OPTIONS} in its {@code streamableHttp.ts}); half a second more is for
	 * the way. Cost: when the AI has gone, the player goes on for so much longer with what it has told them.
	 */
	static final long COMES_BACK = 3000;
	/** SSE: a line that begins with a colon is a comment, which the client leaves out. */
	private static final byte[] NOTHING = ":\n\n".getBytes(StandardCharsets.UTF_8);
	private static final Gson GSON = new Gson();

	/** A tool call that is running; a client may use the ids of an earlier session again. */
	private record Call(String session, JsonElement id) {
	}

	private final Map<Call, CompletableFuture<Void>> running = new ConcurrentHashMap<>();
	private final ToolRegistry registry;
	private final String token;
	private final String serverVersion;
	private HttpServer http;
	private ExecutorService executor;
	/** The id of the current session, or null. Replaced in one step, so that a request for an old session cannot end a new one. */
	private final AtomicReference<String> session = new AtomicReference<>();
	/** The session of each stream on which a client listens now. */
	private final List<String> listening = new CopyOnWriteArrayList<>();

	public McpServer(ToolRegistry registry, String token, String serverVersion) {
		if (token == null || token.length() < MIN_TOKEN_LENGTH) throw new IllegalArgumentException("token too short");
		this.registry = registry;
		this.token = token;
		this.serverVersion = serverVersion;
	}

	/** A random 256-bit token in hex. */
	public static String newToken() {
		byte[] b = new byte[TOKEN_BYTES];
		new SecureRandom().nextBytes(b);
		return HexFormat.of().formatHex(b);
	}

	/** Tries ports from {@code preferredPort} upward and returns the one in use. */
	public synchronized int start(int preferredPort) throws IOException {
		if (http != null) throw new IllegalStateException("already started");
		InetAddress loopback = InetAddress.getByName("127.0.0.1");
		int last = Math.min(preferredPort + PORT_ATTEMPTS - 1, MAX_PORT);
		for (int p = preferredPort; http == null; p++) {
			try {
				http = HttpServer.create(new InetSocketAddress(loopback, p), 0);
			} catch (BindException e) {
				if (p == last) throw e;
			}
		}
		AtomicInteger n = new AtomicInteger();
		executor = Executors.newFixedThreadPool(THREADS, r -> {
			Thread t = new Thread(r, "wayfarer-mcp-" + n.incrementAndGet());
			t.setDaemon(true);
			return t;
		});
		http.setExecutor(executor);
		http.createContext("/mcp", this::handle);
		http.start();
		return http.getAddress().getPort();
	}

	@Override
	public synchronized void close() {
		if (http != null) {
			http.stop(0);
			http = null;
		}
		if (executor != null) {
			executor.shutdownNow();
			executor = null;
		}
	}

	// ---- HTTP ----

	private void handle(HttpExchange ex) throws IOException {
		try (ex) {
			if (!authorized(ex)) return;
			switch (ex.getRequestMethod()) {
				case "POST" -> {
					try {
						handlePost(ex);
					} catch (RuntimeException e) {
						LOG.error("MCP request failed", e);
						send(ex, 500, rpcError(JsonNull.INSTANCE, -32603, "Internal error: " + e.getClass().getSimpleName()));
					}
				}
				case "GET" -> handleListen(ex);
				case "DELETE" -> {
					endSession(ex.getRequestHeaders().getFirst("Mcp-Session-Id"));
					send(ex, 200, null);
				}
				default -> {
					ex.getResponseHeaders().add("Allow", "GET, POST, DELETE");
					send(ex, 405, null);
				}
			}
		}
	}

	private boolean authorized(HttpExchange ex) throws IOException {
		String origin = ex.getRequestHeaders().getFirst("Origin");
		if (origin != null && !isLocalOrigin(origin)) {
			drain(ex);
			send(ex, 403, null);
			return false;
		}
		String auth = ex.getRequestHeaders().getFirst("Authorization");
		if (auth == null || !auth.startsWith(BEARER) || !constantTimeEquals(auth.substring(BEARER.length()).trim(), token)) {
			drain(ex);
			ex.getResponseHeaders().add("WWW-Authenticate", "Bearer");
			send(ex, 401, null);
			return false;
		}
		return true;
	}

	/** Read the body before rejecting; otherwise the connection is cut and the client only sees EOF. */
	private static void drain(HttpExchange ex) throws IOException {
		try (InputStream in = ex.getRequestBody()) {
			in.skip(MAX_BODY);
		}
	}

	static boolean isLocalOrigin(String origin) {
		try {
			String host = URI.create(origin).getHost();
			return "127.0.0.1".equals(host) || "localhost".equals(host) || "[::1]".equals(host);
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	private static boolean constantTimeEquals(String a, String b) {
		return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
	}

	/**
	 * Holds the stream open on which a client listens for messages of the server, until the client has gone or its session is over. There are no messages. But
	 * Claude Code listens from when it connects until it ends, and nothing else tells how long it is there: it does not end its session (both measured with
	 * version 2.1.358). So when it has gone, nobody waits for its calls any more. One that never listens keeps them, because nobody knows when it goes.
	 */
	private void handleListen(HttpExchange ex) throws IOException {
		String sid = ex.getRequestHeaders().getFirst("Mcp-Session-Id");
		if (!isCurrent(ex, sid, JsonNull.INSTANCE)) return;
		ex.getResponseHeaders().set("Content-Type", "text/event-stream");
		ex.getResponseHeaders().set("Cache-Control", "no-cache");
		ex.sendResponseHeaders(200, 0);
		listening.add(sid);
		registry.listens(true);
		boolean gone = false;
		try (OutputStream os = ex.getResponseBody()) {
			while (sid.equals(session.get())) {
				os.write(NOTHING);
				os.flush();
				Thread.sleep(SIGN_EVERY);
			}
		} catch (IOException e) {
			LOG.debug("The client has stopped to listen", e);
			gone = true;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt(); // close
		} finally {
			listening.remove(sid);
			registry.listens(false);
		}
		if (gone) cancelUnlessItComesBack(sid);
	}

	/** Cancels the calls of a client that has stopped to listen, unless it listens on another stream, or does so again soon. */
	private void cancelUnlessItComesBack(String sid) {
		try {
			Thread.sleep(COMES_BACK);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt(); // close
			return;
		}
		if (!listening.contains(sid)) cancelCalls(sid);
	}

	/** Whether this is the current session; answers the request otherwise. */
	private boolean isCurrent(HttpExchange ex, String sid, JsonElement id) throws IOException {
		String current = session.get();
		if (current == null || sid == null) {
			send(ex, 400, rpcError(id, -32600, "initialize first"));
			return false;
		}
		if (!sid.equals(current)) {
			send(ex, 404, rpcError(id, SESSION_EXPIRED, "session expired; reconnect"));
			return false;
		}
		return true;
	}

	// ---- JSON-RPC ----

	private void handlePost(HttpExchange ex) throws IOException {
		byte[] body;
		try (InputStream in = ex.getRequestBody()) {
			body = in.readNBytes(MAX_BODY + 1);
		}
		if (body.length > MAX_BODY) {
			send(ex, 413, null);
			return;
		}
		JsonElement parsed;
		try {
			parsed = JsonParser.parseString(new String(body, StandardCharsets.UTF_8));
		} catch (JsonParseException e) {
			send(ex, 400, rpcError(JsonNull.INSTANCE, -32700, "Parse error"));
			return;
		}
		if (!parsed.isJsonObject()) {
			// JSON-RPC batches are not part of MCP since 2025-06-18.
			send(ex, 400, rpcError(JsonNull.INSTANCE, -32600, "Invalid Request"));
			return;
		}
		JsonObject msg = parsed.getAsJsonObject();
		JsonElement id = msg.get("id");
		if (msg.has("method") && !isString(msg.get("method"))) {
			send(ex, 400, rpcError(JsonNull.INSTANCE, -32600, "Invalid Request: method must be a string"));
			return;
		}
		if (!msg.has("method")) {
			// A response from the client; this server never sends requests, so just accept it.
			send(ex, 202, null);
			return;
		}
		String method = msg.get("method").getAsString();
		JsonObject params = msg.has("params") && msg.get("params").isJsonObject() ? msg.getAsJsonObject("params") : new JsonObject();

		if ("initialize".equals(method)) {
			handleInitialize(ex, params, id);
			return;
		}
		String sid = ex.getRequestHeaders().getFirst("Mcp-Session-Id");
		if (!isCurrent(ex, sid, id)) return;
		String version = ex.getRequestHeaders().getFirst("MCP-Protocol-Version");
		if (version != null && !SUPPORTED_PROTOCOLS.contains(version)) {
			// MCP: an unsupported version gets 400; without the header the version agreed on in initialize holds.
			send(ex, 400, rpcError(id, -32600, "unsupported MCP-Protocol-Version: " + version));
			return;
		}
		if (id == null || id.isJsonNull()) {
			// A notification needs no answer. A call that is unknown or already over cannot be cancelled any more.
			if ("notifications/cancelled".equals(method)) {
				CompletableFuture<Void> cancelled = running.get(new Call(sid, params.get("requestId")));
				if (cancelled != null) cancelled.complete(null);
			}
			send(ex, 202, null);
			return;
		}
		switch (method) {
			case "ping" -> send(ex, 200, rpcResult(id, new JsonObject()));
			case "tools/list" -> {
				JsonObject r = new JsonObject();
				r.add("tools", registry.listJson());
				send(ex, 200, rpcResult(id, r));
			}
			case "tools/call" -> handleCall(ex, params, new Call(sid, id));
			default -> send(ex, 200, rpcError(id, -32601, "Method not found: " + method));
		}
	}

	private void handleInitialize(HttpExchange ex, JsonObject params, JsonElement id) throws IOException {
		JsonObject ci = params.has("clientInfo") && params.get("clientInfo").isJsonObject() ? params.getAsJsonObject("clientInfo") : null;
		boolean badTypes = params.has("protocolVersion") && !isString(params.get("protocolVersion"))
			|| params.has("clientInfo") && ci == null
			|| ci != null && (ci.has("name") && !isString(ci.get("name")) || ci.has("version") && !isString(ci.get("version")));
		if (badTypes) {
			send(ex, 400, rpcError(id, -32602, "Invalid params: protocolVersion, clientInfo.name and clientInfo.version must be strings"));
			return;
		}
		String requested = params.has("protocolVersion") ? params.get("protocolVersion").getAsString() : null;
		String version = requested != null && SUPPORTED_PROTOCOLS.contains(requested) ? requested : SUPPORTED_PROTOCOLS.getFirst();
		String newSid = newToken();
		cancelCalls(session.getAndSet(newSid)); // A new initialize replaces the old session.
		registry.connected();

		JsonObject result = new JsonObject();
		result.addProperty("protocolVersion", version);
		JsonObject tools = new JsonObject();
		tools.addProperty("listChanged", false);
		JsonObject caps = new JsonObject();
		caps.add("tools", tools);
		result.add("capabilities", caps);
		JsonObject info = new JsonObject();
		info.addProperty("name", "wayfarer");
		info.addProperty("version", serverVersion);
		result.add("serverInfo", info);

		ex.getResponseHeaders().add("Mcp-Session-Id", newSid);
		send(ex, 200, rpcResult(id, result));
	}

	/** Ends the session with this id, unless it is over or another one has replaced it. */
	private void endSession(String id) {
		String current = session.get();
		if (current != null && current.equals(id) && session.compareAndSet(current, null)) cancelCalls(current);
	}

	/** Cancels the calls of a session that is over or whose client has gone, because nobody waits for them any more. Those of the next one go on. */
	private void cancelCalls(String over) {
		running.forEach((call, cancelled) -> {
			if (call.session().equals(over)) cancelled.complete(null);
		});
	}

	/** Runs a tool and answers. A cancelled call is answered too: HTTP needs a reply, and the client ignores it. */
	private void handleCall(HttpExchange ex, JsonObject params, Call call) throws IOException {
		JsonElement id = call.id();
		if (!isString(params.get("name"))) {
			send(ex, 200, rpcError(id, -32602, "missing tool name"));
			return;
		}
		String name = params.get("name").getAsString();
		if (!registry.has(name)) {
			send(ex, 200, rpcError(id, -32602, "unknown tool: " + name));
			return;
		}
		JsonObject args = params.has("arguments") && params.get("arguments").isJsonObject()
			? params.getAsJsonObject("arguments") : new JsonObject();
		CompletableFuture<Void> cancelled = new CompletableFuture<>();
		if (running.putIfAbsent(call, cancelled) != null) {
			// MCP: a client never uses an id twice in a session. With two calls of one id, the first could not be cancelled any more.
			send(ex, 400, rpcError(id, -32600, "Invalid Request: a call with this id is still running"));
			return;
		}
		// The session can have changed since this request was checked, before the call was there to be cancelled.
		if (!call.session().equals(session.get())) cancelled.complete(null);
		ToolResult result;
		try {
			result = registry.call(name, args, cancelled);
		} finally {
			running.remove(call);
		}
		send(ex, 200, rpcResult(id, toCallResult(result)));
	}

	/**
	 * The text, and after it the picture if there is one. No structuredContent: when that is present Claude Code hands only that to the model
	 * and drops the text. Error codes and hints are part of the text.
	 */
	static JsonObject toCallResult(ToolResult tr) {
		JsonObject text = new JsonObject();
		text.addProperty("type", "text");
		text.addProperty("text", tr.text());
		JsonArray content = new JsonArray();
		content.add(text);
		if (tr.picture() != null) {
			JsonObject picture = new JsonObject();
			picture.addProperty("type", "image");
			picture.addProperty("data", tr.picture().base64());
			picture.addProperty("mimeType", tr.picture().mimeType());
			content.add(picture);
		}
		JsonObject r = new JsonObject();
		r.add("content", content);
		r.addProperty("isError", !tr.ok());
		return r;
	}

	private static boolean isString(JsonElement e) {
		return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString();
	}

	private static JsonObject rpcResult(JsonElement id, JsonObject result) {
		JsonObject o = new JsonObject();
		o.addProperty("jsonrpc", "2.0");
		o.add("id", id == null ? JsonNull.INSTANCE : id);
		o.add("result", result);
		return o;
	}

	private static JsonObject rpcError(JsonElement id, int code, String message) {
		JsonObject e = new JsonObject();
		e.addProperty("code", code);
		e.addProperty("message", message);
		JsonObject o = new JsonObject();
		o.addProperty("jsonrpc", "2.0");
		o.add("id", id == null ? JsonNull.INSTANCE : id);
		o.add("error", e);
		return o;
	}

	private static void send(HttpExchange ex, int status, JsonObject body) throws IOException {
		if (body == null) {
			ex.sendResponseHeaders(status, -1);
			return;
		}
		byte[] b = GSON.toJson(body).getBytes(StandardCharsets.UTF_8);
		ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
		ex.sendResponseHeaders(status, b.length);
		try (OutputStream os = ex.getResponseBody()) {
			os.write(b);
		}
	}
}
