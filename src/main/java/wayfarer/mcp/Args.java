package wayfarer.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.math.BigDecimal;
import java.util.List;

/** Reads tool arguments. A bad argument throws {@link Invalid}, which {@link ToolRegistry} turns into INVALID_ARGUMENT. */
public final class Args {
	/** An argument is missing or has the wrong type; the message says which, for the AI. */
	public static final class Invalid extends Exception {
		private static final long serialVersionUID = 1L;

		Invalid(String message) {
			super(message);
		}
	}

	private Args() {
	}

	/** The required whole-number argument {@code name}. */
	public static int integer(JsonObject args, String name) throws Invalid {
		Integer value = optionalInteger(args, name);
		if (value == null) throw new Invalid("missing " + name);
		return value;
	}

	/** The whole-number argument {@code name}, or null if it was left out. */
	public static Integer optionalInteger(JsonObject args, String name) throws Invalid {
		JsonElement e = args.get(name);
		if (e == null || e.isJsonNull()) return null;
		if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) throw new Invalid(name + " must be a whole number");
		try {
			return new BigDecimal(e.getAsString()).intValueExact();
		} catch (ArithmeticException | NumberFormatException ex) {
			throw new Invalid(name + " must be a whole number");
		}
	}

	/** The schema of one whole-number argument, for {@link #schema}. */
	public static JsonObject integerSchema(String description) {
		JsonObject o = new JsonObject();
		o.addProperty("type", "integer");
		o.addProperty("description", description);
		return o;
	}

	/** An object schema whose properties are all required except those named in {@code optional}; nothing else is allowed. */
	public static JsonObject schema(JsonObject properties, String... optional) {
		JsonObject o = new JsonObject();
		o.addProperty("type", "object");
		o.add("properties", properties);
		JsonArray required = new JsonArray();
		for (String key : properties.keySet()) {
			if (!List.of(optional).contains(key)) required.add(key);
		}
		o.add("required", required);
		o.addProperty("additionalProperties", false);
		return o;
	}
}
