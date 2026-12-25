package wayfarer.client.marks;

import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhases;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import wayfarer.core.marks.Frames;
import wayfarer.core.marks.Frames.Sides;
import wayfarer.core.marks.Opening;
import wayfarer.core.marks.Trail.Vector;
import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.List;

/** Draws flat shapes in the world, each four corners of a list. */
final class Quads {
	/** Design choice: the rim of a frame has the color of its lines, but so dark that the lines stand out from what is bright, too. */
	private static final float RIM_BRIGHTNESS = 0.25F;
	/** Design choice: how wide the rim is, as a part of the lines. Derived: 1 pixel for those of 2.5, which vanilla has on screens up to 1920 wide. */
	private static final float RIM_WIDTH = 0.4F;

	/** @param color ARGB */
	record Corner(Vec3 at, int color) {
	}

	private Quads() {
	}

	/** Fills them with their colors, which can be seen through. What is behind blocks stays hidden. */
	static void fill(LevelSubmitContext context, List<Corner> corners) {
		if (!corners.isEmpty()) context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.debugFilledBox(), geometry(context, corners));
	}

	/** The same, but what is behind blocks can be seen, too. Like the other one, it shows both sides of a shape: the line of a way can turn its back. */
	static void fillThroughWalls(LevelSubmitContext context, List<Corner> corners) {
		if (!corners.isEmpty()) throughWalls(context, RenderTypes.debugFilledBox(), geometry(context, corners));
	}

	/**
	 * Draws a shape after everything else in the world, as if there were no blocks: vanilla forgets before it how far away they are. The type that
	 * vanilla has for text behind walls does not do: it leaves out the back of a shape, and with improved transparency it stops the game.
	 */
	static void throughWalls(LevelSubmitContext context, RenderType type, CustomGeometryRenderer shape) {
		context.submitNodeCollector().submitCustom(SubmitRenderPhases.ALWAYS_ON_TOP,
			new CustomFeatureRenderer.Submit(context.poseStack().last().copy(), type, shape));
	}

	/**
	 * Draws a frame around the blocks, also where they are behind others. Its lines are as wide as those that vanilla draws around the block the
	 * player looks at, and have a thin dark rim. The vanilla glow does not do for it: it blurs the rim and rounds the corners.
	 *
	 * @param from  where the block at 0,0,0 is
	 * @param color RGB
	 */
	static void frames(LevelSubmitContext context, Collection<Pos> blocks, Sides sides, Vec3 from, int color) {
		if (blocks.isEmpty()) return;
		float line = Minecraft.getInstance().getWindow().getAppropriateLineWidth();
		// In whole pixels, or it would be wider on one side of a line than on the other.
		int rim = Math.max(1, Math.round(RIM_WIDTH * line));
		// Vanilla draws what is farther away first. Two edges that meet are at most a block nearer or farther than each other, so all of the rim is
		// under the lines when it is a block farther away. That is not seen, as each corner goes straight away from the eyes.
		Vec3 eyes = context.levelState().cameraRenderState.pos;
		fillThroughWalls(context, lines(context, blocks, sides, from, line + 2 * rim, ARGB.scaleRGB(ARGB.opaque(color), RIM_BRIGHTNESS)).stream()
			.map(corner -> new Corner(corner.at().add(corner.at().subtract(eyes).normalize()), corner.color())).toList());
		fillThroughWalls(context, lines(context, blocks, sides, from, line, ARGB.opaque(color)));
	}

	/** @param width in pixels */
	private static List<Corner> lines(LevelSubmitContext context, Collection<Pos> blocks, Sides sides, Vec3 from, float width, int color) {
		CameraRenderState camera = context.levelState().cameraRenderState;
		// The matrix holds 1 / tan(half of the field of view), so this is half of a pixel, as seen one block away.
		double halfPixel = 1 / (camera.projectionMatrix.m11() * Minecraft.getInstance().getWindow().getHeight());
		return Frames.of(blocks, sides, vector(camera.pos.subtract(from)), width * halfPixel).stream().map(at -> new Corner(from.add(at.x(), at.y(), at.z()), color)).toList();
	}

	static Vector vector(Vec3 place) {
		return new Vector(place.x, place.y, place.z);
	}

	private static CustomGeometryRenderer geometry(LevelSubmitContext context, List<Corner> corners) {
		Vec3 eyes = context.levelState().cameraRenderState.pos;
		return (pose, buffer) -> {
			for (Corner corner : corners) {
				// Seen from the eyes before it becomes a float, which is too coarse far from the middle of the world: the shapes would tremble.
				Vector3f at = corner.at().subtract(eyes).toVector3f();
				buffer.addVertex(pose, at.x, at.y, at.z).setColor(corner.color());
			}
		};
	}

	static List<Corner> of(Collection<Opening.Face> faces, int color) {
		return faces.stream().flatMap(face -> face.corners().stream()).map(at -> new Corner(new Vec3(at.x(), at.y(), at.z()), color)).toList();
	}
}
