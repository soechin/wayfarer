package wayfarer.client.using;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.EyeRules;
import wayfarer.core.using.EyeWays;
import wayfarer.core.using.UseRules;
import wayfarer.core.using.UseTarget;

import java.util.List;
import java.util.concurrent.Future;
import java.util.stream.Stream;

/** Uses an item that the player carries on the world. Client thread only. */
public final class Using {
	private final PlayerControl control;
	private final EyeWays ways = new EyeWays();

	public Using(PlayerControl control) {
		this.control = control;
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.player == null) ways.forget();
		});
	}

	/**
	 * Checks whether the item can be used on the target, and starts using it until {@code cancelled} is done.
	 *
	 * @param name id of the item
	 */
	public Started start(String name, UseTarget target, Future<?> cancelled) {
		boolean onPlace = target.animal() == null && !target.isNothing();
		ToolResult unavailable = onPlace ? control.unavailableToSneakAnd("change") : control.unavailableToSpectators("use items");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(name);
		if (item == null) return Started.answered(Carried.noItem(name));
		ToolResult refused = refusal(player, item);
		if (refused != null) return Started.answered(refused);
		OnAnimal onAnimal = OnAnimal.of(item);
		List<EntityType<?>> kinds = onAnimal == null ? List.of() : onAnimal.kinds();
		String id = Carried.id(item);
		ToolResult wrong = target.refusal(id, UseRules.isOnPlaces(id) || Transforming.can(item), kinds.stream().map(MobSight::id).sorted().toList(), tool(player, item));
		if (wrong != null) return Started.answered(wrong);
		if (target.isNothing()) {
			ToolResult impossible = EyeRules.refusal(player.level().dimension().identifier().toString());
			return impossible != null ? Started.answered(impossible) : control.start(player, new ThrowingEye(player, ways), cancelled);
		}
		if (target.animal() != null) {
			EntityType<?> kind = kinds.stream().filter(one -> MobSight.id(one).equals(target.animal())).findFirst().orElseThrow();
			UsingOnAnimal action = new UsingOnAnimal(player, kind, item, onAnimal);
			ToolResult impossible = action.refusal();
			return impossible != null ? Started.answered(impossible) : control.start(player, action, cancelled);
		}
		BlockPos pos = new BlockPos(target.x(), target.y(), target.z());
		Use use = use(item, player.level().getBlockState(pos));
		ToolResult impossible = use.aim(player, pos).refused();
		return impossible != null ? Started.answered(impossible) : control.start(player, new UsingOnPlace(player, pos, item, use), cancelled);
	}

	/** What the player does with an item that is for a place, where {@code there} is now. */
	private static Use use(Item item, BlockState there) {
		if (item == Items.SHEARS || Reacting.reacts(item, there)) return new Reacting(item);
		return item instanceof BucketItem bucket ? new Bucket(bucket) : item == Items.BONE_MEAL ? new BoneMeal()
			: item == Items.ENDER_EYE ? new EnderEye() : Transforming.can(item) ? new Transforming(item) : new FlintAndSteel();
	}

	/** Why the player cannot use the item, whatever it is for, or null. */
	static ToolResult refusal(LocalPlayer player, Item item) {
		List<Item> carried = player.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).map(ItemStack::getItem).toList();
		List<String> marked = Stream.concat(Stream.of(item), carried.stream()).filter(one -> OnAnimal.of(one) != null || Transforming.can(one))
			.map(Carried::id).toList();
		return UseRules.refusal(Carried.id(item), carried.stream().map(Carried::id).toList(), marked, tool(player, item));
	}

	/** The tool that does something else with the item, or null. */
	private static String tool(LocalPlayer player, Item item) {
		ItemStack stack = new ItemStack(item);
		return item instanceof BlockItem ? "place_block" : Carried.placeToWear(player, stack) != null ? "equip"
			: stack.has(DataComponents.CONSUMABLE) ? "eat" : null;
	}
}
