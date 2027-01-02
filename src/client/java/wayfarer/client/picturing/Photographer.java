package wayfarer.client.picturing;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.ClientThread;
import wayfarer.client.control.PictureCamera;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.SkyWatch;
import wayfarer.core.control.Handoff;
import wayfarer.core.observe.Coords;
import wayfarer.core.picturing.Exposure;
import wayfarer.core.picturing.PictureTarget;
import wayfarer.core.picturing.Shot;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeoutException;

/** Takes the pictures that the AI asks for, one after the other. */
public final class Photographer {
	/** Derived: as long as the land may take to be drawn, and the same allowance for a busy client thread as any other call. */
	private static final long LONGEST_MS = Exposure.LONGEST_MS + ClientThread.TIMEOUT_MS;
	/** Completes when the camera is free after the picture that was asked for last. An AI can ask for several at the same time. */
	private static CompletableFuture<Void> last = CompletableFuture.completedFuture(null);
	/** The picture that is being taken, or null. Client thread only. */
	private static Order order;

	private Photographer() {
	}

	/**
	 * To be called on an MCP thread, which waits for the picture.
	 *
	 * @param cancelled completes when the AI cancels the call, which turns the camera back at once
	 */
	public static ToolResult take(PictureTarget target, CompletionStage<Void> cancelled) throws Exception {
		CompletableFuture<Void> free = new CompletableFuture<>();
		CompletableFuture<Void> before;
		synchronized (Photographer.class) {
			before = last;
			last = free;
		}
		try {
			Handoff.await(before, Long.MAX_VALUE);
			return takeNow(target, cancelled.toCompletableFuture());
		} finally {
			Minecraft.getInstance().execute(Photographer::end);
			free.complete(null);
		}
	}

	private static ToolResult takeNow(PictureTarget target, CompletableFuture<Void> cancelled) throws Exception {
		Order mine = new Order(target);
		ToolResult refused = cancelled.isDone() ? null : ClientThread.call(() -> begin(mine));
		if (refused != null) return refused;
		try {
			Handoff.await(CompletableFuture.anyOf(mine.reply, cancelled), LONGEST_MS);
		} catch (TimeoutException _) {
			throw new TimeoutException("the game did not draw the picture");
		}
		// Nobody reads the reply to a call that was cancelled.
		return mine.reply.isDone() ? mine.reply.get() : ToolResult.error(ErrorCode.TIMEOUT, "the call was cancelled");
	}

	/** Turns the camera there, or answers why not. */
	private static ToolResult begin(Order mine) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		if (mine.target.isFromAbove()) {
			Vec3 place = mc.player.getEyePosition().add(0, mine.target.up(), 0);
			BlockPos block = BlockPos.containing(place);
			BlockState there = mc.level.getBlockState(block);
			if (there.isViewBlocking(mc.level, block, AABB.ofSize(place, 0, 0, 0))) return PictureTarget.blocked(BlockSurroundings.id(there));
		}
		PictureCamera.aim(mine.target);
		order = mine;
		return null;
	}

	private static void end() {
		if (order == null) return;
		order = null;
		PictureCamera.release();
	}

	/** The world has been drawn, and neither the hand of the player nor the HUD is over it yet. */
	public static void drawn(RenderTarget world) {
		if (order == null) return;
		Exposure.Frame frame = order.exposure.frame(Util.getMillis(), isAllDrawn());
		if (frame == Exposure.Frame.WAIT) return;
		Order mine = order;
		String text = text(mine.target, frame == Exposure.Frame.COMPLETE);
		end();
		Screenshot.takeScreenshot(world, image -> mine.pixels.complete(Pixels.of(image, text)));
	}

	/** Whether each part of the land in front of the camera is there and has faded in. */
	private static boolean isAllDrawn() {
		Minecraft mc = Minecraft.getInstance();
		long now = Util.getMillis();
		long fade = Util.toMillis(mc.options.chunkSectionFadeInTime().get());
		return mc.levelRenderer.visibleSections().stream().allMatch(section -> section.getSectionMesh() != CompiledSectionMesh.UNCOMPILED
			&& section.getVisibility(now, fade) >= 1);
	}

	private static String text(PictureTarget target, boolean complete) {
		Minecraft mc = Minecraft.getInstance();
		Vec3 feet = mc.player.position();
		ChunkPos chunk = ChunkPos.containing(BlockSurroundings.at(target.middle()));
		return new Shot(Coords.block(feet.x, feet.y, feet.z), PictureCamera.view(mc.player.getEyePosition()), target.isFromAbove(), SkyWatch.sky(mc.level),
			mc.level.getChunkSource().hasChunk(chunk.x(), chunk.z()), complete).text();
	}

	/** One picture that the AI waits for. */
	private static final class Order {
		final PictureTarget target;
		final Exposure exposure = new Exposure();
		final CompletableFuture<Pixels> pixels = new CompletableFuture<>();
		/** Made on a thread of its own, so that the game does not stop for it. */
		final CompletableFuture<ToolResult> reply = pixels.thenApplyAsync(Pixels::reply);

		Order(PictureTarget target) {
			this.target = target;
		}
	}
}
