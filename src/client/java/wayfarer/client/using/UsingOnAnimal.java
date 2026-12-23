package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalProgress;
import wayfarer.core.using.AnimalRules;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Using an item on an animal of a kind, until the server has shown what came of it. The player stands still and does not sneak. In each tick
 * they look at the best animal where it is then, so it does not matter that animals walk around.
 */
final class UsingOnAnimal implements Action {
	/**
	 * What to click on.
	 *
	 * @param refused the reply when there is no animal to click on, otherwise null
	 */
	private record Found(Animal animal, Vec3 aim, ToolResult refused) {
	}

	private final LocalPlayer player;
	private final EntityType<?> kind;
	private final Item item;
	private final OnAnimal use;
	private final ClientInput input = new ClientInput();
	private final AnimalProgress progress = new AnimalProgress();
	/** Those with which nothing has come of a click. */
	private final Set<Animal> unmoved = new HashSet<>();
	/** The animal that the last tick was to click on, or null. */
	private Animal clicked;
	/** What the player carried then. */
	private OnAnimal.Before before;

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
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return AnimalProgress.MAX_TICKS;
	}

	/** Why the player cannot use the item on any animal of the kind now, or null. */
	ToolResult refusal() {
		ToolResult refused = use.refusal(player);
		return refused != null ? refused : find().refused();
	}

	@Override
	public ToolResult tick() {
		boolean sent = clicked != null && ((UseKey) Minecraft.getInstance()).wayfarer$used();
		return switch (progress.tick(sent, sent && use.worked(clicked, before))) {
			case CLICKING -> aim();
			case WAITING -> null;
			case DONE -> used();
			case NEXT -> nothingCame() ? aim() : unconfirmed();
			case GIVEN_UP -> nothingCame() ? triedEnough() : unconfirmed();
			case BLOCKED -> ToolResult.error(ErrorCode.NOT_USED, Hand.busy(player) != null ? Hand.busy(player)
				: "something is in the way of " + doing());
		};
	}

	/** Leaves out the animal from now on, unless the client shows that something did come of the click. */
	private boolean nothingCame() {
		unmoved.add(clicked);
		return !before.fewer();
	}

	/** Vanilla: the client fills the bucket by itself first, and a server that does not allow it need not tell. */
	private ToolResult unconfirmed() {
		return ToolResult.error(ErrorCode.NOT_USED, "the server did not confirm " + doing() + "; it may not allow it here", "try it somewhere else");
	}

	private ToolResult triedEnough() {
		Found next = find();
		return next.refused() != null ? next.refused() : AnimalRules.triedEnough(Carried.id(item), MobSight.id(kind), unmoved.size(),
			BlockSurroundings.text(next.animal().blockPosition()));
	}

	/** Takes the item in hand, looks at the best animal and uses it; answers why that is no longer possible, or null. */
	private ToolResult aim() {
		clicked = null;
		ToolResult missing = Using.refusal(player, item);
		if (missing == null) missing = use.refusal(player);
		if (missing != null) return missing;
		Found found = find();
		if (found.refused() != null) return found.refused();
		Hand.hold(player, Carried.slot(player, stack -> stack.is(item)));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, found.aim());
		if (!player.getMainHandItem().is(item)) return null;
		clicked = found.animal();
		before = OnAnimal.Before.of(player, item);
		((UseKey) Minecraft.getInstance()).wayfarer$use(clicked);
		return null;
	}

	private Found find() {
		List<Animal> animals = Nearby.of(Animal.class, player).stream().filter(animal -> animal.getType() == kind).toList();
		List<MobSight> sights = animals.stream().map(animal -> MobSight.of(player, animal)).toList();
		List<AnimalRules.Candidate> candidates = new ArrayList<>();
		for (int i = 0; i < animals.size(); i++) {
			Animal animal = animals.get(i);
			MobSight sight = sights.get(i);
			candidates.add(new AnimalRules.Candidate(BlockSurroundings.text(animal.blockPosition()), sight.distance(), animal.isBaby(), unfit(animal),
				sight.aim() != null, sight.blocker()));
		}
		AnimalRules.Choice choice = AnimalRules.choose(Carried.id(item), MobSight.id(kind), candidates, player.entityInteractionRange());
		return choice.refused() != null ? new Found(null, null, choice.refused())
			: new Found(animals.get(choice.animal()), sights.get(choice.animal()).aim(), null);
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

	/** Cost: once the server has been told of the click, it goes on with it. */
	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.NOT_USED);
	}
}
