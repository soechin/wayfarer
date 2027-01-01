package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.trading.Trading;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.result.Count;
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
		props.add("trader", Args.textSchema("whom to trade with: the profession of a villager, such as librarian, or wandering_trader; leave it out for the nearest of all"));
		props.add("item", Args.textSchema("what to get, such as emerald, bread or enchanted_book[mending]; leave it out to hear what is offered"));
		props.add("pay", Args.textSchema("one of the things that you give for it, such as wheat; give it when several offers give the same item"));
		props.add("count", Args.integerSchema("how often to take the offer, 1 to " + MAX_COUNT + "; 1 when left out"));
		registry.register("trade",
			"Buys from and sells to a villager with a profession or a wandering_trader. It trades with the nearest one, or with trader= the "
				+ "nearest one of that profession, at most " + NearbyList.RADIUS + " blocks away. " + ReachText.of("trader", ReachText.TO_MOBS) + "get_surroundings lists the villagers with their positions "
				+ "and, in brackets, their professions. To trade with one of several of the same profession, go closest to that one first. Without "
				+ "item it lists the offers, and nothing is traded: what you get and n= how many of it at once, price= what one trade costs now, "
				+ "left= how often the offer can still be taken, and can_pay= how often you can pay for it with what you carry. Call it that way "
				+ "first. With item it takes the offer that gives this item, count "
				+ "times or not at all; the error then says what is missing. To sell something, take the offer that gives an emerald for it: "
				+ "item=emerald, with pay= what you sell. An enchanted book is named with its enchantment and a potion with its effect in brackets, "
				+ "such as enchanted_book[mending] or tipped_arrow[healing]. When several offers give the item, nothing is traded, and the error "
				+ "lists them: call it again with pay or with the name in brackets. The reply has got= and n= what came in, carry= how many of that "
				+ "you carry now, paid= what it cost, the new left=, and with trader=, level= and pos= whom you traded with. Plain items in your "
				+ "inventory count as payment; renamed, enchanted and damaged ones, and what is in your off hand, do not.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "trader", "item", "pay", "count"), (args, cancelled) -> {
				String trader = Args.optionalText(args, "trader");
				String item = Args.optionalText(args, "item");
				String pay = Args.optionalText(args, "pay");
				Integer count = Args.optionalInteger(args, "count");
				if (item == null && (pay != null || count != null)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, (pay != null ? "pay" : "count") + " needs item, which says what to get");
				}
				ToolResult refused = Count.refusal("count", count, MAX_COUNT);
				if (refused != null) return refused;
				return ActionCall.runInReach(control, "trading", cancelled, stop -> trading.start(trader, item, pay, count == null ? 1 : count, stop));
			});
	}
}
