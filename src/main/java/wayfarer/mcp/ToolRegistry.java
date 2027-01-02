package wayfarer.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import wayfarer.core.control.Control;
import wayfarer.core.observe.News;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

/** Every tool's name, description, argument schema, MCP annotations and handler. */
public final class ToolRegistry {
	private static final Logger LOG = LoggerFactory.getLogger("wayfarer");

	@FunctionalInterface
	public interface Handler {
		ToolResult call(JsonObject args) throws Exception;
	}

	/** A tool that takes a while, and stops when the client cancels the call. */
	@FunctionalInterface
	public interface LongHandler {
		/** @param cancelled completes when the client cancels the call, and never otherwise */
		ToolResult call(JsonObject args, CompletionStage<Void> cancelled) throws Exception;
	}

	/** MCP tool annotations, so clients can tell read-only observation from actions that change the world. */
	public record Hints(boolean readOnly, boolean destructive, boolean idempotent) {
		/** Only reads state. */
		public static final Hints READ = new Hints(true, false, true);
		/** Moves the player, what they carry or a pet, and at most opens a door on the way and closes it again; asking again for the same changes nothing more. */
		public static final Hints MOVE = new Hints(false, false, true);
		/** Breaks blocks; asking again can break what has come into the same place. */
		public static final Hints BREAK = new Hints(false, true, false);
		/** Adds blocks; asking again can add to what is there, such as a second slab to the first. */
		public static final Hints PLACE = new Hints(false, false, false);
		/** Moves items between what the player carries and a block; asking again can move more. */
		public static final Hints STORE = new Hints(false, false, false);
		/** Uses up items to make others; asking again uses up more. */
		public static final Hints CRAFT = new Hints(false, true, false);
		/** Uses an item, which can use it up or take something away from the world; asking again does it once more. */
		public static final Hints USE = new Hints(false, true, false);
		/** Switches a block, which can set off anything that is connected with it; asking again can switch it back. */
		public static final Hints SWITCH = new Hints(false, true, false);
		/** Takes an animal to another place; asking again takes another one there. */
		public static final Hints LEAD = new Hints(false, false, false);
		/** Replaces or removes what the AI has written before; asking again for the same changes nothing more. */
		public static final Hints NOTE = new Hints(false, true, true);
		/** Writes on a sign or in a book, over the text there when it is told to; asking again can go into another book, because their numbers can change. */
		public static final Hints WRITE = new Hints(false, true, false);
		/** Talks to other players; asking again says it once more. */
		public static final Hints SAY = new Hints(false, false, false);

		JsonObject json() {
			JsonObject o = new JsonObject();
			o.addProperty("readOnlyHint", readOnly);
			if (!readOnly) {
				o.addProperty("destructiveHint", destructive);
				o.addProperty("idempotentHint", idempotent);
			}
			// The tools reach nothing outside of the game.
			o.addProperty("openWorldHint", false);
			return o;
		}
	}

	public record Tool(String name, String description, Hints hints, JsonObject inputSchema, LongHandler handler) {
	}

	/**
	 * Derived: the Claude API allows tool names of up to 64 characters, and Claude Code names an MCP tool
	 * {@code mcp__wayfarer__<name>}, which leaves 49.
	 */
	public static final int MAX_NAME_LENGTH = 64 - "mcp__wayfarer__".length();
	/**
	 * Derived: Claude Code cuts off what a description has beyond this many characters and tells neither the AI nor anybody else
	 * (code.claude.com/docs/en/mcp; 2,048 before its version 2.1.296).
	 */
	public static final int MAX_DESCRIPTION_LENGTH = 4096;
	private static final Pattern NAME = Pattern.compile("[a-z][a-z0-9_]{0," + (MAX_NAME_LENGTH - 1) + "}");

	private final Map<String, Tool> tools = new LinkedHashMap<>();
	private final Control control;
	private final List<News> news;

	/**
	 * @param control every call is checked against it first, so a paused AI cannot run tools
	 * @param news    what the replies of all tools tell besides their own answer
	 */
	public ToolRegistry(Control control, News... news) {
		this.control = control;
		this.news = List.of(news);
	}

