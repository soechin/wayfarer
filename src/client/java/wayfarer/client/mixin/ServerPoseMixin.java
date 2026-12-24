package wayfarer.client.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import wayfarer.client.control.ServerPose;

import java.util.List;

/** Keeps the pose that the server tells apart from the player's own. Vanilla has only one, which both of them set. */
@Mixin(LocalPlayer.class)
public abstract class ServerPoseMixin extends AbstractClientPlayer implements ServerPose {
	@Unique
	private Pose wayfarer$told = Pose.STANDING;
	@Unique
	private Pose wayfarer$own = Pose.STANDING;

	private ServerPoseMixin(ClientLevel level, GameProfile profile) {
		super(level, profile);
	}

	@Override
	public boolean wayfarer$inPose() {
		return wayfarer$told == wayfarer$own;
	}

	/** Vanilla calls it in each tick of the player ({@code Player.updatePlayerPose}), but not with what the server tells. */
	@Override
	public void setPose(Pose pose) {
		super.setPose(pose);
		wayfarer$own = pose;
	}

	/** Vanilla calls it only with what the server tells ({@code SynchedEntityData.assignValues}). */
	@Override
	public void onSyncedDataUpdated(List<SynchedEntityData.DataValue<?>> values) {
		super.onSyncedDataUpdated(values);
		for (SynchedEntityData.DataValue<?> value : values) {
			if (value.value() instanceof Pose pose) wayfarer$told = pose;
		}
	}
}
