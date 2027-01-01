package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.Hand;
import wayfarer.client.control.Hindrance;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.client.world.Nearby;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.observe.SeenMob;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalProgress;
import wayfarer.core.using.AnimalRules;
import wayfarer.core.using.AnimalRules.Unfit;
import wayfarer.core.using.UseRules;

import java.util.List;

/**
 * Using an item on an animal of a kind, until the server has shown what came of it, or until it needs no more of them. The player stands still and does not
 * sneak. In each tick they look at the best animal where it is then, so it does not matter that animals walk around.
 */
final class UsingOnAnimal implements Dropping {
	private static final String ELSEWHERE = "go to another place with goto, then call use again";

	private final LocalPlayer player;
	private final EntityType<?> kind;
	private final Item item;
	private final OnAnimal use;
	private final ClientInput input = new RestInput();
	private final int patience;
	private final AnimalUses uses;
	private final AnimalProgress progress;
	/** The animal that the last tick was to click on, or null. */
	private Animal clicked;
	/** What the player carried then. */
	private Before before;

	/** @param uses what the call has done before */
	UsingOnAnimal(LocalPlayer player, EntityType<?> kind, Item item, OnAnimal use, AnimalUses uses) {
		this.player = player;
		this.kind = kind;
		this.item = item;
		this.use = use;
		this.uses = uses;
		patience = use.patience(player, kind);
		progress = uses.progress(patience);
	}

	@Override
	public String doing() {
		return "using " + Carried.id(item) + " on " + MobSight.id(kind);
	}

	@Override
	public Phrase title() {
		return HudText.USING_ON.of(Names.of(item), Names.of(kind));
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return AnimalProgress.maxTicks(patience, UseRules.MAX_COUNT);
	}

	@Override
	public AABB area() {
		return clicked != null && use.drops() ? ItemsAround.area(clicked.getBoundingBox()) : null;
	}

	@Override
	public ToolResult tick() {
		return switch (progress.tick(sent(), worked())) {
			case CLICKING -> aim();
			case WAITING -> null;
			case DONE -> goesOn() ? aim() : used();
			case NEXT -> nothingCame() ? aim() : after(unconfirmed());
			case GIVEN_UP -> after(nothingCame() ? triedEnough() : unconfirmed());
			case BLOCKED -> after(blocked());
		};
	}

	/** Whether it takes another one, and the player has one. */
	private boolean goesOn() {
		return use.goesOn(clicked) && progress.uses() < UseRules.MAX_COUNT && Carried.count(player, item) > 0;
	}

	private ToolResult after(ToolResult error) {
		return uses.after(error);
	}

	private ToolResult blocked() {
		if (Hand.busyWithIt(player) != null) return ToolResult.error(ErrorCode.NOT_USED, Hand.busyWithIt(player), "call use again");
		return lured(find(), Luring.NOTICES) == null ? ToolResult.error(ErrorCode.NOT_USED, "something is in the way of " + doing(), ELSEWHERE)
			: AnimalRules.nobodyComes(Carried.id(item), MobSight.id(kind), patience / WaitLimits.SECOND);
	}

	/** Whether the server has been told of the last click. */
	private boolean sent() {
		return clicked != null && ((UseKey) Minecraft.getInstance()).wayfarer$used();
	}

	/** Whether it has shown that something came of it. */
	private boolean worked() {
		return sent() && use.worked(clicked, before);
	}

	/** Leaves out the animal from now on, unless the client shows that something did come of the click. */
	private boolean nothingCame() {
		uses.unmoved.add(clicked);
		return !before.fewer();
	}

	/** Vanilla: the client fills the bucket by itself first, and a server that does not allow it need not tell. */
	private ToolResult unconfirmed() {
		return ToolResult.error(ErrorCode.NOT_USED, "the server did not confirm " + doing() + "; it may not allow it here",
			ELSEWHERE);
	}

	private ToolResult triedEnough() {
		Picked<Animal> next = find();
		return next.refused() != null ? next.refused() : AnimalRules.triedEnough(Carried.id(item), MobSight.id(kind), uses.unmoved.size(),
			BlockSurroundings.text(next.mob().blockPosition()));
	}

