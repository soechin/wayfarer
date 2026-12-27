package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.building.Building;
import wayfarer.core.building.Blueprint;
import wayfarer.core.designs.DesignReply;
import wayfarer.core.designs.Designs;
import wayfarer.core.designs.Unreadable;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;
import wayfarer.notes.DesignFolder;

import java.util.concurrent.CompletionStage;

/** {@code read_design} and {@code build_design}: what the user has put into the folder for designs, to look at and to build. */
public final class DesignTools {
	private DesignTools() {
	}

	/** @param building the one that {@code build} has, too, because each of them goes on with what the other one has begun */
	public static void register(ToolRegistry registry, Building building, DesignFolder folder) {
		registerReading(registry, folder);
		registerBuilding(registry, building, folder);
	}

	private static void registerReading(ToolRegistry registry, DesignFolder folder) {
		JsonObject props = new JsonObject();
		props.add("design", Args.textSchema("name of a file or a folder, exactly as design= in the reply has it, such as school or school/library.txt; leave it out to see "
			+ "all designs"));
		props.add("part", Args.integerSchema("which part of the file to see block by block, from 1 on; leave it out to see which parts there are"));
		registry.register("read_design",
			"Shows the designs that the user has put into the folder " + Designs.FOLDER + ", such as a house or a whole school. build_design builds them. When the user "
				+ "wants something built that you have no design of, call read_design to see whether they have put one there. Without arguments it lists all: a file "
				+ "is one design, and a folder is one design in several files, such as one for each house of a village. With design= the name of a folder, it lists the "
				+ "files in it. With design= the name of a file, it lists its parts, which build_design builds one by one. With part= as well, it gives every block "
				+ "of that part, in the form that build takes: there you see where the walls, windows, doors and furniture go. In a reply parts= is how many parts "
				+ "there are, blocks= how many blocks, at= the box that they take up, kinds= the blocks of which there are the most, with their number, and "
				+ "more_kinds= how many kinds there are besides. about= is what the file says of itself. All positions are those in the file: build_design adds "
				+ "its x, y and z to them. unreadable= says what is wrong with a file: tell the user, who can change it. cut=true means that there is more than "
				+ "the reply has.",
			ToolRegistry.Hints.READ, Args.schema(props, "design", "part"), args -> folder.read(Args.optionalText(args, "design"), Args.optionalInteger(args, "part")));
	}

	private static void registerBuilding(ToolRegistry registry, Building building, DesignFolder folder) {
		JsonObject props = new JsonObject();
		props.add("design", Args.textSchema("name of the file, exactly as design= in the reply of read_design has it, such as school/library.txt"));
		props.add("part", Args.integerSchema("which part of the file to build, from 1 on; leave it out for a file with one part"));
		props.add("x", Args.integerSchema("x in the world where the point 0,0,0 of the file comes; east is +x. It is added to each x in the file. So when read_design says "
			+ "at=235..265,0..12,19..41 and the lowest corner in the northwest is to be at 100,64,200, give x=-135, y=64 and z=181"));
		props.add("y", Args.integerSchema("y in the world where the point 0,0,0 of the file comes, added to each y in the file"));
		props.add("z", Args.integerSchema("z in the world where the point 0,0,0 of the file comes, added to each z in the file; south is +z"));
		props.add("only_count", Args.flagSchema("true to place nothing and only be told how many blocks the part takes"));
		registry.register("build_design",
			"Builds one part of a design that the user has put into the folder " + Designs.FOLDER + ". Call read_design first: it gives the names of the designs, their "
				+ "parts, and the box that each takes up. You give the name, the part and the place, and the blocks come from the file. The files of one folder "
				+ "belong together: with the same x, y and z for all of them, each comes to its place beside the others. Write these three numbers down with "
				+ "write_note, together with the name and with what is finished, so that you can go on after a restart. Build the parts of a file in their order, "
				+ "because the later ones stand on the earlier ones. It builds in the same way as build does, and build says how that is: which blocks to carry, "
				+ "what it digs and what not, and what built=, already_there=, left=, stopped=, hint= and the other keys of the reply mean. A call takes about 2 "
				+ "minutes at most. While left= is there, call it again with the same arguments: blocks that are there already count as done. A part that is not "
				+ "finished is remembered as the unfinished building, and build without arguments goes on with it, too. The positions in the reply are those in "
				+ "the world. The line design at the end says which part of which file this was, and when it is finished, its hint= names the next part.",
			ToolRegistry.Hints.PLACE, Args.schema(props, "part", "only_count"), (args, cancelled) -> {
				String name = Args.text(args, "design");
				DesignFolder.Found found = folder.find(name, Args.optionalInteger(args, "part"));
				int x = Args.integer(args, "x");
				int y = Args.integer(args, "y");
				int z = Args.integer(args, "z");
				boolean onlyCount = Args.flag(args, "only_count");
				return found.refusal() != null ? found.refusal() : build(building, name, found, x, y, z, onlyCount, cancelled);
			});
	}

	private static ToolResult build(Building building, String name, DesignFolder.Found found, int x, int y, int z, boolean onlyCount, CompletionStage<Void> cancelled)
			throws Exception {
		DesignReply reply = new DesignReply(name, found.part(), found.parts());
		Blueprint design;
		try {
			design = found.part().design().moved(x, y, z);
		} catch (Unreadable e) {
			return e.error(name);
		}
		if (design == null) return reply.tooFar();
		return BuildingSite.alone("building", () -> {
			BuildTool.Ended ended = BuildTool.begin(building, design, onlyCount, cancelled);
			return reply.told(ended.reply(), ended.finished());
		});
	}
}
