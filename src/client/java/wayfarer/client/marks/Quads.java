package wayfarer.client.marks;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import wayfarer.core.marks.Opening;

import java.util.Collection;
import java.util.List;

/** Draws flat shapes in the world, each four corners of a list. */
final class Quads {
	/** What is drawn through walls needs a texture. This one has no holes and is nearly white, so that the colors stay as they are. */
	private static final Identifier WHITE = Identifier.withDefaultNamespace("textures/block/snow.png");
	/** The vanilla outline of glowing entities. */
	private static final RenderType GLOW = RenderTypes.outline(WHITE);
	/** Vanilla draws names behind walls with it. */
	private static final RenderType THROUGH_WALLS = RenderTypes.textSeeThrough(WHITE);

	/** @param color ARGB */
	record Corner(Vec3 at, int color) {
	}

	private Quads() {
	}

	/** Fills them with their colors, which can be seen through. What is behind blocks stays hidden. */
	static void fill(LevelSubmitContext context, List<Corner> corners) {
		submit(context, RenderTypes.debugFilledBox(), corners);
	}

	/** The same, but what is behind blocks can be seen, too. */
	static void fillThroughWalls(LevelSubmitContext context, List<Corner> corners) {
		submit(context, THROUGH_WALLS, corners);
	}

	/** Draws one glowing line around all of them together, also where they are behind blocks. */
	static void glow(LevelSubmitContext context, List<Corner> corners) {
		submit(context, GLOW, corners);
	}

	private static void submit(LevelSubmitContext context, RenderType type, List<Corner> corners) {
		if (corners.isEmpty()) return;
		Vec3 eyes = context.levelState().cameraRenderState.pos;
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), type, (pose, buffer) -> {
			for (Corner corner : corners) {
				// Seen from the eyes before it becomes a float, which is too coarse far from the middle of the world: the shapes would tremble.
				Vector3f at = corner.at().subtract(eyes).toVector3f();
				buffer.addVertex(pose, at.x, at.y, at.z).setUv(0, 0).setColor(corner.color());
			}
		});
	}

	/** @param from where the block at 0,0,0 is */
	static List<Corner> of(Collection<Opening.Face> faces, Vec3 from, int color) {
		return faces.stream().flatMap(face -> face.corners().stream()).map(at -> new Corner(from.add(at.x(), at.y(), at.z()), color)).toList();
	}
}
