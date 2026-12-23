package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.Carried;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.UseRules;

import java.util.List;
import java.util.concurrent.Future;

/** Uses an item that the player carries on the world. Client thread only. */
public final class Using {
	private final PlayerControl control;

	public Using(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the item can be used on the place at {@code pos}, and starts using it until {@code cancelled} is done.
	 *
	 * @param name id of the item
	 */
	public Started start(String name, BlockPos pos, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("change");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(name);
		if (item == null) return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no item " + name));
		ToolResult refused = refusal(player, item);
		if (refused != null) return Started.answered(refused);
		Use use = use(item);
		ToolResult impossible = use.aim(player, pos).refused();
		return impossible != null ? Started.answered(impossible) : control.start(player, new UsingOnPlace(player, pos, item, use), cancelled);
	}

	/** What the player does with an item that is not {@link #refusal refused}. */
	private static Use use(Item item) {
		return item instanceof BucketItem bucket ? new Bucket(bucket) : item == Items.BONE_MEAL ? new BoneMeal()
			: item == Items.ENDER_EYE ? new EnderEye() : new FlintAndSteel();
	}

	/** Why the player cannot use the item, whatever it is for, or null. */
	static ToolResult refusal(LocalPlayer player, Item item) {
		List<String> carried = player.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty())
			.map(stack -> Carried.id(stack.getItem())).toList();
		return UseRules.refusal(Carried.id(item), carried, item instanceof BlockItem ? "place_block"
			: Carried.placeOnBody(player, new ItemStack(item)) != null ? "equip" : null);
	}
}
