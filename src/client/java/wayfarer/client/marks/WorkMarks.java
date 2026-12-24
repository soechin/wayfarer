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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Watchable.Work;
import wayfarer.core.marks.Opening;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/** Shows what the player is going to dig and to place: orange lights around each opening, and see-through blocks. */
final class WorkMarks {
	/** Design choice: shorter than on the way, because a block of stone is dug in 14 game ticks with an iron pickaxe, and its lights go with it. */
	private static final int LIFETIME = 8;
	/** Design choice: an orange that neither the way nor most blocks have. RGB. */
	private static final int COLOR = 0xFFA050;
	/** Design choice: the same orange over the blocks to dig, so faint that they still look like themselves. ARGB. */
	private static final int TINT = 0x20FF9640;
	/** Design choice: see-through enough not to be taken for a block that is there. ARGB. */
	private static final int GHOST = 0x78FFFFFF;
	/** Design choice: a bit smaller than a block, so that it does not flicker where it touches others. */
	private static final float GHOST_SIZE = 0.98F;

	/** @param light how bright it is there, as vanilla packs it */
	private record Ghost(Pos place, int light) {
	}

	private final Lights lights = new Lights(COLOR, LIFETIME);
	/** What to draw in each frame until the next game tick. The first one is null when there is nothing to show. */
	private Opening opening;
	private List<Ghost> ghosts = List.of();
	private BlockState block;

	/** @param work what to show from now on, or null */
	void show(ClientLevel level, Work work) {
		opening = work == null ? null : new Opening(work.dig(), pos -> level.getBlockState(pos(pos)).isSolidRender());
		block = work == null ? null : work.block();
		ghosts = block == null ? List.of() : work.place().stream().map(place -> new Ghost(place, LightCoordsUtil.getLightCoords(level, pos(place)))).toList();
	}

	void light() {
		if (opening == null) return;
		lights.tick();
		lights.keep(opening.motes(), 0);
	}

	void draw(LevelSubmitContext context) {
		if (opening == null) return;
		Vec3 eyes = context.levelState().cameraRenderState.pos;
		PoseStack poses = context.poseStack();
		if (!opening.faces().isEmpty()) {
			poses.pushPose();
			poses.translate(-eyes.x, -eyes.y, -eyes.z);
			List<Opening.Face> faces = List.copyOf(opening.faces());
			context.submitNodeCollector().submitCustomGeometry(poses, RenderTypes.debugFilledBox(), (pose, buffer) -> tint(faces, pose, buffer));
			poses.popPose();
		}
		if (ghosts.isEmpty()) return;
		List<BlockStateModelPart> parts = parts(block);
		for (Ghost ghost : ghosts) {
			poses.pushPose();
			poses.translate(ghost.place().x() + 0.5 - eyes.x, ghost.place().y() + 0.5 - eyes.y, ghost.place().z() + 0.5 - eyes.z);
			poses.scale(GHOST_SIZE, GHOST_SIZE, GHOST_SIZE);
			poses.translate(-0.5, -0.5, -0.5);
			context.submitNodeCollector().submitCustomGeometry(poses, RenderTypes.translucentMovingBlock(), (pose, buffer) -> ghost(parts, ghost.light(), pose, buffer));
			poses.popPose();
		}
	}

	private static void tint(List<Opening.Face> faces, PoseStack.Pose pose, VertexConsumer buffer) {
		for (Opening.Face face : faces) {
			for (Pos corner : face.corners()) buffer.addVertex(pose, corner.x(), corner.y(), corner.z()).setColor(TINT);
		}
	}

	private static void ghost(List<BlockStateModelPart> parts, int light, PoseStack.Pose pose, VertexConsumer buffer) {
		QuadInstance look = new QuadInstance();
		look.setColor(GHOST);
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
