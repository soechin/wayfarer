package wayfarer.client.marks;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.marks.Quads.Corner;
import wayfarer.core.marks.Frames.Sides;
import wayfarer.core.marks.Trail.Vector;
import wayfarer.core.marks.Trail;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;

import java.util.ArrayList;
import java.util.List;

/** Shows where the player is walking: a line on the floor along the rest of the way, of another color where they sprint now, and a frame around the block of the goal. */
final class WayMarks {
	/** Design choice: a pale mint, which neither grass, stone, sand nor snow has. RGB. */
	private static final int COLOR = 0xA0FFE4;
	/**
	 * Design choice: a pale lime for where the player sprints now. It is as bright as {@link #COLOR} and only of another hue (CIELAB: both have a lightness of 94).
	 * Derived from the floors on screenshots of grass, stone, deepslate, sand, red sand, snow, planks and prismarine: it differs by 39 or more from {@link #COLOR}
	 * and by 36 or more from the floor (CIE76). Two shades of blue, cyan, green and yellow come nearer to one of the two. Cost: on sand it is less striking than
	 * elsewhere.
	 */
	private static final int SPRINTED = 0xC8FF80;
	/** Design choice: how opaque the line is where it is strongest and behind blocks. Of 255. */
	private static final int BEHIND = 0xA8;
	/**
	 * Design choice: what is added where nothing is before it, so that the player can tell which part is behind a hill. Derived: together they
	 * cover 1 - (1 - 0xA8 / 255) * (1 - 0x40 / 255) = 74% of the floor, which does not glare at night.
	 */
	private static final int IN_SIGHT = 0x40;
	private static final List<Pos> BLOCK = List.of(new Pos(0, 0, 0));

	private List<Corner> behind = List.of();
	private List<Corner> inSight = List.of();
	/** Where the block of the goal begins, or null. */
	private Vec3 goal;

	/**
	 * What to draw from now on.
	 *
	 * @param way  or null
	 * @param feet where the player is
	 * @param eyes from where they see it
	 */
	void show(Way way, Vec3 feet, Vec3 eyes) {
		List<Trail.Slice> trail = way == null ? List.of() : Trail.of(way, Quads.vector(feet), Quads.vector(eyes));
		behind = line(trail, BEHIND);
		inSight = line(trail, IN_SIGHT);
		goal = way == null ? null : new Vec3(way.goal().x() - 0.5, way.goal().y(), way.goal().z() - 0.5);
	}

	void draw(LevelSubmitContext context) {
		Quads.fillThroughWalls(context, behind);
		Quads.fill(context, inSight);
		if (goal != null) Quads.frames(context, BLOCK, Sides.SEEN, goal, COLOR);
	}

	private static List<Corner> line(List<Trail.Slice> slices, int opaque) {
		List<Corner> corners = new ArrayList<>();
		for (int i = 1; i < slices.size(); i++) {
			Trail.Slice from = slices.get(i - 1);
			Trail.Slice to = slices.get(i);
			corners.add(corner(from, 1, opaque));
			corners.add(corner(to, 1, opaque));
			corners.add(corner(to, -1, opaque));
			corners.add(corner(from, -1, opaque));
		}
		return corners;
	}

	/** @param side 1 or -1 */
	private static Corner corner(Trail.Slice slice, int side, int opaque) {
		Vector middle = slice.middle();
		return new Corner(new Vec3(middle.x() + side * slice.side().x(), middle.y() + side * slice.side().y(), middle.z() + side * slice.side().z()),
			ARGB.color((int) Math.round(opaque * slice.strength()), ARGB.srgbLerp((float) slice.sprint(), COLOR, SPRINTED)));
	}
}
