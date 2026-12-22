package wayfarer.gametest;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import wayfarer.client.ClientThread;
import wayfarer.mcp.RuntimeFile;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/** Stands in for the AI: calls the mod's tools over HTTP, using the connection info the mod wrote. */
public final class McpTestClient {
	private static final Gson GSON = new Gson();
	/**
	 * Design choice: far longer than {@link ClientThread#TIMEOUT_MS}, so a stuck client thread shows up as the mod's
	 * TIMEOUT answer, not as the test giving up. Cost: a hung call takes this long to fail the test.
	 */
	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
	/** Design choice: connecting to 127.0.0.1 is immediate; a few seconds only covers a busy machine. */
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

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

	/** Sends a tool call without waiting, so the test can act in the game while the tool runs. */
	public CompletableFuture<HttpResponse<String>> send(String tool, JsonObject args) {
		JsonObject params = new JsonObject();
		params.addProperty("name", tool);
		params.add("arguments", args);
		JsonObject request = request("tools/call", params);
		return CompletableFuture.supplyAsync(() -> {
			try {
				return post(request);
			} catch (Exception e) {
				throw new AssertionError(tool + " did not answer", e);
			}
		});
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

	/** Ticks until a call from {@link #send} answers, and returns its text. */
	public String await(ClientGameTestContext ctx, String tool, CompletableFuture<HttpResponse<String>> f) {
		while (!f.isDone()) ctx.waitTick();
		JsonObject o = JsonParser.parseString(f.join().body()).getAsJsonObject();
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
}
