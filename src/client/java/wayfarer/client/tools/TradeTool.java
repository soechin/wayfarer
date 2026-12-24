package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.trading.Trading;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code trade}: buy from and sell to a villager or wandering trader, or list what they offer. */
public final class TradeTool {
	/** Design choice: vanilla offers can be taken at most 16 times before the trader makes them again, and those of a data pack more often. Cost: none in vanilla. */
	private static final int MAX_COUNT = 64;

	private TradeTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Trading trading = new Trading(control);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("what to get, such as emerald, bread or enchanted_book[mending]; if left out you only hear what is offered"));
		props.add("pay", Args.textSchema("one of the things that you give for it, such as wheat; only needed when several offers give the same item"));
		props.add("count", Args.integerSchema("how often to take the offer, 1 to " + MAX_COUNT + "; 1 if left out"));
		registry.register("trade",
			"Buy from or sell to the nearest villager with a profession, or wandering trader, that you see within reach of where you stand. Without item it "
				+ "only lists the offers: what you get and how many at once with n=, price= what one trade costs now, left= how often the offer can still be "
				+ "taken, and can_pay= how often you can pay for it with what you carry. To sell something, get the emerald that is offered for it. With "
				+ "item it takes that offer count times, all or none, and answers with got= and n= what came in, carry= how many of that you carry now, "
				+ "paid= what it cost, and left=. An enchanted book is named with its enchantment and a potion with its effect in brackets, such as "
				+ "enchanted_book[mending] or tipped_arrow[healing]. When several offers give the item, nothing is traded and the error lists them. When the "
				+ "offer is sold out, you carry too little, or there is no room for everything, nothing is traded either and the error has the numbers. "
				+ "When something stops you in between, such as a mob, the error says how many trades are done, or may be. The reply names the trader, its "
				+ "level and its position, because another one can be the nearest next time. Never pays with items that are renamed, enchanted or damaged, "
				+ "that you wear, or that you have in the off hand. Does not walk there; get_surroundings tells where villagers are and their professions.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "item", "pay", "count"), (args, cancelled) -> {
				String item = Args.optionalText(args, "item");
				String pay = Args.optionalText(args, "pay");
				Integer count = Args.optionalInteger(args, "count");
				if (item == null && (pay != null || count != null)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, (pay != null ? "pay" : "count") + " needs item, which says what to get");
				}
				if (count != null && (count < 1 || count > MAX_COUNT)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count must be from 1 to " + MAX_COUNT);
				}
				return ActionCall.run("trading", cancelled, stop -> trading.start(item, pay, count == null ? 1 : count, stop));
			});
	}
}
