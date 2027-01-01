package wayfarer.client.world;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.TrackedWaypoint;
import wayfarer.client.mixin.WaypointAngleAccessor;
import wayfarer.client.mixin.WaypointBlockAccessor;
import wayfarer.client.mixin.WaypointChunkAccessor;
import wayfarer.core.observe.SeenPlayer;
import wayfarer.core.observe.SeenPlayer.Where;
import wayfarer.core.result.ForeignText;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The other players in the game. Client thread only. */
public final class OtherPlayers {
	private OtherPlayers() {
	}

	/** As replies write it. */
	public static String name(Player player) {
		return ForeignText.word(player.getGameProfile().name());
	}

	/** Those in the list that a player sees with the tab key, each with what is known of where they are. */
	public static List<SeenPlayer> seen(LocalPlayer player) {
		ClientPacketListener connection = player.connection;
		Map<UUID, Where> shown = shown(player);
		return connection.getListedOnlinePlayers().stream().map(PlayerInfo::getProfile).filter(one -> !one.id().equals(player.getUUID())).map(one -> {
			String name = ForeignText.word(one.name());
			if (player.level().getPlayerByUUID(one.id()) instanceof Player near) {
				return new SeenPlayer(name, new Where.At(near.getX(), near.getY(), near.getZ()), new SeenPlayer.Body(near.getHealth(), near.getMaxHealth(), near.isSleeping()));
			}
			return new SeenPlayer(name, shown.getOrDefault(one.id(), new Where.Unknown()), null);
		}).toList();
	}

	/**
	 * Those that the locator bar shows. Vanilla: the server tells the block of one in a chunk that the client has, only the chunk of one farther away, and from
	 * 332 blocks on only the direction ({@code LivingEntity.makeWaypointConnectionWith}, {@code WaypointTransmitter.REALLY_FAR_DISTANCE}). It tells nothing of
	 * one who sneaks, is invisible or is in another dimension, and of nobody with the game rule {@code locator_bar} off.
	 */
	private static Map<UUID, Where> shown(LocalPlayer player) {
		Map<UUID, Where> places = new HashMap<>();
		player.connection.getWaypointManager().forEachWaypoint(player, waypoint -> waypoint.id().left().ifPresent(id -> {
			Where where = where(waypoint);
			if (where != null) places.put(id, where);
		}));
		return places;
	}

	private static Where where(TrackedWaypoint waypoint) {
		if (waypoint instanceof WaypointBlockAccessor near) {
			Vec3i block = near.wayfarer$block();
			return new Where.At(block.getX(), block.getY(), block.getZ());
		}
		if (waypoint instanceof WaypointChunkAccessor farther) {
			BlockPos middle = farther.wayfarer$chunk().getMiddleBlockPosition(0);
			return new Where.Around(middle.getX(), middle.getZ());
		}
		if (!(waypoint instanceof WaypointAngleAccessor far)) return null;
		return new Where.Toward(-Math.sin(far.wayfarer$angle()), Math.cos(far.wayfarer$angle()));
	}

	/**
	 * Somebody who keeps the player from doing something with that block, with where they stand, or null: they are in its place, or between it and the eyes of
	 * the player.
	 */
	public static String at(LocalPlayer player, BlockPos pos) {
		AABB place = new AABB(pos);
		Vec3 eye = player.getEyePosition();
		return player.level().players().stream().filter(one -> one != player && !one.isSpectator())
			.filter(one -> one.getBoundingBox().intersects(place) || Obstacle.isBetween(one, eye, place.getCenter())).findFirst()
			.map(one -> name(one) + " at " + BlockSurroundings.text(one.blockPosition())).orElse(null);
	}

	/** Why something does not work with that block when somebody or something is in the way. */
	public static String inTheWay(LocalPlayer player, BlockPos pos, String what) {
		return SeenPlayer.inTheWay(at(player, pos), what);
	}
}
