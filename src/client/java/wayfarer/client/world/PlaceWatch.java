package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.StrawBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.portal.PortalShape;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.BlockPlace;
import wayfarer.core.places.Contents;
import wayfarer.core.places.UsedPlace;
import wayfarer.core.places.UsedPlaces;
import wayfarer.notes.PlaceMemory;
import wayfarer.notes.WorldFolder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Sees which chests, beds, portals and other blocks with a screen the player uses, whether the AI or the user has them do it, and has them remembered. Nobody
 * tells the client which block a screen belongs to, so it is the one on which the player has clicked and to which the server has not answered yet. Client
 * thread only.
 */
public final class PlaceWatch {
	/** What the server says when a click on a bed or a respawn anchor makes it the spawn. Vanilla: a literal in {@code ServerPlayer.setRespawnPosition}. */
	private static final String SPAWN_IS_SET = "block.minecraft.set_spawn";
	/** What it says when the player cannot come back to life there. Vanilla: {@code ClientPacketListener.handleGameEvent}. */
	private static final String SPAWN_IS_LOST = "block.minecraft.spawn.not_valid";
	/** Vanilla: the most blocks that a nether portal can have ({@code PortalShape}). */
	private static final int PORTAL_BLOCKS = PortalShape.MAX_WIDTH * PortalShape.MAX_HEIGHT;

	/**
	 * A click on a block that has a screen.
	 *
	 * @param number that of the click, by which the server answers it
	 */
	private record Clicked(Level level, BlockPos pos, BlockState state, int number) {
		boolean isAnswered() {
			return ((BlockChanges) level).wayfarer$acknowledged() >= number;
		}
	}

	/**
	 * A block whose screen is open.
	 *
	 * @param slots those of the block, without those of the player
	 */
	private record Open(AbstractContainerMenu menu, List<Slot> slots, BlockPlace at, BlockState state, BlockPos otherHalf) {
	}

	/**
	 * A portal that the player was in.
	 *
	 * @param player on the other side there is another object for them
	 * @param tick   when they were in it last
	 */
	private record Portal(String block, BlockPlace at, LocalPlayer player, int tick) {
	}

	/** Null outside a world, and where nothing is remembered. */
	private PlaceMemory memory;
	private boolean inWorld;
	private int tick;
	/** The game time a tick ago, for what is only known to be over when the world is gone. */
	private long time;
	/** Those whose screen can still open. */
	private final List<Clicked> clicked = new ArrayList<>();
	/** The bed or respawn anchor on which the player has clicked last, as the place where they come back to life, which the server has to say. Or null. */
	private UsedPlace rest;
	/** Null when no screen is open, or one that belongs to no block. */
	private Open open;
	/** Where the player sleeps, or null. */
	private BlockPos bed;
	/** The portal that the player is in, or was in just before, also in the dimension from which they came. Null without one. */
	private Portal portal;
	/** What was no longer there a second ago. */
	private Set<Pos> missing = Set.of();

	private PlaceWatch() {
	}

	/** Watches from now on. */
	public static PlaceWatch register() {
		PlaceWatch watch = new PlaceWatch();
		UseBlockCallback.EVENT.register((_, level, _, hit) -> {
			if (level.isClientSide()) watch.click(level, hit.getBlockPos().immutable());
			return InteractionResult.PASS;
		});
		ClientReceiveMessageEvents.GAME.register((message, _) -> {
			if (message.getContents() instanceof TranslatableContents text) watch.hear(text.getKey());
		});
		ClientTickEvents.END_CLIENT_TICK.register(watch::tick);
		// Whoever closes the game with a chest open gets no other tick.
		ClientLifecycleEvents.CLIENT_STOPPING.register(_ -> {
			if (watch.open != null) watch.closed();
		});
		return watch;
	}

