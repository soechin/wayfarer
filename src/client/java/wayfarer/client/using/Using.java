package wayfarer.client.using;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.Hindrance;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.EyeRules;
import wayfarer.core.using.EyeWays;
import wayfarer.core.using.UseRules;
import wayfarer.core.using.UseTarget;

import java.util.List;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.stream.Stream;

/** Uses an item that the player carries on the world. Client thread only. */
public final class Using {
	private final PlayerControl control;
	private final Dropping.PickedUp then;
	private final EyeWays ways = new EyeWays();

	/** @param then how the player gets what an item makes drop that the AI has had them use */
	public Using(PlayerControl control, Dropping.PickedUp then) {
		this.control = control;
		this.then = then;
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.player == null) ways.forget();
		});
	}

	/**
	 * What one call does, which can be started again after a walk to where the player reaches the target: checks whether the item can be used on it, and starts
	 * using it until the call is cancelled.
	 *
	 * @param name  id of the item
	 * @param count how often to use it on a position at most, or null for once
	 */
	public Function<Future<?>, Started> call(String name, UseTarget target, Integer count) {
		AnimalUses uses = new AnimalUses();
		return cancelled -> start(name, target, count, uses, cancelled);
	}

	private Started start(String name, UseTarget target, Integer count, AnimalUses uses, Future<?> cancelled) {
		boolean onPlace = target.animal() == null && !target.isNothing();
		ToolResult unavailable = onPlace ? control.unavailableToSneakAnd("change") : control.unavailableToSpectators("use items");
		if (unavailable != null) return Started.answered(uses.after(unavailable));
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(name);
		if (item == null) return Started.answered(Carried.noItem(name));
		BlockPos pos = target.isPlace() ? new BlockPos(target.x(), target.y(), target.z()) : null;
		BlockState there = pos == null ? null : player.level().getBlockState(pos);
		// What a composter or a campfire takes depends on what it is, not only on the item.
		boolean fits = there != null && Composting.isAt(there) || Cooking.isFor(player, item, there);
		ToolResult refused = refusal(player, item, fits);
		if (refused != null) return Started.answered(uses.after(refused));
		List<EntityType<?>> kinds = OnAnimal.of(item).stream().flatMap(use -> use.kinds().stream()).toList();
		String id = Carried.id(item);
		ToolResult wrong = target.refusal(id, fits || UseRules.isOnPlaces(id) || Transforming.can(item),
			kinds.stream().map(MobSight::id).sorted().toList(), tool(player, item));
		if (wrong == null) wrong = UseRules.count(count, onPlace);
		if (wrong != null) return Started.answered(wrong);
		if (target.isNothing()) {
			ToolResult impossible = EyeRules.refusal(player.level().dimension().identifier().toString());
			return impossible != null ? Started.answered(impossible) : control.start(player, new ThrowingEye(player, ways), cancelled);
		}
		if (target.animal() != null) {
			EntityType<?> kind = kinds.stream().filter(one -> MobSight.id(one).equals(target.animal())).findFirst().orElseThrow();
			OnAnimal use = onAnimal(player, item, kind);
			UsingOnAnimal action = new UsingOnAnimal(player, kind, item, use, uses);
			ToolResult impossible = use.refusal(player);
			Started outOfReach = impossible != null ? Started.answered(uses.after(impossible)) : action.refusal();
			return outOfReach != null ? outOfReach : control.start(player, then.after(player, action), cancelled);
		}
		Use use = use(player, item, there);
		Started outOfReach = Started.refused(() -> Hindrance.of(player, pos, true, use.aim(player, pos).refused()));
		return outOfReach != null ? outOfReach : control.start(player, then.after(player, new UsingOnPlace(player, pos, item, first(player, item), use, count == null ? 1 : count)), cancelled);
	}

	/** What the item does to one of those around, or could do to one of the kind if there is none. */
	private static OnAnimal onAnimal(LocalPlayer player, Item item, EntityType<?> kind) {
		List<Animal> around = Nearby.of(Animal.class, player).stream().filter(animal -> animal.getType() == kind).toList();
		List<OnAnimal> uses = OnAnimal.of(item).stream().filter(use -> use.kinds().contains(kind)).toList();
		return uses.stream().filter(use -> around.stream().anyMatch(animal -> use.unfit(animal) == null)).findFirst().orElse(uses.getFirst());
	}

	/** Uses an item that the player carries on a place; or why that is not possible. */
	public static Ready onPlace(LocalPlayer player, Item item, BlockPos pos) {
		return onPlace(player, item, first(player, item), pos);
	}

	/**
	 * The same with one certain stack.
	 *
	 * @param slot where in the inventory that is, asked again and again because it moves when the player takes it in hand
	 */
	public static Ready onPlace(LocalPlayer player, IntSupplier slot, BlockPos pos) {
		return onPlace(player, player.getInventory().getItem(slot.getAsInt()).getItem(), slot, pos);
	}

	private static Ready onPlace(LocalPlayer player, Item item, IntSupplier slot, BlockPos pos) {
		Use use = use(player, item, player.level().getBlockState(pos));
		ToolResult impossible = use.aim(player, pos).refused();
		return impossible != null ? Ready.answered(impossible) : Ready.to(new UsingOnPlace(player, pos, item, slot, use, 1));
	}

	/** Tells the slot of the item, the one in hand if possible. */
	private static IntSupplier first(LocalPlayer player, Item item) {
		return () -> Carried.slot(player, stack -> stack.is(item));
	}

	/** What the player does with an item that is for a place, where {@code there} is now. */
	private static Use use(LocalPlayer player, Item item, BlockState there) {
		if (Composting.isAt(there)) return new Composting(item);
		if (Lighting.isFor(item, there)) return new Lighting();
		if (Harvesting.isFor(item, there)) return new Harvesting(item);
		if (Cooking.isFor(player, item, there)) return new Cooking(item);
		if (item == Items.SHEARS || Reacting.reacts(item, there)) return new Reacting(item);
		return item instanceof BucketItem bucket ? new Bucket(bucket) : item == Items.GLASS_BOTTLE ? new Bottle() : item == Items.BONE_MEAL ? new BoneMeal()
			: item == Items.ENDER_EYE ? new EnderEye() : Transforming.can(item) ? new Transforming(item) : new FlintAndSteel();
	}

	/** Why the player can no longer use an item that they have begun to use, or null. */
	static ToolResult gone(LocalPlayer player, Item item) {
		return refusal(player, item, true);
	}

	/**
	 * Why the player cannot use the item, whatever it is for, or null.
	 *
	 * @param fits whether there is something to use it on, though it is not for that alone
	 */
	private static ToolResult refusal(LocalPlayer player, Item item, boolean fits) {
		List<Item> carried = player.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).map(ItemStack::getItem).toList();
		List<String> marked = Stream.concat(Stream.of(item), carried.stream())
			.filter(one -> !OnAnimal.of(one).isEmpty() || Transforming.can(one) || fits && one == item).map(Carried::id).toList();
		return UseRules.refusal(Carried.id(item), carried.stream().map(Carried::id).toList(), marked, tool(player, item));
	}

	/** The tool that does something else with the item, or null. */
	private static String tool(LocalPlayer player, Item item) {
		ItemStack stack = new ItemStack(item);
		return item instanceof BlockItem ? "place_block" : Carried.placeToWear(player, stack) != null ? "equip"
			: stack.has(DataComponents.CONSUMABLE) ? "eat" : item == Items.FISHING_ROD ? "fish" : item == PiglinAi.BARTERING_ITEM ? "barter" : null;
	}
}