	/** Takes the item in hand, looks at the best animal and uses it, or waits for it; answers why that is no longer possible, or null. */
	private ToolResult aim() {
		clicked = null;
		ToolResult missing = Using.gone(player, item);
		if (missing == null) missing = use.refusal(player);
		if (missing != null) return after(missing);
		Picked<Animal> found = find();
		Animal comes = lured(found, Luring.NOTICES);
		if (found.refused() != null && comes == null) return found.others().isEmpty() ? after(found.refused()) : AGAIN;
		takeInHand();
		Animal seen = comes == null ? found.mob() : comes;
		Luring.turn(player, seen, comes == null ? found.aim() : seen.getBoundingBox().getCenter());
		if (comes != null || !player.getMainHandItem().is(item)) return null;
		clicked = seen;
		before = Before.of(player, item);
		((UseKey) Minecraft.getInstance()).wayfarer$use(clicked);
		return null;
	}

	private void takeInHand() {
		Hand.hold(player, Carried.slot(player, stack -> stack.is(item)));
	}

	/**
	 * Why the player cannot begin where they stand, or null. An animal that keeps away from them is to notice on the way what they have in hand.
	 */
	Started refusal() {
		Picked<Animal> found = find();
		Hindrance hindrance = hindrance(found, Luring.NOTICES);
		if (hindrance != null && hindrance.from() > 0) takeInHand();
		return Started.refused(hindrance, () -> hindrance(find(found.others()), Luring.NEAR));
	}

	private Hindrance hindrance(Picked<Animal> found, double from) {
		if (found.refused() == null || lured(found, from) != null) return null;
		Hindrance hindrance = found.hindrance();
		String before = UseRules.confirmed(progress.uses());
		Animal next = found.tooFar() ? found.others().getFirst() : null;
		if (next == null || !Luring.isNeeded(player, next)) return new Hindrance(after(hindrance.reply()), hindrance.at(), hindrance.tooFar(), 0, before);
		SeenMob seen = new SeenMob(BlockSurroundings.text(next.blockPosition()), next.distanceTo(player), false, null);
		return new Hindrance(after(AnimalRules.shy(Carried.id(item), MobSight.id(kind), seen, (int) Luring.NEAR)), hindrance.at(), true, Luring.NEAR, before);
	}

	/** The one that comes to the player by itself, or null. */
	private Animal lured(Picked<Animal> found, double from) {
		return Luring.coming(player, found.others(), from);
	}

	/** The best animal of the kind around the player, as they stand now. */
	private Picked<Animal> find() {
		return find(Nearby.of(Animal.class, player).stream().filter(animal -> animal.getType() == kind).toList());
	}

	/** The best one of these. */
	private Picked<Animal> find(List<Animal> animals) {
		return Picked.of(player, AnimalRules.toUse(Carried.id(item), MobSight.id(kind)), animals, this::unfit);
	}

	private Unfit unfit(Animal animal) {
		if (uses.unmoved.contains(animal)) return use.unmoved();
		// Vanilla (Entity.interact): shears cut any lead, and whoever holds the lead lets go of it with any other click.
		boolean lead = animal.getLeashHolder() == player || item == Items.SHEARS && animal.isLeashed();
		return lead ? Unfit.ON_A_LEAD : use.unfit(animal);
	}

	private ToolResult used() {
		Kv reply = Kv.of("OK").put("used", Carried.id(item)).put("n", progress.uses() > 1 ? progress.uses() : null).put("on", MobSight.id(kind))
			.put("pos", BlockSurroundings.text(clicked.blockPosition()));
		use.tell(reply, player, clicked);
		return ToolResult.ok(reply);
	}

	/**
	 * Cost: once the server has been told of the click, it goes on with it. A player who has died has dropped what they carried, so that there
	 * is less of it tells nothing then.
	 */
	@Override
	public ToolResult interrupted(Interruption why) {
		boolean confirmed = why != Interruption.DIED && worked() && progress.tick(true, true) == AnimalProgress.State.DONE;
		if (confirmed && !use.goesOn(clicked)) return used();
		return why.reply(UseRules.soFar(doing(), progress.uses(), sent() && !confirmed), ErrorCode.NOT_USED);
	}
}
