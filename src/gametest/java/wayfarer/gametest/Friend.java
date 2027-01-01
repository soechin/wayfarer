package wayfarer.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import wayfarer.gametest.mixin.PublishedServer;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Somebody else in the world of the test, as if they had joined it from another computer. The server takes them for a player like any other, and so does the
 * client, but nobody sits at their keyboard: they stay where the test puts them. As {@code GameTestHelper.makeMockServerPlayerInLevel} makes one. The selector
 * {@code @a} of a command means them as well, {@code @p} only who is nearest to the spawn.
 */
final class Friend {
	/** Any port: nothing listens to it. */
	private static final int PORT = 25565;
	private static final int NOT_PUBLISHED = -1;
	private static final List<Friend> HERE = new CopyOnWriteArrayList<>();

	static {
		ServerTickEvents.END_SERVER_TICK.register(_ -> HERE.forEach(Friend::tick));
	}

	private final ServerPlayer player;
	private final EmbeddedChannel channel;

	private Friend(ServerPlayer player, EmbeddedChannel channel) {
		this.player = player;
		this.channel = channel;
	}

	/** Lets somebody join in survival mode, puts them in the middle of the block, and waits until the client sees them there. */
	static Friend joins(ClientGameTestContext ctx, TestServerContext server, String name, BlockPos pos) {
		Friend friend = server.computeOnServer(s -> join(s, name));
		friend.goes(server, pos);
		ctx.waitFor(mc -> friend.seen(mc.level.players()) instanceof Player there && there.blockPosition().equals(pos));
		return friend;
	}

	private static Friend join(MinecraftServer server, String name) {
		((PublishedServer) server).wayfarer$setPublishedPort(PORT);
		GameProfile profile = new GameProfile(UUIDUtil.createOfflinePlayerUUID(name), name);
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
		ServerPlayer player = new ServerPlayer(server, server.overworld(), profile, cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		Friend friend = new Friend(player, new EmbeddedChannel(connection));
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setGameMode(GameType.SURVIVAL);
		HERE.add(friend);
		return friend;
	}

	/** What the server does for a player whenever it has heard of their client, which it does for nobody here. What it sends them goes nowhere. */
	private void tick() {
		player.doTick();
		channel.releaseOutbound();
	}

	/** Puts them in the middle of the block, without waiting. */
	void goes(TestServerContext server, BlockPos pos) {
		server.runOnServer(s -> player.teleportTo(s.overworld(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 0, 0, true));
	}

	/** The player as the server has them. Only on its thread. */
	ServerPlayer player() {
		return player;
	}

	/** The one of these who is this one, or null. */
	Player seen(List<? extends Player> players) {
		return players.stream().filter(one -> one.getUUID().equals(player.getUUID())).findFirst().orElse(null);
	}

	/** Lets them leave the world, and waits until the client knows it. */
	void leaves(ClientGameTestContext ctx, TestServerContext server) {
		server.runOnServer(s -> {
			HERE.remove(this);
			player.connection.onDisconnect(new DisconnectionDetails(Component.empty()));
			if (HERE.isEmpty()) ((PublishedServer) s).wayfarer$setPublishedPort(NOT_PUBLISHED);
		});
		ctx.waitFor(mc -> mc.player.connection.getPlayerInfo(player.getUUID()) == null);
	}
}
