package wayfarer.core.result;

/**
 * Error codes returned to the AI. {@link #hint()} is the usual next step; a tool may give a more specific one.
 */
public enum ErrorCode {
	INVALID_ARGUMENT(null),
	/** The player is not in a world, e.g. on the title screen. */
	NOT_IN_WORLD("ask the user to open a world, then call get_status"),
	/** The player paused the AI. */
	PAUSED("call get_status until it no longer says paused=true, then go on"),
	/** An action such as goto was called while the player is dead, or the player died meanwhile, or respawn did not bring them back. */
	DEAD("call respawn"),
	/** goto or enter_portal found no walking route, make_path no way for a road, or sail none over the water. */
	NO_PATH("call get_surroundings to look around, then pick another target"),
	/**
	 * goto, make_path, enter_portal or sail stopped before the target: a step or the whole walk took too long, or something disturbed the walk, the
	 * digging, the placing or the boat.
	 */
	STUCK("call it again with the same target; when that fails too, pick another target"),
	/** The player must not or cannot do that; the reason names the rule. */
	NOT_ALLOWED("pick another block"),
	/** The player cannot see or reach the block, the place or the animal, neither from here nor from where the tool may walk to, or what it needs is not there. */
	CANNOT_REACH("go closer with goto, then call it again"),
	/** break_block stopped before the block was gone for good. */
	NOT_BROKEN("call break_block again; when that fails too, pick another block"),
	/**
	 * mine could not mine a single block, or there was no room for one, or something ended it before it was done; the reason says how many are
	 * mined.
	 */
	NOT_MINED("call mine again; when that fails too, pick another block"),
	/**
	 * The player does not carry or wear what the tool was asked for, or a chest or a trader does not have it, or not enough of it; the reason says
	 * what there is.
	 */
	NO_ITEM("use one of the blocks you carry; when none of them fits, get some first"),
	/** place_block stopped before the block was there for good. */
	NOT_PLACED("call place_block again; when that fails too, pick another place"),
	/** build could not place a single block, or something ended it before it was done; the reason says how many it has placed. */
	NOT_BUILT("call build again with the same arguments; when that fails too, place the next block with place_block"),
	/**
	 * level_ground could not dig or place a single block, or something ended it before it was done; the reason says how many it has dug and placed.
	 */
	NOT_LEVELED("call level_ground again with the same arguments; when that fails too, dig the next block with break_block or fill the next hole with place_block"),
	/**
	 * farm could not harvest, till or plant a single block, or something ended it before it was done, or there is no field in the area; the reason says how
	 * many it has harvested, planted and tilled.
	 */
	NOT_FARMED("call farm again with the same arguments; when that fails too, harvest the next crop with break_block or plant the next one with place_block"),
	/** tear_down could not take a single block away, or something ended it before it was done; the reason says how many it has broken. */
	NOT_TORN_DOWN("call tear_down again with the same arguments; when that fails too, take the next block away with break_block"),
	/**
	 * The recipe book has no recipe for the item, this kind of furnace does not smelt it, a stonecutter does not make it out of that block, or an
	 * ingredient does not change those bottles.
	 */
	NO_RECIPE("get what it is made of, which unlocks most recipes; some unlock with something else, for example torch with a stone_pickaxe, boats when you are in"
		+ " water, cauldron with a water_bucket, rail with a minecart, and chest with something in 10 of your slots"),
	/** craft stopped before everything was made; the reason says how much is. */
	NOT_CRAFTED("call craft again for the rest"),
	/** smelt stopped before the server confirmed what it did with the furnace. */
	NOT_SMELTED("call smelt again without an item to see what is in the furnace"),
	/** brew stopped before the server confirmed what it did with the brewing stand, or there was no room for what comes out of it. */
	NOT_BREWED("call brew with only the position to see what is in the brewing_stand"),
	/** chest stopped before it was open, or before the server confirmed what was moved. */
	NOT_MOVED("call chest with only the position to see what is in it"),
	/**
	 * enchant stopped before the server had told what the table offers, or had confirmed that the item is enchanted; the reason says when it may
	 * be. Or there was no room any more for the item.
	 */
	NOT_ENCHANTED("call enchant without option to see what the table offers"),
	/**
	 * anvil, grindstone or smith stopped before the server had told what comes out, or had confirmed that it is done; the reason says when it
	 * may be. Or there was no room any more for everything.
	 */
	NOT_CHANGED("call it again without apply to see what would come out"),
	/**
	 * cut_stone stopped before the server had confirmed that everything is cut; the reason says how much is, or when it may be. Or there was no
	 * room any more for everything.
	 */
	NOT_CUT("call get_status to see what you carry"),
	/**
	 * trade stopped before the server had told what is offered, or had confirmed all trades; the reason says how many are done, or may be. Or there
	 * was no room any more for everything.
	 */
	NOT_TRADED("call trade without item to see what is offered"),
	/** equip stopped before the server confirmed that the player wears something, or no longer does. */
	NOT_EQUIPPED("call get_status to see what you wear; when it is not there, call equip again"),
	/** drop stopped before the server confirmed that the items are thrown away. */
	NOT_DROPPED("call get_status to see what you carry; when it is still there, call drop again"),
	/** use stopped before the server confirmed that something has changed. */
	NOT_USED("call use again; when that fails too, pick another place"),
	/** switch_block stopped before the server confirmed the state that the block was to get. */
	NOT_SWITCHED("call switch_block again and give state, so that it stays when it has changed already"),
	/** A mob attacks the player, or has attacked them since the AI looked last, so that they fight, or have fought, by themselves. */
	ATTACKED("call get_status until it no longer says fighting=true or escaping=true, then call get_surroundings and go on"),
	/** The player is in lava, or has been since the AI looked last, so that they get out, or have got out, by themselves. */
	IN_LAVA("call get_status until it says that you are out, then call get_surroundings and go on"),
	/** attack stopped before a mob was dead. */
	NOT_KILLED("call get_surroundings to see what is around you"),
	/** shoot stopped before an arrow had hit. */
	NOT_HIT("call shoot again; when that fails too, shoot from another place"),
	/** eat stopped before the server confirmed that something was eaten or drunk. */
	NOT_EATEN("call eat again"),
	/** sleep stopped before the player had slept through the night, or before the server answered. */
	NOT_SLEPT("call sleep again; when that fails too, go on without sleeping"),
	/** fish stopped before it had caught as many as it was asked for; the reason says what it has caught. */
	NOT_CAUGHT("call fish again; when that fails too, fish from another place on the shore"),
	/** barter stopped before piglins had taken as many ingots as it was asked for; the reason says how many, and what they threw. */
	NOT_BARTERED("call barter again; when that fails too, go to another piglin"),
	/**
	 * pen_animal stopped before the animal was in the pen and the gate was closed; the reason says where the animal is, whether it is still on the lead, and
	 * how the gate is.
	 */
	NOT_PENNED("call pen_animal again with the same arguments: it goes on from there"),
	/** order_pet stopped before the server showed that the pet sits, or stands. */
	NOT_ORDERED("call order_pet again; when that fails too, leave the pet as it is"),
	/**
	 * The file with the notes of the world, the one with its unfinished building, or a design of the user cannot be read or is damaged; the reason says
	 * which. Or read_text stopped before the server had told what is in the book on a lectern.
	 */
	NOT_READ("call it again; when that fails too, go on without it"),
	/** write_note or write_design could not write or delete the file; what was there before is still there. */
	NOT_SAVED("call write_note again; when that fails too, go on without the note"),
	/** write_text stopped before the server had confirmed the text; the reason says when it may be there. */
	NOT_WRITTEN("call read_text to see what is there now"),
	/** say has sent the message, but the server has not shown it in the chat. */
	NOT_SAID("tell the user that the other players may not have read it, and go on"),
	/**
	 * Something has happened to another player that the AI decides about first: long work was not begun for that reason, or the call was sent before the AI knew of
	 * it. The reason says what has happened.
	 */
	INTERRUPTED("decide what to do about that, then call again what you still need"),
	/** An action such as goto was called while another one was still running. */
	BUSY("call it again when the other call has answered"),
	/** The game did not answer in time. */
	TIMEOUT("call it again"),
	/** A bug in the mod, not a mistake by the AI. */
	INTERNAL("get there in another way, such as with another tool");

	private final String hint;

	ErrorCode(String hint) {
		this.hint = hint;
	}

	/** The default next step, or null if there is none. */
	public String hint() {
		return hint;
	}
}
