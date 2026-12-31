package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.client.world.Nearby;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalRules.Unfit;
import wayfarer.core.using.OrderProgress;
import wayfarer.core.using.PetOrder;

import java.util.List;

/**
 * Tells the nearest pet of a kind that does not do so yet to sit down or to get up, with a click on it, until the server shows that it does. The player stands
 * still, and looks at it where it is then.
 */
final class OrderingPet implements Action {
	private final LocalPlayer player;
	private final EntityType<?> type;
	/** The id of that. */
	private final String kind;
	private final PetOrder order;
	private final ClientInput input = new RestInput();
	private final OrderProgress progress;
	/** The one that the player has clicked on, or was to click on in the last tick, or null. */
	private TamableAnimal pet;
	/** The one that did nothing after a click, or null. It has to get the other click, too, see {@link OrderProgress}. */
	private TamableAnimal unmoved;

	OrderingPet(LocalPlayer player, EntityType<?> type, PetOrder order) {
		this.player = player;
		this.type = type;
		this.order = order;
		kind = MobSight.id(type);
		progress = new OrderProgress(order);
	}

	@Override
	public String doing() {
		return order.doing(kind);
	}

	@Override
	public Phrase title() {
		return (order == PetOrder.SIT ? HudText.TELLING_TO_SIT : HudText.TELLING_TO_STAND).of(Names.of(type));
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return OrderProgress.maxTicks(order);
	}

	@Override
	public ToolResult tick() {
		return switch (progress.tick(sent(), sent() && obeys(pet))) {
			case CLICKING -> aim();
			case WAITING -> null;
			case DONE -> done();
			case GIVEN_UP -> order.disobeyed(kind, BlockSurroundings.text(pet.blockPosition()));
			case BLOCKED -> ToolResult.error(ErrorCode.NOT_ORDERED, Hand.busyWithIt(player) != null ? Hand.busyWithIt(player) : "something is in the way of " + doing());
		};
	}

	/** Whether the server has been told of the last click. */
	private boolean sent() {
		return pet != null && ((UseKey) Minecraft.getInstance()).wayfarer$used();
	}

	private boolean obeys(TamableAnimal one) {
		return one.isInSittingPose() == (order == PetOrder.SIT);
	}

	private ToolResult done() {
		int more = (int) all().stream().filter(one -> one != pet && Nearby.isOwn(player, one) && !obeys(one)).count();
		return order.done(kind, BlockSurroundings.text(pet.blockPosition()), more);
	}

	/** Looks at the pet and clicks on it; answers why that is no longer possible, or null. */
	private ToolResult aim() {
		if (sent()) unmoved = pet;
		pet = null;
		if (unmoved != null && !unmoved.isAlive()) return PetOrder.gone(kind);
		Picked<TamableAnimal> found = unmoved == null ? find() : find(List.of(unmoved));
		if (found.refused() != null) return found.others().isEmpty() ? found.refused() : AGAIN;
		int hand = harmless();
		if (hand < 0) return PetOrder.handsFull();
		boolean holds = Hand.hold(player, hand);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, found.aim());
		if (!holds) return null;
		pet = found.mob();
		((UseKey) Minecraft.getInstance()).wayfarer$use(pet);
		return null;
	}

	/** Why the player cannot begin where they stand, or null. */
	Started refusal() {
		Picked<TamableAnimal> found = find();
		boolean nothingToDo = found.refused() != null && found.others().isEmpty();
		return !nothingToDo && harmless() < 0 ? Started.answered(PetOrder.handsFull()) : found.refusal(this::find);
	}

	/**
	 * An inventory slot to click on a pet with, or a negative number. Vanilla: what it eats heals it or lets it have young ones, dye colors its collar, a wolf puts on
	 * armor, a cookie kills a parrot ({@code mobInteract}), and shears cut its lead ({@code Entity.interact}). Design choice: only the bare hand and tools, for which none
	 * of that holds. Cost: a player whose inventory is full and has no tool in it has to put something away, although much else would do nothing either.
	 */
	private int harmless() {
		return Carried.slot(player, OrderingPet::isHarmless);
	}

	private static boolean isHarmless(ItemStack stack) {
		return stack.isEmpty() || stack.has(DataComponents.TOOL) && !stack.is(Items.SHEARS);
	}

	/** The best one around the player, as they stand now. */
	private Picked<TamableAnimal> find() {
		return find(all());
	}

	/** The best one of these. */
	private Picked<TamableAnimal> find(List<TamableAnimal> pets) {
		return Picked.of(player, order.wish(kind), pets, this::unfit);
	}

	private List<TamableAnimal> all() {
		return Nearby.of(TamableAnimal.class, player).stream().filter(one -> one.getType() == type).toList();
	}

	private Unfit unfit(TamableAnimal one) {
		if (!one.isTame()) return Unfit.WILD;
		if (!Nearby.isOwn(player, one)) return Unfit.NOT_YOURS;
		if (obeys(one)) return Unfit.OBEYS;
		// Vanilla: whoever holds the lead lets go of it with any click (Entity.interact).
		if (one.getLeashHolder() == player) return Unfit.ON_A_LEAD;
		return takesIt(one) ? null : Unfit.NOT_ON_GROUND;
	}

	/** Vanilla: what the click does to a parrot in the air is something else, on the client as well, and none sits down in water ({@code SitWhenOrderedToGoal.canUse}). */
	private boolean takesIt(TamableAnimal one) {
		if (order == PetOrder.STAND) return one.onGround() || !(one instanceof Parrot);
		return one.onGround() && !one.isInWater() && !one.isPassenger();
	}

	/** Cost: once the server has been told of the click, the pet goes on with it. */
	@Override
	public ToolResult interrupted(Interruption why) {
		if (sent() && obeys(pet)) return done();
		return why.reply(sent() ? order.unconfirmed(kind) : doing(), ErrorCode.NOT_ORDERED);
	}
}
