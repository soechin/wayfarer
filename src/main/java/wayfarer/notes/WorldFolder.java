package wayfarer.notes;

import java.nio.file.Path;

/**
 * Where the files are that the mod keeps for one world.
 *
 * @param place     a folder that is there
 * @param folder    where the files are from there; made when there is something to write
 * @param placeName what {@code place} is called for the user, who may have to repair a file
 */
public record WorldFolder(Path place, String folder, String placeName) {
	/**
	 * For a world on this computer. The files are in its save folder, so that they are copied, backed up and deleted together with it.
	 *
	 * @param save the save folder of the world
	 */
	public static WorldFolder ofSave(Path save) {
		return new WorldFolder(save, "wayfarer", "the save folder of this world");
	}

	/**
	 * For a world on a server. The files are on this computer, too, and nobody else there can read them.
	 *
	 * @param game the folder of the game, which has the saves in it as well
	 * @param key  tells the world from others, see {@link wayfarer.core.notes.ServerKey}
	 */
	public static WorldFolder ofServer(Path game, String key) {
		return new WorldFolder(game, "wayfarer/notes/" + key, "the folder of the game");
	}

	/** Where a file is, in words for the user. */
	String where(String name) {
		return folder + "/" + name + " in " + placeName;
	}
}
