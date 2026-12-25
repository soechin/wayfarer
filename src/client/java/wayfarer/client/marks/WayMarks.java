package wayfarer.client.marks;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.marks.Quads.Corner;
import wayfarer.core.marks.Opening;
import wayfarer.core.marks.Trail;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Shows where the player is walking: a line on the floor along the next steps, and a glowing line around the block of the goal. */
final class WayMarks {
	/** Design choice: a pale mint, which neither grass, stone, sand nor snow has. RGB. */
	private static final int COLOR = 0xA0FFE4;
	/** Design choice: how opaque the line is where it is strongest, so that it does not glare at night. Of 255. */
	private static final int OPAQUE = 0xA0;
	private static final Collection<Opening.Face> BLOCK = new Opening(List.of(new Pos(0, 0, 0)), _ -> false).faces();

	private List<Corner> line = List.of();
	private List<Corner> goal = List.of();

	/**
	 * What to draw from now on.
	 *
	 * @param way  or null
	 * @param feet where the player is
	 */
	void show(Way way, Vec3 feet) {
		line = way == null ? List.of() : line(Trail.of(way, feet.x, feet.y, feet.z));
		goal = way == null ? List.of() : Quads.of(BLOCK, new Vec3(way.goal().x() - 0.5, way.goal().y(), way.goal().z() - 0.5), ARGB.opaque(COLOR));
	}

	void draw(LevelSubmitContext context) {
		Quads.fill(context, line);
		Quads.glow(context, goal);
	}

	private static List<Corner> line(List<Trail.Slice> slices) {
		List<Corner> corners = new ArrayList<>();
		for (int i = 1; i < slices.size(); i++) {
			Trail.Slice from = slices.get(i - 1);
			Trail.Slice to = slices.get(i);
			corners.add(corner(from, 1));
			corners.add(corner(to, 1));
			corners.add(corner(to, -1));
			corners.add(corner(from, -1));
		}
		return corners;
	}

	/** @param side 1 or -1 */
	private static Corner corner(Trail.Slice slice, int side) {
		return new Corner(new Vec3(slice.x() + side * slice.sideX(), slice.y(), slice.z() + side * slice.sideZ()),
			ARGB.color((int) Math.round(OPAQUE * slice.strength()), COLOR));
	}
}
