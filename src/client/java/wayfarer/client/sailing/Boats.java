package wayfarer.client.sailing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.AbstractChestBoat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.mixin.SeatInvoker;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.core.sailing.Boat;
import wayfarer.core.sailing.SailReport;

import java.util.stream.Stream;

/** Boats and rafts in the game, with a chest or without one. Client thread only. */
final class Boats {
	private Boats() {
	}

	static boolean isBoat(ItemStack stack) {
		return stack.getItem() instanceof BoatItem;
	}

	/** The boat that comes of that item, before it is anywhere, to ask what vanilla asks of it before it puts it onto the water ({@code BoatItem.getBoat}). */
	static AbstractBoat unlaunched(LocalPlayer player, Item item) {
		return (AbstractBoat) TypedEntityData.getType(item.getDefaultInstance()).create(player.level(), EntitySpawnReason.SPAWN_ITEM_USE);
	}

	/** How the rules see it: where it is and how it went in the last tick. */
	static Boat read(AbstractBoat boat) {
		Vec3 went = boat.getDeltaMovement();
		return new Boat(boat.getX(), boat.getZ(), boat.getYRot(), went.x, went.z, Mth.wrapDegrees(boat.getYRot() - boat.yRotO));
	}

	/** The height of the water block that it floats in. Vanilla: its bottom is in there ({@code AbstractBoat.floatBoat}). */
	static int height(AbstractBoat boat) {
		return boat.getBlockY();
	}

	/** Such as {@code oak_boat}. */
	static String id(AbstractBoat boat) {
		return MobSight.id(boat.getType());
	}

	/** Such as {@code oak_boat at 1,2,3}. */
	static String name(AbstractBoat boat) {
		return id(boat) + " at " + BlockSurroundings.text(boat.blockPosition());
	}

	/** Whether the player could get into it, which has one seat with a chest and two without one. */
	static boolean hasSeat(AbstractBoat boat, LocalPlayer player) {
		return ((SeatInvoker) boat).wayfarer$canAddPassenger(player);
	}

	/**
	 * Why the player leaves it there when they have got out of it, or null.
	 *
	 * @param own whether they have put it there themselves
	 */
	static String whyLeft(LocalPlayer player, AbstractBoat boat, boolean own) {
		return SailReport.whyLeft(boat.isVehicle(), boat instanceof AbstractChestBoat && !own, Carried.tooMuch(player, Stream.of(boat.getPickResult())) == null);
	}
}
