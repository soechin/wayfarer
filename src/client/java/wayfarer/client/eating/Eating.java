package wayfarer.client.eating;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseRemainder;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.Carried;
import wayfarer.core.eating.EatProgress;
import wayfarer.core.eating.EatRules;
import wayfarer.core.eating.EatRules.Choice;
import wayfarer.core.eating.EatRules.Effect;
import wayfarer.core.eating.EatRules.Food;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;

/** Eats and drinks what the player carries, one {@link Meal} at a time. Client thread only. */
public final class Eating {
	private final PlayerControl control;

	public Eating(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player may have it now, and starts eating or drinking it until {@code cancelled} is done.
	 *
	 * @param name id of the item, for a potion also with which one it is, such as {@code potion[healing]}
	 */
	public Started start(String name, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSpectators("eat");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		if (player.hasInfiniteMaterials()) {
			// Nothing would tell when it is eaten: vanilla does not use it up then (ItemStack.consume).
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "in creative mode you do not get hungry, and nothing you eat is used up",
				"go on without eating"));
		}
		int details = name.indexOf('[');
		Item item = Carried.item(details < 0 ? name : name.substring(0, details));
		if (item == null) return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no item " + name));
		String wanted = Carried.id(item) + (details < 0 ? "" : name.substring(details));
		Choice choice = choose(player, item, wanted);
		return choice.answer() != null ? Started.answered(choice.answer())
			: control.start(player, new Meal(player, item, wanted, choice.food()), cancelled);
	}

	private static Choice choose(LocalPlayer player, Item item, String wanted) {
		return EatRules.choose(wanted, new ItemStack(item).has(DataComponents.CONSUMABLE), Foods.carried(player), player.canEat(false));
	}

	/** Eating or drinking one thing. The player stands still, and it does not matter what they look at. */
	private static final class Meal implements Action {
		private final LocalPlayer player;
		private final Item item;
		private final String wanted;
		/** What is left of it when it is eaten, such as a bowl, or null. */
		private final Item rest;
		private final EatProgress progress;
		private final ClientInput input = new ClientInput();
		private Food food;
		/** How it was before the first bite. */
		private int rests;
		private List<Effect> effects;

		Meal(LocalPlayer player, Item item, String wanted, Food food) {
			this.player = player;
			this.item = item;
			this.wanted = wanted;
			ItemStack stack = new ItemStack(item);
			UseRemainder remainder = stack.get(DataComponents.USE_REMAINDER);
			rest = remainder == null ? null : remainder.convertInto().item().value();
			progress = new EatProgress(stack.getUseDuration(player));
			remember(food);
		}

		private void remember(Food food) {
			this.food = food;
			rests = rests();
			effects = Foods.effects(player);
		}

		private int rests() {
			return rest == null ? 0 : Carried.count(player, rest);
		}

		@Override
		public String doing() {
			return "eating " + food.name();
		}

		@Override
		public ClientInput input() {
			return input;
		}

		@Override
		public int maxTicks() {
			return progress.maxTicks();
		}

		@Override
		public ToolResult tick() {
			return switch (progress.tick(using(), ((FinishedItem) player).wayfarer$finished())) {
				case STARTING -> begin();
				case EATING -> {
					key().wayfarer$hold();
					yield null;
				}
				case EATEN -> null;
				case DONE -> eaten();
				case BLOCKED -> notEaten(Hand.busy(player) != null ? Hand.busy(player) : "the player's hands are busy, such as with breaking a block");
				case STOPPED -> notEaten("the player stopped " + doing() + ", such as by taking something else in hand");
				case UNCONFIRMED -> {
					key().wayfarer$letGo();
					yield notEaten("the server did not confirm " + doing() + "; it may not allow it");
				}
			};
		}

		private boolean using() {
			return player.isUsingItem() && food.equals(Foods.of(player.getUseItem()));
		}

		/** Takes it in hand and begins to eat; answers why that is no longer possible, or null. */
		private ToolResult begin() {
			Choice choice = choose(player, item, wanted);
			if (choice.answer() != null) return choice.answer();
			remember(choice.food());
			((FinishedItem) player).wayfarer$forgetFinished();
			Hand.hold(player, Carried.slot(player, stack -> food.equals(Foods.of(stack))));
			if (food.equals(Foods.of(player.getMainHandItem()))) key().wayfarer$useInHand();
			return null;
		}

		private ToolResult eaten() {
			return ToolResult.ok(Kv.of("OK").put("ate", food.name()).put("food", player.getFoodData().getFoodLevel())
				.put("effects", EatRules.gained(effects, Foods.effects(player))).put("left", Foods.count(player, food))
				.put("carry", rests() > rests ? Carried.id(rest) : null));
		}

		private static ToolResult notEaten(String reason) {
			return ToolResult.error(ErrorCode.NOT_EATEN, reason);
		}

		/** Cost: what the server finishes at that very moment is eaten, although the reply says that it was interrupted. */
		@Override
		public ToolResult interrupted(Interruption why) {
			if (progress.eaten()) return eaten();
			if (using()) key().wayfarer$letGo();
			return why.reply(doing(), ErrorCode.NOT_EATEN);
		}

		private static UseKey key() {
			return (UseKey) Minecraft.getInstance();
		}
	}
}
