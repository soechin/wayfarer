package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.item.ItemUseAnimation;
import wayfarer.core.control.Stare;

import java.util.List;
import java.util.Set;

/**
 * Tells the server of a look a little higher or lower when the player would look a calm enderman in the eyes, as blockagent does ({@code GazeGuard}). What they do goes
 * by where they look here, and nearly nothing on the server does, so that they can look wherever an action has them look. Client thread only.
 */
public final class SentLook {
	/** Vanilla: from how far away an enderman notices that ({@code Enderman.createAttributes}, {@code FOLLOW_RANGE}). */
	private static final double NOTICES = 64;
	/** Vanilla: where these go does not depend on the look. An arrow does, and what is brushed. */
	private static final Set<ItemUseAnimation> GOES_NOWHERE = Set.of(ItemUseAnimation.NONE, ItemUseAnimation.EAT, ItemUseAnimation.DRINK, ItemUseAnimation.BLOCK);
	private static PlayerControl control;
	/** Whether the server was last told of another look than the player has. */
	private static boolean isOther;

	private SentLook() {
	}

	public static void register(PlayerControl theirs) {
		control = theirs;
	}

	/**
	 * To be called when the player is about to tell the server where they are and look.
	 *
	 * @param vanilla tells it
	 * @return whether that was of another look
	 */
	public static boolean send(LocalPlayer player, Runnable vanilla) {
		float pitch = player.getXRot();
		float sent = pitch(player);
		isOther = sent != pitch;
		player.setXRot(sent);
		vanilla.run();
		player.setXRot(pitch);
		return isOther;
	}

	/** To be called before the player clicks. Vanilla: the server turns a block by where it knows them to look ({@code BlockPlaceContext}). */
	public static void sendAsItIs(LocalPlayer player) {
		if (isOther) player.connection.send(new ServerboundMovePlayerPacket.Rot(player.getYRot(), player.getXRot(), player.onGround(), player.horizontalCollision));
	}

	private static float pitch(LocalPlayer player) {
		// There is no control without a folder for the connection info.
		boolean plays = control != null && control.hasPlayer(Minecraft.getInstance());
		if (!plays || player.isUsingItem() && !GOES_NOWHERE.contains(player.getUseItem().getUseAnimation())) return player.getXRot();
		List<Stare.Eyes> endermen = player.level().getEntitiesOfClass(Enderman.class, player.getBoundingBox().inflate(NOTICES), one -> one.isAlive() && !one.isCreepy()).stream()
			.map(one -> one.getEyePosition().subtract(player.getEyePosition())).map(eyes -> new Stare.Eyes(eyes.x, eyes.y, eyes.z)).toList();
		return Stare.pitch(player.getYRot(), player.getXRot(), endermen);
	}
}
