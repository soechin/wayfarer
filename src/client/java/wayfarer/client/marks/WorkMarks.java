package wayfarer.client.marks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Watchable.Work;
import wayfarer.client.marks.Quads.Corner;
import wayfarer.core.marks.Opening;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/** Shows what the player is going to dig and to place, also behind blocks: a glowing orange line around each opening, and see-through blocks. */
final class WorkMarks {
	/** Design choice: an orange that neither the way nor most blocks have. ARGB. */
	private static final int COLOR = 0xFFFFA050;
	/** Design choice: the same orange over the blocks to dig, so faint that they still look like themselves. ARGB. */
	private static final int TINT = 0x20FF9640;
	/** Design choice: how much of the blocks to place is seen behind others. ARGB. */
	private static final int BEHIND = 0x48FFFFFF;
	/** Design choice: what is added where nothing is before them. Both together are see-through enough not to be taken for a block that is there. ARGB. */
	private static final int IN_SIGHT = 0x48FFFFFF;
	/** Vanilla draws names behind walls with it. The texture is that of all blocks together ({@code TextureAtlas.LOCATION_BLOCKS}, which is deprecated). */
	private static final RenderType THROUGH_WALLS = RenderTypes.textSeeThrough(Identifier.withDefaultNamespace("textures/atlas/blocks.png"));
	/** Design choice: a bit smaller than a block, so that it does not flicker where it touches others. */
	private static final float GHOST_SIZE = 0.98F;

	/** @param light how bright it is there, as vanilla packs it */
	private record Ghost(Pos place, int light) {
	}

	/** What to draw in each frame until the next game tick. */
	private List<Corner> tint = List.of();
	private List<Corner> around = List.of();
	private List<Ghost> ghosts = List.of();
	private BlockState block;

	/** @param work what to show from now on, or null */
	void show(ClientLevel level, Work work) {
		Opening opening = new Opening(work == null ? List.of() : work.dig());
		tint = Quads.of(opening.faces(), Vec3.ZERO, TINT);
		around = Quads.of(opening.faces(), Vec3.ZERO, COLOR);
		block = work == null ? null : work.block();
		ghosts = block == null ? List.of() : work.place().stream().map(place -> new Ghost(place, LightCoordsUtil.getLightCoords(level, pos(place)))).toList();
	}

	void draw(LevelSubmitContext context) {
		Quads.fill(context, tint);
		Quads.glow(context, around);
		if (ghosts.isEmpty()) return;
		List<BlockStateModelPart> parts = parts(block);
		Vec3 eyes = context.levelState().cameraRenderState.pos;
		PoseStack poses = context.poseStack();
		for (Ghost ghost : ghosts) {
			poses.pushPose();
			poses.translate(ghost.place().x() + 0.5 - eyes.x, ghost.place().y() + 0.5 - eyes.y, ghost.place().z() + 0.5 - eyes.z);
			poses.scale(GHOST_SIZE, GHOST_SIZE, GHOST_SIZE);
			poses.translate(-0.5, -0.5, -0.5);
			context.submitNodeCollector().submitCustomGeometry(poses, THROUGH_WALLS, (pose, buffer) -> ghost(parts, BEHIND, ghost.light(), pose, buffer));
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

	private static BlockPos pos(Pos p) {
		return new BlockPos(p.x(), p.y(), p.z());
	}
}
