package wayfarer.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.MinecraftServer.MultiplayerScope;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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
	private static final List<Friend> HERE = new CopyOnWriteArrayList<>();

	static {
		ServerTickEvents.END_SERVER_TICK.register(_ -> HERE.forEach(Friend::tick));
		// The server of the next world would wait forever for the chunk in which they were in this one.
		ServerLifecycleEvents.SERVER_STOPPING.register(_ -> HERE.clear());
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
		((PublishedServer) server).wayfarer$setMultiplayerScope(MultiplayerScope.LAN);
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

	/** Lets them lie down in the bed there, beside which they stand, or get up and lie down again. It has to be dark. */
	void liesDown(TestServerContext server, BlockPos bed) {
		String problem = server.computeOnServer(s -> {
			if (player.isSleeping()) player.stopSleepInBed(false, true);
			ServerLevel level = s.overworld();
			BlockState there = level.getBlockState(bed);
			return player.startSleepInBed((AbstractBedBlock) there.getBlock(), there, level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, bed), bed)
				.left().map(Object::toString).orElse(null);
		});
		if (problem != null) throw new AssertionError("the friend cannot sleep: " + problem);
	}

	void getsUp(TestServerContext server) {
		server.runOnServer(_ -> player.stopSleepInBed(false, true));
	}

	/** Takes half a heart from them, as from a hit of the first mob in that block, or from a fall when it is null. */
	void isHurt(TestServerContext server, BlockPos by) {
		server.runOnServer(s -> {
			DamageSources sources = s.overworld().damageSources();
			// So that the next hit counts, however soon it comes.
			player.setInvulnerableTime(0);
			player.hurtServer(s.overworld(), by == null ? sources.fall() : sources.mobAttack(s.overworld().getEntitiesOfClass(Mob.class, new AABB(by)).getFirst()), 1);
		});
	}

	/** Lets them say something in the chat, as when they type it. */
	void says(TestServerContext server, String text) {
		server.runOnServer(s -> s.getPlayerList().broadcastChatMessage(PlayerChatMessage.unsigned(player.getUUID(), text), player, ChatType.bind(ChatType.CHAT, player)));
	}

	/** The same to this player alone, as with {@code /msg}. */
	void whispers(TestServerContext server, ServerPlayer to, String text) {
		server.runOnServer(_ -> to.sendChatMessage(OutgoingChatMessage.create(PlayerChatMessage.unsigned(player.getUUID(), text)), false,
			ChatType.bind(ChatType.MSG_COMMAND_INCOMING, player)));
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
			if (HERE.isEmpty()) ((PublishedServer) s).wayfarer$setMultiplayerScope(MultiplayerScope.OFF);
		});
		ctx.waitFor(mc -> mc.player.connection.getPlayerInfo(player.getUUID()) == null);
	}
}
