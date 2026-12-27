package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.Hand;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.client.world.Nearby;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalProgress;
import wayfarer.core.using.AnimalRules;
import wayfarer.core.using.AnimalRules.Unfit;
import wayfarer.core.using.UseRules;

import java.util.HashSet;
import java.util.Set;

/**
 * Using an item on an animal of a kind, until the server has shown what came of it. The player stands still and does not sneak. In each tick
 * they look at the best animal where it is then, so it does not matter that animals walk around.
 */
final class UsingOnAnimal implements Dropping {
	private final LocalPlayer player;
	private final EntityType<?> kind;
	private final Item item;
	private final OnAnimal use;
	private final ClientInput input = new RestInput();
	private final AnimalProgress progress = new AnimalProgress();
	/** Those with which nothing has come of a click. */
	private final Set<Animal> unmoved = new HashSet<>();
	/** The animal that the last tick was to click on, or null. */
	private Animal clicked;
	/** What the player carried then. */
	private Before before;

	UsingOnAnimal(LocalPlayer player, EntityType<?> kind, Item item, OnAnimal use) {
		this.player = player;
		this.kind = kind;
		this.item = item;
		this.use = use;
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
		return AnimalProgress.MAX_TICKS;
	}

	@Override
	public AABB area() {
		return clicked != null && use.drops() ? ItemsAround.area(clicked.getBoundingBox()) : null;
	}

	/** Why the player cannot use the item on any animal of the kind now, or null. */
	ToolResult refusal() {
		ToolResult refused = use.refusal(player);
		return refused != null ? refused : find().refused();
	}

	@Override
	public ToolResult tick() {
		return switch (progress.tick(sent(), worked())) {
			case CLICKING -> aim();
			case WAITING -> null;
			case DONE -> used();
			case NEXT -> nothingCame() ? aim() : unconfirmed();
			case GIVEN_UP -> nothingCame() ? triedEnough() : unconfirmed();
			case BLOCKED -> ToolResult.error(ErrorCode.NOT_USED, Hand.busyWithIt(player) != null ? Hand.busyWithIt(player)
				: "something is in the way of " + doing());
		};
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
		unmoved.add(clicked);
		return !before.fewer();
	}

	/** Vanilla: the client fills the bucket by itself first, and a server that does not allow it need not tell. */
	private ToolResult unconfirmed() {
		return ToolResult.error(ErrorCode.NOT_USED, "the server did not confirm " + doing() + "; it may not allow it here",
			"go to another place with goto, then call use again");
	}

	private ToolResult triedEnough() {
		Picked<Animal> next = find();
		return next.refused() != null ? next.refused() : AnimalRules.triedEnough(Carried.id(item), MobSight.id(kind), unmoved.size(),
			BlockSurroundings.text(next.mob().blockPosition()));
	}

	/** Takes the item in hand, looks at the best animal and uses it; answers why that is no longer possible, or null. */
	private ToolResult aim() {
		clicked = null;
		ToolResult missing = Using.gone(player, item);
		if (missing == null) missing = use.refusal(player);
		if (missing != null) return missing;
		Picked<Animal> found = find();
		if (found.refused() != null) return found.refused();
		Hand.hold(player, Carried.slot(player, stack -> stack.is(item)));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, found.aim());
		if (!player.getMainHandItem().is(item)) return null;
		clicked = found.mob();
		before = Before.of(player, item);
		((UseKey) Minecraft.getInstance()).wayfarer$use(clicked);
		return null;
	}

	private Picked<Animal> find() {
		return Picked.of(player, item, kind, Nearby.of(Animal.class, player).stream().filter(animal -> animal.getType() == kind).toList(), this::unfit);
	}

	private Unfit unfit(Animal animal) {
		if (unmoved.contains(animal)) return use.unmoved();
		// Vanilla (Entity.interact): shears cut any lead, and whoever holds the lead lets go of it with any other click.
		boolean lead = animal.getLeashHolder() == player || item == Items.SHEARS && animal.isLeashed();
		return lead ? Unfit.ON_A_LEAD : use.unfit(animal);
	}

	private ToolResult used() {
		Kv reply = Kv.of("OK").put("used", Carried.id(item)).put("on", MobSight.id(kind)).put("pos", BlockSurroundings.text(clicked.blockPosition()));
		use.tell(reply, player, clicked);
		return ToolResult.ok(reply);
	}

	/**
	 * Cost: once the server has been told of the click, it goes on with it. A player who has died has dropped what they carried, so that there
	 * is less of it tells nothing then.
	 */
	@Override
	public ToolResult interrupted(Interruption why) {
		if (why != Interruption.DIED && worked()) return used();
		return why.reply(UseRules.soFar(doing(), 0, sent()), ErrorCode.NOT_USED);
	}
}
