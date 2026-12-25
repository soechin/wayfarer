package wayfarer.client.escaping;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import wayfarer.client.control.Action;
import wayfarer.client.using.Using;
import wayfarer.client.world.Carried;

/** Pours a bucket of water over a player who is on fire, and takes the water back. Client thread only. */
final class Dousing {
	private final LocalPlayer player;
	/** Where the water is, or null before it has been poured. */
	private BlockPos place;

	Dousing(LocalPlayer player) {
		this.player = player;
	}

	/** Whether the player is on fire and it hurts them. In water it goes out at once, but the client learns of that a little later. */
	static boolean burns(LocalPlayer player) {
		return player.isOnFire() && !player.isInWater() && !player.hasEffect(MobEffects.FIRE_RESISTANCE) && !player.getAbilities().invulnerable;
	}

	/** Pours the water where the player stands, or null if they have none or it does not stay there, as in the nether. */
	Action pour() {
		place = player.blockPosition();
		return with(Items.WATER_BUCKET);
	}

	/** Takes back what is still there of it, or null if that is nothing. */
	Action takeBack() {
		return left() == null ? null : with(Items.BUCKET);
	}

	/** Where the water that has been poured still is, or null. */
	BlockPos left() {
		return place != null && player.level().getFluidState(place).isSourceOfType(Fluids.WATER) ? place : null;
	}

	private Action with(Item bucket) {
		boolean can = player.mayBuild() && Carried.slot(player, stack -> stack.is(bucket)) >= 0;
		return can ? Using.onPlace(player, bucket, place, 1).action() : null;
	}
}