	/** The input schema of a tool that takes no arguments. */
	public static JsonObject noArgs() {
		JsonObject o = new JsonObject();
		o.addProperty("type", "object");
		o.add("properties", new JsonObject());
		o.addProperty("additionalProperties", false);
		return o;
	}

	public ToolRegistry register(String name, String description, Hints hints, JsonObject schema, Handler handler) {
		return register(name, description, hints, schema, (args, _) -> handler.call(args));
	}

	public synchronized ToolRegistry register(String name, String description, Hints hints, JsonObject schema, LongHandler handler) {
		if (!NAME.matcher(name).matches()) throw new IllegalArgumentException("bad tool name: " + name);
		if (description.length() > MAX_DESCRIPTION_LENGTH) throw new IllegalArgumentException("the description of " + name + " is too long: " + description.length());
		if (tools.containsKey(name)) throw new IllegalArgumentException("tool already registered: " + name);
		tools.put(name, new Tool(name, description, hints, schema, handler));
		return this;
	}

	public synchronized boolean has(String name) {
		return tools.containsKey(name);
	}

	public synchronized JsonArray listJson() {
		JsonArray arr = new JsonArray();
		for (Tool t : tools.values()) {
			JsonObject o = new JsonObject();
			o.addProperty("name", t.name());
			o.addProperty("description", t.description());
			o.add("inputSchema", t.inputSchema().deepCopy());
			o.add("annotations", t.hints().json());
			arr.add(o);
		}
		return arr;
	}

	/** An AI has connected, which can be another one than before. */
	public void connected() {
		news.forEach(News::connected);
	}

	/** An AI has begun to listen to the server, or has stopped to. */
	public void listens(boolean begins) {
		control.playing().listens(begins);
	}

	/**
	 * Runs a tool, unless it does not know one of the arguments. Exceptions from the handler become INVALID_ARGUMENT, TIMEOUT or INTERNAL errors; they never
	 * escape. A success ends with the news, if there is any; an error stays one line, and the news waits for the next success. So it does when
	 * the client has cancelled the call, because then nobody reads the answer.
	 *
	 * @param name      a tool that is registered, see {@link #has}
	 * @param cancelled completes when the client cancels the call
	 */
	public ToolResult call(String name, JsonObject args, CompletionStage<Void> cancelled) {
		Tool t;
		synchronized (this) {
			t = tools.get(name);
		}
		news.forEach(News::callBegins);
		try {
			return answer(t, args, cancelled);
		} finally {
			news.forEach(News::callEnds);
		}
	}

	private ToolResult answer(Tool t, JsonObject args, CompletionStage<Void> cancelled) {
		ToolResult refused = control.admit(t.name());
		if (refused != null) return refused;
		ToolResult result = run(t, args, cancelled);
		// Nobody reads it, and a call that the AI has cancelled itself has not failed.
		if (cancelled.toCompletableFuture().isDone()) return result;
		if (result.ok()) return withNews(result);
		control.notice().failed(t.name(), result.code());
		return result;
	}

	private static ToolResult run(Tool t, JsonObject args, CompletionStage<Void> cancelled) {
		try {
			Args.checkNames(t.name(), args, t.inputSchema());
			return t.handler().call(args, cancelled);
		} catch (Args.Invalid e) {
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, e.getMessage());
		} catch (TimeoutException e) {
			return ToolResult.error(ErrorCode.TIMEOUT, e.getMessage() == null ? "timed out" : e.getMessage());
		} catch (Exception e) {
			LOG.error("Tool {} failed", t.name(), e);
			return ToolResult.error(ErrorCode.INTERNAL, "internal error: " + e.getClass().getSimpleName()
				+ (e.getMessage() == null ? "" : " (" + e.getMessage() + ")"));
		}
	}

	private ToolResult withNews(ToolResult result) {
		List<String> events = news.stream().flatMap(one -> one.take().stream()).toList();
		return events.isEmpty() ? result : ToolResult.ok(result.text() + "\n" + Section.of(Kv.of("events"), events));
	}
}
