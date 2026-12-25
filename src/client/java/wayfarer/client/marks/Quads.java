package wayfarer.client.marks;

import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhases;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import wayfarer.core.marks.Frames;
import wayfarer.core.marks.Opening;
import wayfarer.core.marks.Trail.Vector;
import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.List;

/** Draws flat shapes in the world, each four corners of a list. */
final class Quads {
	/** The vanilla outline of glowing entities. It needs a texture: this one has no holes and is nearly white, so that the colors stay as they are. */
	private static final RenderType GLOW = RenderTypes.outline(Identifier.withDefaultNamespace("textures/block/snow.png"));

	/**
	 * Design choice: how wide the lines of a frame are, in pixels, before vanilla puts its glow around them. Derived from {@code entity_sobel.fsh},
	 * which mixes each pixel with those beside it: a line of one pixel gets dark, and one of more than three is hollow.
	 */
	private static final double FRAME_WIDTH = 2.5;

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
	 * Draws a glowing frame around each block, also where it is behind others.
	 *
	 * @param from  where the block at 0,0,0 is
	 * @param color RGB
	 */
	static void frames(LevelSubmitContext context, Collection<Pos> blocks, Vec3 from, int color) {
		CameraRenderState camera = context.levelState().cameraRenderState;
		// The matrix holds 1 / tan(half of the field of view), so this is half of a pixel, as seen one block away.
		double halfPixel = 1 / (camera.projectionMatrix.m11() * Minecraft.getInstance().getWindow().getHeight());
		List<Vector> corners = Frames.of(blocks, vector(camera.pos.subtract(from)), FRAME_WIDTH * halfPixel);
		if (corners.isEmpty()) return;
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), GLOW, geometry(context, corners.stream().map(at -> new Corner(from.add(at.x(), at.y(), at.z()), ARGB.opaque(color))).toList()));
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
				buffer.addVertex(pose, at.x, at.y, at.z).setUv(0, 0).setColor(corner.color());
			}
		};
	}

	static List<Corner> of(Collection<Opening.Face> faces, int color) {
		return faces.stream().flatMap(face -> face.corners().stream()).map(at -> new Corner(new Vec3(at.x(), at.y(), at.z()), color)).toList();
	}
}
