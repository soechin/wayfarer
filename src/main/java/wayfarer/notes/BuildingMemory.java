package wayfarer.notes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import wayfarer.core.building.Blueprint;
import wayfarer.core.building.Kept;
import wayfarer.core.building.Remembered;
import wayfarer.core.building.Unfinished;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.io.IOException;
import java.util.Map;

/**
 * The one unfinished building that is remembered in a world, also after a restart. Every call reads the file, as in {@link Notebook}. It waits for the
 * disk, so it is not for the client thread: the client thread says where the file is and what a call has done, and the thread of the call comes here
 * before and after.
 */
public final class BuildingMemory {
	private static final Logger LOG = LoggerFactory.getLogger("wayfarer");
	/** Writing depends on what was read just before, and the AI can send two calls at once. */
	private static final Object ONE_AT_A_TIME = new Object();

	private final BuildingFile file;

	/** @param world null on a server that the game knows nothing of, where nothing is remembered */
	public BuildingMemory(WorldFolder world) {
		file = world == null ? null : new BuildingFile(world);
	}

	/** What there is to go on with. */
	public Remembered recall() {
		if (file == null) return Remembered.NOTHING;
		synchronized (ONE_AT_A_TIME) {
			try {
				return Remembered.of(file.read());
			} catch (WorldFile.Damaged e) {
				return Remembered.unreadable("the file with the unfinished building is damaged: " + e.getMessage(), "tell the user, who can repair " + file.where()
					+ "; to go on without it, call build with only forget=true, which keeps a copy of it, and then with blocks");
			} catch (IOException e) {
				return unreadable(e);
			}
		}
	}

	/**
	 * Whether a building will be remembered when a call of {@code build} ends before it is finished, unless something goes wrong with the file.
	 *
	 * @param dimension the id of the one in which it is
	 */
	public boolean takes(String dimension, Blueprint design) {
		return file != null && new Unfinished(dimension, design, Map.of(), Map.of()).notInsteadOf(recall().building()) == null;
	}

	/**
	 * Takes note of how a call of {@code build} has ended: remembers what is not finished, unless it is somewhere else than the building before, and
	 * forgets what is.
	 *
	 * @param now   the building as it is now
	 * @param reply what the AI is told of the call
	 * @return the same with what there is to say about that
	 */
	public ToolResult ended(Unfinished now, ToolResult reply) {
		if (file == null) {
			return now.isFinished() ? reply : new Kept("the game does not say which server this is, so it could not be found again", null, null).addTo(reply);
		}
		synchronized (ONE_AT_A_TIME) {
			if (!now.isFinished()) return keep(now).addTo(reply);
			finish(now);
			return reply;
		}
	}

	/**
	 * Takes note of how the building that is remembered is now. It can have been finished by something else than {@code build}, such as {@code place_block},
	 * and would keep any other from being remembered.
	 *
	 * @param now null when nobody knows
	 */
	public void recounted(Unfinished now) {
		if (now == null || !now.isFinished()) return;
		synchronized (ONE_AT_A_TIME) {
			finish(now);
		}
	}

	/** Forgets the building when it is the one that is remembered, or that one with some changes. Another one stays, and so does a file that nobody can read. */
	private void finish(Unfinished now) {
		try {
			Unfinished before = file.read();
			if (before != null && before.isCoveredBy(now)) file.delete();
		} catch (WorldFile.Damaged | IOException e) {
			LOG.warn("Could not forget the building that is finished", e);
		}
	}

	private Kept keep(Unfinished now) {
		try {
			Before before = before();
			Unfinished other = before.building();
			String why = now.notInsteadOf(other);
			if (why != null) return new Kept(why, null, null);
			file.save(now);
			return new Kept(null, before.damaged(), other == null || other.isCoveredBy(now) ? null : other.forgottenLine());
		} catch (IOException e) {
			LOG.warn("Could not write the unfinished building", e);
			return new Kept("the file for it cannot be written (" + e.getClass().getSimpleName() + ")", null, null);
		}
	}

	/** Forgets the building, whatever it is, and answers what it was. */
	public ToolResult forget() {
		if (file == null) return Remembered.NOTHING.refusal();
		synchronized (ONE_AT_A_TIME) {
			try {
				Before before = before();
				if (before.building() == null && before.damaged() == null) return Remembered.NOTHING.refusal();
				file.delete();
				return before.damaged() == null ? before.building().forgotten() : ToolResult.ok(Kv.of("OK").put("forgotten", true).put("damaged", before.damaged()));
			} catch (IOException e) {
				return unreadable(e).refusal();
			}
		}
	}

	/** @param damaged the name under which a damaged file was kept, or null */
	private record Before(Unfinished building, String damaged) {
	}

	/** What the file has before it is replaced or removed. */
	private Before before() throws IOException {
		try {
			return new Before(file.read(), null);
		} catch (WorldFile.Damaged _) {
			return new Before(null, file.keepDamaged());
		}
	}

	private static Remembered unreadable(IOException why) {
		LOG.warn("Could not read the unfinished building", why);
		return Remembered.unreadable("the file with the unfinished building cannot be read or removed (" + why.getClass().getSimpleName() + ")",
			"call build with blocks, which say what goes where");
	}
}
