package com.wayfarer.gametest;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wayfarer.mcp.RuntimeFile;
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
	private static final int CALL_TIMEOUT_TICKS = 20 * 30;

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
	private final AtomicInteger ids = new AtomicInteger();
	private final URI uri;
	private final String token;
	private String session;

	private McpTestClient(URI uri, String token) {
		this.uri = uri;
		this.token = token;
	}

	public static McpTestClient connect() throws Exception {
		JsonObject info = JsonParser.parseString(Files.readString(RuntimeFile.defaultHome().resolve(RuntimeFile.NAME))).getAsJsonObject();
		McpTestClient c = new McpTestClient(URI.create(info.get("url").getAsString()), info.get("token").getAsString());
		JsonObject params = new JsonObject();
		params.addProperty("protocolVersion", "2025-06-18");
		params.add("capabilities", new JsonObject());
		HttpResponse<String> r = c.post(c.request("initialize", params));
		if (r.statusCode() != 200) throw new AssertionError("initialize failed: HTTP " + r.statusCode());
		c.session = r.headers().firstValue("Mcp-Session-Id").orElseThrow();
		return c;
	}

	/**
	 * Calls a tool and returns its text. The game does not advance while the test thread waits,
	 * so this keeps ticking until the answer arrives.
	 */
	public String call(ClientGameTestContext ctx, String tool) {
		JsonObject params = new JsonObject();
		params.addProperty("name", tool);
		CompletableFuture<HttpResponse<String>> f = CompletableFuture.supplyAsync(() -> {
			try {
				return post(request("tools/call", params));
			} catch (Exception e) {
				throw new RuntimeException(e);
			}
		});
		for (int i = 0; i < CALL_TIMEOUT_TICKS && !f.isDone(); i++) ctx.waitTick();
		if (!f.isDone()) throw new AssertionError(tool + " did not answer within " + CALL_TIMEOUT_TICKS + " ticks");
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
		var b = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30))
			.header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream")
			.header("Authorization", "Bearer " + token)
			.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)));
		if (session != null) b.header("Mcp-Session-Id", session);
		return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
	}
}
