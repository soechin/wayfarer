package wayfarer.client.marks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Watchable.Work;
import wayfarer.client.marks.Quads.Corner;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.marks.Frames.Sides;
import wayfarer.core.marks.Opening;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * Shows what the player is going to dig, to place and to use, also behind blocks: an orange frame around those to dig, a violet one around the
 * others, and see-through blocks where some will be placed.
 */
final class WorkMarks {
	/** Design choice: an orange that neither the way nor most blocks have. RGB. */
	private static final int DIG = 0xFFA050;
	/** Design choice: a pale violet for the blocks to place and to use, so that they are not taken for the goal of a walk. RGB. */
	private static final int OTHERS = 0xC8A0FF;
	/** The same orange over the blocks to dig. Design choice: an eighth of it, so faint that they still look like themselves. ARGB. */
	private static final int TINT = ARGB.color(0x20, DIG);
	/** Design choice: how much of the blocks to place is seen behind others. ARGB. */
	private static final int BEHIND = 0x48FFFFFF;
	/** Design choice: what is added where nothing is before them. Both together are see-through enough not to be taken for a block that is there. ARGB. */
	private static final int IN_SIGHT = 0x48FFFFFF;
	/** Design choice: a bit smaller than a block, so that it does not flicker where it touches others. Cost: a thin gap between two of them. */
	private static final float GHOST_SIZE = 0.98F;

	/** @param light how bright it is there, as vanilla packs it */
	private record Ghost(Pos place, int light) {
	}

	/** What to draw in each frame until the next game tick. */
	private List<Corner> tint = List.of();
	private List<Pos> dig = List.of();
	/** Where to place blocks, and those to use. */
	private List<Pos> others = List.of();
	private List<Ghost> ghosts = List.of();
	private BlockState block;

	/**
	 * What to show from now on.
	 *
	 * @param framed what gets frames, or null
	 * @param work   the same, or null when it is done: then the blocks are gone or there, and only the frames stay
	 */
	void show(ClientLevel level, Work framed, Work work) {
		dig = framed == null ? List.of() : framed.dig();
		others = framed == null ? List.of() : Stream.concat(framed.place().stream(), framed.use().stream()).toList();
		tint = work == null ? List.of() : Quads.of(new Opening(work.dig()).faces(), TINT);
		block = work == null ? null : work.block();
		ghosts = block == null ? List.of() : work.place().stream()
			.map(place -> new Ghost(place, LightCoordsUtil.getLightCoords(level, BlockSurroundings.at(place)))).toList();
	}

	void draw(LevelSubmitContext context) {
		Quads.fill(context, tint);
		// The tint lets the blocks to dig look like glass. On the solid ones the lines behind them would be in the way.
		Quads.frames(context, dig, Sides.ALL, Vec3.ZERO, DIG);
		Quads.frames(context, others, Sides.SEEN, Vec3.ZERO, OTHERS);
		if (ghosts.isEmpty()) return;
		List<BlockStateModelPart> parts = parts(block);
		Vec3 eyes = context.levelState().cameraRenderState.pos;
		PoseStack poses = context.poseStack();
		for (Ghost ghost : ghosts) {
			poses.pushPose();
			poses.translate(ghost.place().x() + 0.5 - eyes.x, ghost.place().y() + 0.5 - eyes.y, ghost.place().z() + 0.5 - eyes.z);
			poses.scale(GHOST_SIZE, GHOST_SIZE, GHOST_SIZE);
			poses.translate(-0.5, -0.5, -0.5);
			Quads.throughWalls(context, RenderTypes.translucentMovingBlock(), (pose, buffer) -> ghost(parts, BEHIND, ghost.light(), pose, buffer));
			context.submitNodeCollector().submitCustomGeometry(poses, RenderTypes.translucentMovingBlock(),
				(pose, buffer) -> ghost(parts, IN_SIGHT, ghost.light(), pose, buffer));
			poses.popPose();
		}
	}

	private static void ghost(List<BlockStateModelPart> parts, int color, int light, PoseStack.Pose pose, VertexConsumer buffer) {
		QuadInstance look = new QuadInstance();
		look.setColor(color);
		look.setLightCoords(light);
		look.setOverlayCoords(OverlayTexture.NO_OVERLAY);
		for (BlockStateModelPart part : parts) {
			// The quads without a direction are those that no neighbor hides.
			Stream.concat(Stream.of((Direction) null), Arrays.stream(Direction.values()))
				.forEach(side -> part.getQuads(side).forEach(quad -> buffer.putBakedQuad(pose, quad, look)));
		}
	}

	private static List<BlockStateModelPart> parts(BlockState block) {
		List<BlockStateModelPart> parts = new ArrayList<>();
		// The same look in every frame.
		Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(block).collectParts(RandomSource.create(0), parts);
		return parts;
	}
}
