package wayfarer.client.eating;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseRemainder;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Effects;
import wayfarer.client.world.Health;
import wayfarer.client.world.Names;
import wayfarer.core.eating.EatProgress;
import wayfarer.core.eating.EatRules;
import wayfarer.core.eating.EatRules.Choice;
import wayfarer.core.eating.EatRules.Food;
import wayfarer.core.eating.HealRules;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.observe.Effect;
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
		Carried.Named wanted = Carried.named(name);
		if (wanted == null) return Started.answered(Carried.noItem(name));
		Choice choice = choose(player, wanted.item(), wanted.name());
		return choice.answer() != null ? Started.answered(choice.answer())
			: control.start(player, new Meal(player, wanted.item(), wanted.name(), choice.food()), cancelled);
	}

	/**
	 * What a player who goes on losing health eats or drinks to live, see {@link HealRules#choose}.
	 *
	 * @param name what the AI calls it
	 */
	public record Healing(String name, Action meal) {
	}

	/** The best to have now for a player who is going to lose so much health, or null if nothing helps. */
	public static Healing healing(LocalPlayer player, double loses) {
		FoodData fed = player.getFoodData();
		Food food = HealRules.choose(Foods.remedies(player), new HealRules.Body(Health.left(player), fed.getFoodLevel(),
			fed.getSaturationLevel(), Effects.on(player)), loses);
		return food == null ? null : meal(player, food);
	}

	/** What keeps lava from hurting the player, or null if they have nothing of the kind or need it no more, see {@link HealRules#againstFire}. */
	public static Healing againstLava(LocalPlayer player) {
		if (player.getAbilities().invulnerable) return null;
		Food food = HealRules.againstFire(Foods.remedies(player), Effects.on(player));
		return food == null ? null : meal(player, food);
	}

	private static Healing meal(LocalPlayer player, Food food) {
		Item item = player.getInventory().getItem(Carried.slot(player, stack -> food.equals(Foods.of(stack)))).getItem();
		return new Healing(food.name(), new Meal(player, item, food.name(), food));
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
		private final int lasts;
		private EatProgress progress;
		private final ClientInput input = new RestInput();
		private Food food;
		/** How it was before the first bite. */
		private int finished;
		private int rests;
		private List<Effect> effects;
		/** How it was in the last tick before it was eaten, so that what the player picks up during the meal does not matter. */
		private int carried;
		private int points;

		Meal(LocalPlayer player, Item item, String wanted, Food food) {
			this.player = player;
			this.item = item;
			this.wanted = wanted;
			ItemStack stack = new ItemStack(item);
			UseRemainder remainder = stack.get(DataComponents.USE_REMAINDER);
			rest = remainder == null ? null : remainder.convertInto().item().value();
			lasts = stack.getUseDuration(player);
			progress = new EatProgress(lasts);
			remember(food);
		}

		private void remember(Food food) {
			this.food = food;
			finished = finished();
			rests = rests();
			effects = Effects.on(player);
			watch();
		}

		private void watch() {
			carried = Foods.count(player, food);
			points = player.getFoodData().getFoodLevel();
		}

		private boolean used() {
			return Foods.count(player, food) < carried || player.getFoodData().getFoodLevel() > points;
		}

		private int finished() {
			return ((FinishedItem) player).wayfarer$finished();
		}

		private int rests() {
			return rest == null ? 0 : Carried.count(player, rest);
		}

		@Override
		public String doing() {
			return "eating " + food.name();
		}

		@Override
		public Phrase title() {
			return HudText.EATING.of(Names.of(item));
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
			return switch (progress.tick(using(), finished() > finished, used())) {
				case STARTING -> begin();
				case EATING -> {
					watch();
					key().wayfarer$hold();
					yield null;
				}
				case EATEN -> null;
				case DONE -> eaten();
				case GIVEN_BACK -> notEaten("the server gave " + food.name() + " back; it may not allow " + doing());
				case BLOCKED -> notEaten(Hand.busyWithIt(player) != null ? Hand.busyWithIt(player) : "your hands are busy, such as with breaking a block");
				case STOPPED -> notEaten("the user stopped " + doing() + ", such as by taking something else in hand");
				case UNCONFIRMED -> {
					key().wayfarer$letGo();
					yield notEaten("the server did not confirm " + doing() + "; it may not allow it");
				}
			};
		}

		/** Who had to let go of the food begins anew. */
		@Override
		public void afterAnAside() {
			if (!using() && finished() == finished) progress = new EatProgress(lasts);
		}

		private boolean using() {
			return player.isUsingItem() && food.equals(Foods.of(player.getUseItem()));
		}

		/** Takes it in hand and begins to eat; answers why that is no longer possible, or null. */
		private ToolResult begin() {
			Choice choice = choose(player, item, wanted);
			if (choice.answer() != null) return choice.answer();
			remember(choice.food());
			Hand.hold(player, Carried.slot(player, stack -> food.equals(Foods.of(stack))));
			if (food.equals(Foods.of(player.getMainHandItem()))) key().wayfarer$useInHand();
			return null;
		}

		private ToolResult eaten() {
			return ToolResult.ok(Kv.of("OK").put("ate", food.name()).put("food", player.getFoodData().getFoodLevel())
				.put("effects", EatRules.gained(effects, Effects.on(player))).put("left", Foods.count(player, food))
				.put("carry", rests() > rests ? Carried.id(rest) : null));
		}

		private static ToolResult notEaten(String reason) {
			return ToolResult.error(ErrorCode.NOT_EATEN, reason);
		}

		/** Cost: what the server finishes at that very moment is eaten, although the reply says that it was interrupted. */
		@Override
		public ToolResult interrupted(Interruption why) {
			if (progress.eaten() && used()) return eaten();
			if (using()) key().wayfarer$letGo();
			return why.reply(doing(), ErrorCode.NOT_EATEN);
		}

		private static UseKey key() {
			return (UseKey) Minecraft.getInstance();
		}
	}
}
