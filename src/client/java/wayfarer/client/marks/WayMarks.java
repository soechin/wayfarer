package wayfarer.client.marks;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.marks.Quads.Corner;
import wayfarer.core.marks.Opening;
import wayfarer.core.marks.Trail.Vector;
import wayfarer.core.marks.Trail;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Shows where the player is walking: a line on the floor along the rest of the way, and a glowing line around the block of the goal. */
final class WayMarks {
	/** Design choice: a pale mint, which neither grass, stone, sand nor snow has. RGB. */
	private static final int COLOR = 0xA0FFE4;
	/** Design choice: how opaque the line is where it is strongest and behind blocks. Of 255. */
	private static final int BEHIND = 0x90;
	/**
	 * Design choice: what is added where nothing is before it, so that the player can tell which part is behind a hill. Derived: together they
	 * cover 1 - (1 - 0x90 / 255) * (1 - 0x50 / 255) = 70% of the floor, which does not glare at night.
	 */
	private static final int IN_SIGHT = 0x50;
	private static final Collection<Opening.Face> BLOCK = new Opening(List.of(new Pos(0, 0, 0))).faces();

	private List<Corner> behind = List.of();
	private List<Corner> inSight = List.of();
	private List<Corner> goal = List.of();

	/**
	 * What to draw from now on.
	 *
	 * @param way  or null
	 * @param feet where the player is
	 * @param eyes from where they see it
	 */
	void show(Way way, Vec3 feet, Vec3 eyes) {
		List<Trail.Slice> trail = way == null ? List.of() : Trail.of(way, vector(feet), vector(eyes));
		behind = line(trail, BEHIND);
		inSight = line(trail, IN_SIGHT);
		goal = way == null ? List.of() : Quads.of(BLOCK, new Vec3(way.goal().x() - 0.5, way.goal().y(), way.goal().z() - 0.5), ARGB.opaque(COLOR));
	}

	void draw(LevelSubmitContext context) {
		Quads.fillThroughWalls(context, behind);
		Quads.fill(context, inSight);
		Quads.glow(context, goal);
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
			ARGB.color((int) Math.round(opaque * slice.strength()), COLOR));
	}

	private static Vector vector(Vec3 place) {
		return new Vector(place.x, place.y, place.z);
	}
}
