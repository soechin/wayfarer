package wayfarer.gametest;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import wayfarer.client.ClientThread;
import wayfarer.core.control.WaitLimits;
import wayfarer.mcp.RuntimeFile;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

/** Stands in for the AI: calls the mod's tools over HTTP, using the connection info the mod wrote. */
public final class McpTestClient {
	private static final Gson GSON = new Gson();
	/**
	 * Derived: the longest call at the normal speed of the game, after coming down first, and twice what the mod waits for a stuck client thread
	 * ({@link ClientThread#TIMEOUT_MS}), so that such a thread shows up as the mod's TIMEOUT answer and not as the test giving up. Cost: a call that
	 * hangs otherwise takes this long, 153 seconds, to fail the test.
	 */
	private static final Duration REQUEST_TIMEOUT = Duration.ofMillis((long) (WaitLimits.COMING_DOWN + WaitLimits.LONGEST_CALL) * SharedConstants.MILLIS_PER_TICK
		+ 2 * ClientThread.TIMEOUT_MS);
	/** Design choice: connecting to 127.0.0.1 is immediate; a few seconds only covers a busy machine. */
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
	/** Design choice: how often the test looks whether a call is still on its way. It takes some 5 ms, so this costs next to nothing. */
	private static final long LOOK_NANOS = 100_000;
	/** The call that was sent last. */
	private static volatile Call sent;
	/** The longest that a call waits for something in the game before it gives up. */
	private static volatile long patience = Long.MAX_VALUE;
	/** Whether a call gives up at once what it waits for next. */
	private static volatile boolean givesUpAtOnce;
	/** The call that a thread of the server runs. */
	private static final ThreadLocal<Call> RUNS = new ThreadLocal<>();

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
	private final AtomicInteger ids = new AtomicInteger();
	private final URI uri;
	private final String token;
	private String session;

	private McpTestClient(URI uri, String token) {
		this.uri = uri;
		this.token = token;
	}

	public static McpTestClient connect() throws Exception {
		JsonObject info = JsonParser.parseString(Files.readString(RuntimeFile.home().orElseThrow().resolve(RuntimeFile.NAME))).getAsJsonObject();
		McpTestClient c = new McpTestClient(URI.create(info.get("url").getAsString()), info.get("token").getAsString());
		JsonObject params = new JsonObject();
		params.addProperty("protocolVersion", "2025-06-18");
		params.add("capabilities", new JsonObject());
		HttpResponse<String> r = c.post(c.request("initialize", params));
		if (r.statusCode() != 200) throw new AssertionError("initialize failed: HTTP " + r.statusCode());
		c.session = r.headers().firstValue("Mcp-Session-Id").orElseThrow();
		return c;
	}

	/** Calls a tool without arguments; see {@link #call(ClientGameTestContext, String, JsonObject)}. */
	public String call(ClientGameTestContext ctx, String tool) {
		return call(ctx, tool, new JsonObject());
	}

	/**
	 * Calls a tool and returns its text. The game does not advance while the test thread waits,
	 * so this keeps ticking until the answer arrives.
	 */
	public String call(ClientGameTestContext ctx, String tool, JsonObject args) {
		return await(ctx, tool, send(tool, args));
	}

	/** To be called on the thread that runs a tool call, before it does anything. */
	public static void begins() {
		RUNS.set(sent);
	}

	/** To be called on the thread that runs a tool call when it begins to wait for something that happens in the game. */
	public static void waitsFor(Future<?> event) {
		Call call = RUNS.get();
		// A test can also run a tool by itself.
		if (call != null) call.event = event;
	}

	/** Whether the AI has thought before the call that this thread runs. */
	public static boolean hasThought() {
		Call call = RUNS.get();
		return call == null || call.thought;
	}

	/** Calls that begin from now on give up after so many milliseconds at the latest, and not after the minutes that some have; null for as long as usual. */
	static void giveUpAfter(Long ms) {
		patience = ms == null ? Long.MAX_VALUE : ms;
	}

	/** What {@code get_status} answers when the player does not let the AI go on for as long as it waits for that. Here no time passes meanwhile. */
	String statusInPause(ClientGameTestContext ctx) {
		givesUpAtOnce = true;
		return call(ctx, "get_status");
	}

	/** To be asked in place of how long a call waits for something in the game. */
	public static long shortened(long ms) {
		if (!givesUpAtOnce) return Math.min(ms, patience);
		givesUpAtOnce = false;
		return 0;
	}