	/** What is remembered of the world that the player is in, or null when that is none, or a server that the game knows nothing of. */
	public PlaceMemory here(Minecraft mc) {
		if (!inWorld && mc.level != null) {
			inWorld = true;
			WorldFolder folder = WorldNotes.folder(mc);
			memory = folder == null ? null : new PlaceMemory(folder, Util.ioPool());
		}
		return memory;
	}

	private void tick(Minecraft mc) {
		tick++;
		if (mc.level == null || mc.player == null) {
			if (open != null) closed();
			inWorld = false;
			memory = null;
			clicked.clear();
			rest = null;
			portal = null;
			bed = null;
			return;
		}
		if (here(mc) == null) return;
		time = mc.level.getGameTime();
		screen(mc.player);
		sleep(mc.player);
		pass(mc.player);
		if (tick % WaitLimits.SECOND == 0) forget(mc.level);
	}

	private void click(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof AbstractBedBlock || state.is(Blocks.RESPAWN_ANCHOR)) rest = bedAt(level, pos);
		// Vanilla: what opens a screen has a menu, except for the ender chest. The click is sent, with the next number, after this.
		if (Containers.is(state) || state.getMenuProvider(level, pos) != null) {
			clicked.add(new Clicked(level, pos, state, ((BlockChanges) level).wayfarer$lastSent() + 1));
		}
	}

	private void hear(String message) {
		if (memory == null) return;
		if (message.equals(SPAWN_IS_SET) && rest != null) remember(rest);
		if (message.equals(SPAWN_IS_LOST)) memory.change(UsedPlaces::withoutSpawn);
	}

	private void screen(LocalPlayer player) {
		AbstractContainerMenu now = player.containerMenu;
		if (open != null && open.menu() != now) closed();
		// Vanilla: the server counts its menus from 1 (ServerPlayer.nextContainerCounter), and the inventory of the player has the number 0.
		if (open == null && now.containerId != 0) opened(player, now);
		// Vanilla: the server opens the screen of a block before it answers the click on it (ServerGamePacketListenerImpl.tick), but both can come in one tick.
		clicked.removeIf(click -> click.level() != player.level() || click.isAnswered());
	}

	private void opened(LocalPlayer player, AbstractContainerMenu menu) {
		// When the player has clicked on several blocks before the server has answered, nobody knows which of them it is.
		if (clicked.stream().map(Clicked::pos).distinct().count() != 1) return;
		Clicked click = clicked.getLast();
		open = new Open(menu, menu.slots.stream().filter(slot -> slot.container != player.getInventory()).toList(), BlockPlaces.of(click.level(), click.pos()),
			click.state(), Containers.otherHalf(click.level(), click.pos()));
	}

	/** Remembers the block whose screen is no longer open, with what was in it at the end. */
	private void closed() {
		Open last = open;
		open = null;
		String block = BlockSurroundings.id(last.state());
		if (!Containers.is(last.state())) {
			remember(UsedPlace.station(block, last.at(), time));
			return;
		}
		// The number of a menu's contents is 0 until the server has sent them.
		if (last.menu().getStateId() == 0) return;
		Contents contents = Contents.of((int) last.slots().stream().filter(slot -> !slot.hasItem()).count(),
			last.slots().stream().filter(Slot::hasItem).map(slot -> Carried.listed(slot.getItem())).toList());
		remember(UsedPlace.chest(block, last.at(), last.otherHalf() == null ? null : BlockSurroundings.pos(last.otherHalf()), contents, time));
	}

	private void remember(UsedPlace place) {
		memory.change(places -> places.with(place));
	}

	private void sleep(LocalPlayer player) {
		BlockPos now = player.getSleepingPos().orElse(null);
		// Vanilla: a straw bed is only there to sleep in, and gone afterwards.
		if (now != null && !now.equals(bed) && !(player.level().getBlockState(now).getBlock() instanceof StrawBedBlock)) remember(bedAt(player.level(), now));
		bed = now;
	}

	/** The same place for both halves of a bed. */
	private static UsedPlace bedAt(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		BlockPos head = state.getBlock() instanceof AbstractBedBlock && state.getValue(AbstractBedBlock.PART) == BedPart.FOOT
			? pos.relative(AbstractBedBlock.getConnectedDirection(state)) : pos;
		return UsedPlace.bed(BlockSurroundings.id(state), BlockPlaces.of(level, head), level.getGameTime());
	}

	/** Remembers the portal through which the player has come here, once the world is there on this side. */
	private void pass(LocalPlayer player) {
		BlockPlace feet = BlockPlaces.of(player.level(), player.blockPosition());
		BlockState in = player.getInBlockState();
		boolean inPortal = in.is(Blocks.NETHER_PORTAL) || in.is(Blocks.END_PORTAL);
		// Whoever dies comes back to life in another dimension without going through it.
		if (portal != null && CauseOfDeath.hasDied(portal.player())) portal = null;
		if (portal != null && !portal.at().dimension().equals(feet.dimension())) {
			if (!player.connection.hasClientLoaded()) return;
			BlockPlace cameOut = inPortal ? portalAt(player.level(), player.blockPosition(), in.getBlock()) : feet;
			if (inPortal) remember(UsedPlace.portal(BlockSurroundings.id(in), cameOut, null, time));
			remember(UsedPlace.portal(portal.block(), portal.at(), cameOut, time));
			portal = null;
		} else if (inPortal) {
			portal = new Portal(BlockSurroundings.id(in), portalAt(player.level(), player.blockPosition(), in.getBlock()), player, tick);
		} else if (portal != null && tick - portal.tick() > WaitLimits.UNCONFIRMED) {
			portal = null;
		}
	}

	/** The same block for every place in one portal: the first one from the bottom up. */
	private static BlockPlace portalAt(Level level, BlockPos in, Block block) {
		Set<Pos> blocks = new HashSet<>();
		BlockPos.breadthFirstTraversal(in, PORTAL_BLOCKS, PORTAL_BLOCKS, (pos, next) -> Direction.stream().map(pos::relative).forEach(next), pos -> {
			if (!level.getBlockState(pos).is(block)) return BlockPos.TraversalNodeStatus.SKIP;
			blocks.add(BlockSurroundings.pos(pos));
			return BlockPos.TraversalNodeStatus.ACCEPT;
		});
		return BlockPlaces.of(level, BlockSurroundings.at(blocks.stream().min(Pos.UPWARD).orElseThrow()));
	}

	/**
	 * Forgets what is no longer there, as far as the player sees it. It has to be gone for a second: when the server does not let the player break something, it is
	 * gone only until the server puts it back. Of a large chest both halves have to be there, because nobody knows what was in which.
	 */
	private void forget(ClientLevel level) {
		String dimension = level.dimension().identifier().toString();
		Set<Pos> now = new HashSet<>();
		for (UsedPlace place : memory.known().places()) {
			if (!place.dimension().equals(dimension)) continue;
			Stream.of(place.pos(), place.otherHalf()).filter(Objects::nonNull).filter(pos -> isGone(level, place, BlockSurroundings.at(pos))).forEach(now::add);
		}
		now.stream().filter(missing::contains).forEach(pos -> memory.change(places -> places.without(dimension, pos)));
		missing = now;
	}

	/** Weather and wear change the id of a copper chest or an anvil, so it is enough when the block is one of the same sort. */
	private static boolean isGone(ClientLevel level, UsedPlace place, BlockPos pos) {
		if (!level.isLoaded(pos)) return false;
		BlockState there = level.getBlockState(pos);
		Block used = BlockSurroundings.block(place.block());
		return !BlockSurroundings.id(there).equals(place.block())
			&& (used == null || there.getBlock().getClass() != used.getClass() && !(there.getBlock() instanceof ChestBlock && used instanceof ChestBlock));
	}
}