	/**
	 * Sends a tool call without waiting for the reply, so the test can act in the game while the tool runs. The scenes are on narrow floors high in the air, where
	 * goto ends beside a drop that kills only with anyway=true, so that is what they say as long as they do not give it themselves.
	 */
	public CompletableFuture<HttpResponse<String>> send(String tool, JsonObject args) {
		return send(tool, args, true);
	}

	/** Like {@link #call(ClientGameTestContext, String, JsonObject)}, for a call that the AI has sent together with the one before, whose reply it had not read. */
	public String callNext(ClientGameTestContext ctx, String tool, JsonObject args) {
		return await(ctx, tool, send(tool, args, false));
	}

	private CompletableFuture<HttpResponse<String>> send(String tool, JsonObject args, boolean thought) {
		JsonObject params = new JsonObject();
		if (tool.equals("goto") && !args.has("anyway")) args.addProperty("anyway", true);
		params.addProperty("name", tool);
		params.add("arguments", args);
		JsonObject request = request("tools/call", params);
		Call call = new Call(thought);
		sent = call;
		CompletableFuture.runAsync(() -> {
			try {
				call.complete(post(request));
			} catch (Exception e) {
				call.completeExceptionally(new AssertionError(tool + " did not answer", e));
			}
		});
		call.arrive();
		return call;
	}

	/** Cancels the call sent last, as an AI does that no longer wants the answer. */
	public void cancelLast() {
		JsonObject params = new JsonObject();
		params.addProperty("requestId", ids.get());
		JsonObject notification = request("notifications/cancelled", params);
		notification.remove("id");
		try {
			post(notification);
		} catch (Exception e) {
			throw new AssertionError("cannot cancel", e);
		}
	}

	/** Listens to the server until the stream is closed, as Claude Code does until it ends. */
	public InputStream listen() {
		HttpRequest request = HttpRequest.newBuilder(uri).GET().header("Accept", "text/event-stream").header("Authorization", "Bearer " + token)
			.header("Mcp-Session-Id", session).build();
		try {
			HttpResponse<InputStream> r = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
			if (r.statusCode() != 200) throw new AssertionError("cannot listen: HTTP " + r.statusCode());
			return r.body();
		} catch (IOException | InterruptedException e) {
			throw new AssertionError("cannot listen", e);
		}
	}

	/** Ticks until a call from {@link #send} answers, and returns its text. */
	public String await(ClientGameTestContext ctx, String tool, CompletableFuture<HttpResponse<String>> f) {
		while (!f.isDone()) ctx.waitTick();
		return text(tool, f.join());
	}

	/** The text of a reply. */
	static String text(String tool, HttpResponse<String> reply) {
		JsonObject o = JsonParser.parseString(reply.body()).getAsJsonObject();
		if (o.has("error")) throw new AssertionError(tool + ": " + o.getAsJsonObject("error"));
		return o.getAsJsonObject("result").getAsJsonArray("content").get(0).getAsJsonObject().get("text").getAsString();
	}

	private JsonObject request(String method, JsonObject params) {
		JsonObject o = new JsonObject();
		o.addProperty("jsonrpc", "2.0");
		o.addProperty("id", ids.incrementAndGet());
		o.addProperty("method", method);
		o.add("params", params);
		return o;
	}

	private HttpResponse<String> post(JsonObject body) throws Exception {
		var b = HttpRequest.newBuilder(uri).timeout(REQUEST_TIMEOUT)
			.header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream")
			.header("Authorization", "Bearer " + token)
			.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)));
		if (session != null) b.header("Mcp-Session-Id", session);
		return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
	}

	/**
	 * The reply to a call. The game goes on only while the call waits for something in it, and stands still while the call or the reply is on its way:
	 * otherwise it would go on meanwhile, for the more ticks the busier the computer is.
	 */
	private static final class Call extends CompletableFuture<HttpResponse<String>> {
		/** What it waits for in the game, or has waited for last; null before that. */
		private volatile Future<?> event;
		/** Whether the AI has read the replies before it. */
		private final boolean thought;

		Call(boolean thought) {
			this.thought = thought;
		}

		/** Waits until it needs the game, or is answered, which some are without the game. */
		void arrive() {
			while (!super.isDone() && (event == null || event.isDone())) LockSupport.parkNanos(LOOK_NANOS);
		}

		/** Whoever asks this lets the game go on until it is so. */
		@Override
		public boolean isDone() {
			arrive();
			return super.isDone();
		}
	}
}
