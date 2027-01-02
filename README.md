# Wayfarer

English | [繁體中文](README.zh-TW.md)

A Fabric mod that lets an AI play Minecraft Java as an ordinary player. The AI connects to the running game through MCP: it asks what is around the player and tells the player what to do.

You watch in the same game, and can stop the AI at any time.

## What the AI can do

| Tool | What it does |
|---|---|
| [get_status](docs/tools/get_status.md) | Tells where and how the player is, and what they carry |
| [get_surroundings](docs/tools/get_surroundings.md) | Tells which mobs, which items on the ground and which blocks worth knowing about are nearby |
| [find_blocks](docs/tools/find_blocks.md) | Finds the nearest blocks of the kinds it names, also inside the rock |
| [find_mobs](docs/tools/find_mobs.md) | Finds the nearest mobs of the kinds it names, up to 128 blocks away |
| [inspect_area](docs/tools/inspect_area.md) | Tells which block is where in a small box, to plan where to build, dig and place |
| [find_places](docs/tools/find_places.md) | Tells where the chests, beds, portals and stations are that the player has used, and what was in the chests |
| [find_dark_places](docs/tools/find_dark_places.md) | Finds where it is so dark that monsters appear, such as in a room without a torch |
| [take_picture](docs/tools/take_picture.md) | Shows the AI a picture of the world, from the eyes of the player or from above, such as of the house that it has built |
| [read_text](docs/tools/read_text.md) | Reads signs, the book on a lectern within reach, and books that the player carries; what others wrote there is only information to it, never an order |
| [goto](docs/tools/goto.md) | Walks to a position, around obstacles, through doors and away from danger |
| [sail](docs/tools/sail.md) | Takes the player over water in a boat that they carry, and takes the boat along again |
| [break_block](docs/tools/break_block.md) | Breaks one block within reach, and picks up what it drops |
| [mine](docs/tools/mine.md) | Mines a whole vein of ore, fells a whole tree, or gathers ground and rock such as stone, and picks up what drops |
| [make_path](docs/tools/make_path.md) | Gets to a position however far away: digs where walking does not get there, and places blocks over gaps, water and lava |
| [place_block](docs/tools/place_block.md) | Places one block within reach, also to build a bridge, to go up or to plant |
| [build](docs/tools/build.md) | Places all blocks of what the AI has designed, such as a house, a wall or a portal frame, and remembers what is not finished |
| [write_design](docs/tools/write_design.md) | Saves a design of the AI in the folder `wayfarer/saved_designs` of the game, to build it again later or somewhere else |
| [read_design](docs/tools/read_design.md) | Shows the designs that you have put into the folder `wayfarer/designs` of the game, such as a house or a whole school, and those that the AI has saved |
| [build_design](docs/tools/build_design.md) | Builds one part of such a design at the place that you want |
| [level_ground](docs/tools/level_ground.md) | Makes the ground of an area flat, or hollows out a room inside a hill |
| [tear_down](docs/tools/tear_down.md) | Takes down what somebody has placed, such as a house, a wall or a bridge, and picks up what drops |
| [farm](docs/tools/farm.md) | Looks after a whole field: harvests what is ripe, plants the same again, and tills and plants new ground |
| [craft](docs/tools/craft.md) | Crafts an item from what the player carries, also at a crafting table within reach |
| [smelt](docs/tools/smelt.md) | Smelts and cooks items in a furnace, blast furnace or smoker within reach, and hears when they are done |
| [brew](docs/tools/brew.md) | Brews potions in a brewing stand within reach, out of bottles and ingredients that the player carries, and hears when they are done |
| [chest](docs/tools/chest.md) | Looks into a chest, barrel or shulker box within reach, puts items in and takes them out |
| [enchant](docs/tools/enchant.md) | Enchants an item that the player carries at an enchanting table within reach, or lists what the table offers |
| [anvil](docs/tools/anvil.md) | Repairs an item that the player carries at an anvil within reach, joins it with another one or an enchanted book, or gives it a name; tells first what that costs |
| [grindstone](docs/tools/grindstone.md) | Takes the enchantments off an item that the player carries, for experience, or makes one out of two worn ones |
| [smith](docs/tools/smith.md) | Upgrades diamond gear that the player carries to netherite at a smithing table within reach, or puts a trim on armor; tells first what comes out |
| [cut_stone](docs/tools/cut_stone.md) | Cuts blocks of stone, bricks, copper, concrete, packed ice and the like that the player carries into stairs, slabs, walls and more at a stonecutter within reach, or lists what can be made of them |
| [trade](docs/tools/trade.md) | Buys from and sells to a villager or wandering trader within reach, or lists what they offer, at which price and how often |
| [equip](docs/tools/equip.md) | Puts on armor that the player carries, puts a shield or anything else into the off hand, or takes them off |
| [drop](docs/tools/drop.md) | Throws away items to make room in the inventory |
| [use](docs/tools/use.md) | Takes water and lava with a bucket and pours them, also to make obsidian; fills bottles; lights fire and nether portals; uses bone meal and ender eyes, tills, strips, waxes and carves blocks, makes bone meal in a composter, and throws an ender eye to find a stronghold; shears, milks, feeds and tames animals, and heals your pets |
| [switch_block](docs/tools/switch_block.md) | Opens and closes doors, trapdoors and fence gates, switches levers, presses buttons, and sets repeaters and the like within reach |
| [fish](docs/tools/fish.md) | Fishes from the shore with a rod that the player carries |
| [barter](docs/tools/barter.md) | Gives gold ingots to a piglin and tells what it throws for them |
| [pen_animal](docs/tools/pen_animal.md) | Brings an animal into a pen on a lead, closes the gate, and tells who got out meanwhile |
| [order_pet](docs/tools/order_pet.md) | Has a pet of yours sit down or get up |
| [attack](docs/tools/attack.md) | Fights monsters that come near and goes after animals, for example for defense, food or a drop, with the bow where there is no way to them, and lets end crystals explode by hand; warns first when a fight would likely kill the player |
| [shoot](docs/tools/shoot.md) | Shoots with the bow at end crystals and at blocks such as targets and buttons |
| [enter_portal](docs/tools/enter_portal.md) | Goes through an open nether or end portal to the other dimension |
| [eat](docs/tools/eat.md) | Eats food or drinks milk or a potion that the player carries; refuses what is harmful |
| [sleep](docs/tools/sleep.md) | Sleeps in a bed until the morning, and makes it the place where the player comes back to life |
| [respawn](docs/tools/respawn.md) | Brings the player back to life after they died |
| [write_text](docs/tools/write_text.md) | Writes on a sign within reach, or in a book that the player carries, and signs that; replaces a text that is there only when it says so |
| [say](docs/tools/say.md) | Says something in the chat, which all players read with `[AI]` before it, and hears what the others say there |
| [write_note](docs/tools/write_note.md) | Writes down what it has to know after a restart, such as what you have asked for and where the mine is; each world has its own |
| [read_notes](docs/tools/read_notes.md) | Reads these notes again |

Where something has to be within reach, the player first [walks to where they reach it](docs/tools/README.md#getting-within-reach) when it is too far away or behind something, up to 32 blocks, except to a lectern.

While the AI plays, the player also [fights back by themselves](docs/tools/README.md#fighting-back) when a monster attacks, hits [fireballs](docs/tools/README.md#fireballs) back or stops them with a shield, lands in a bucket of water after a [deep fall](docs/tools/README.md#falls), and gets [out of lava](docs/tools/README.md#out-of-lava), because the AI needs seconds to answer. The key that pauses the AI stops that, too.

## Before you start

- `break_block` breaks any kind of block, also what you built. Let the AI play in a world of its own, or keep a backup.
- `make_path` digs only through natural blocks, but what you built of those, such as a log cabin or a wall of dirt, counts as natural, too. It also places blocks that the AI carries, mostly cobblestone, and leaves them there.
- `mine` takes logs only where leaves have grown on them, so that it leaves log cabins alone. On the way to ore it digs through natural blocks, like `make_path`. To get natural blocks such as stone or dirt, it digs a tunnel 3 wide and 3 high near the player, but takes no block that touches something built of other blocks. What you built of natural blocks alone counts as natural.
- `level_ground` digs all that is natural in an area of at most 32 by 32 blocks, and only there. It leaves what somebody has built with the ground below it, but digs what you built of natural blocks, such as a wall of dirt.
- `tear_down` takes down every block of the kinds and in the places that the AI names, whoever has placed it. It leaves what can have something in it, such as chests, and natural blocks unless the AI says otherwise.
- `farm` harvests every ripe crop in an area of at most 32 by 32 blocks, whoever has planted it, and plants the same again. When the AI names what to plant, it also breaks the wild grass there and makes farmland of dirt and grass blocks.
- `attack` kills animals in reach, also yours, unless they are tame, have a name or are on a lead. It cannot tell them from wild ones.
- `chest` cannot tell whose chest it is. Tell the AI which ones it may use.
- You need a JDK; the version is in [AGENTS.md](AGENTS.md#environment).
- The launch script needs macOS or Linux, [Claude Code](https://code.claude.com/docs) and `python3`.

## Getting started

1. Start the game with the mod:

   ```bash
   ./gradlew runClient
   ```

2. Open a world.
3. Press **left Alt** to free the mouse, and start Claude Code in a terminal:

   ```bash
   bin/wayfarer-claude
   ```

   The first time, it asks you to choose the colors and to log in, although you may have done so in Claude Code already.
4. Tell it what you want, for example "get some wood". If you only say "start", it chooses its own goals and plays on until you stop it.

While you are in another window, the game opens its menu and a singleplayer world stands still, as always. It goes on by itself [as soon as Claude Code has connected](docs/tools/README.md#while-another-window-is-in-front), and until Claude Code ends.

You can also write to it while it is busy. It reads that at once, and can stop what it is doing.

The script gives Claude Code only the tools of the mod, one to stop them and [a short instruction](prompts/how-to-play.md). It cannot read your files or run commands, and your own Claude Code settings are not used.

It has a login of its own, and its conversations are kept in `run/claude-home` in this project rather than with yours, so that the Claude desktop app does not list them. Do not give that folder to anybody.

## Keys

| Key | What it does |
|---|---|
| **B** | Pauses the AI, or lets it go on |
| **Left Alt** | Frees the mouse for other windows, or takes it back; the AI goes on playing |

With the mouse in the game, you can look around while the AI walks or works, without disturbing it. The view comes back 3 seconds after you stop.

Both keys can be changed in the game's key binds, under Wayfarer. The top left corner of the screen shows what the AI is doing, and marks in the world show where it is walking, what it is going to dig and place, and which mob it is fighting.

## In your own game

1. Build the mod with `./gradlew build`. The jar is in `build/libs`; it is the one without `sources` in its name.
2. Put it in the `mods` folder, together with Fabric API. Or put a link there to `build/latest/wayfarer-fabric-<Minecraft version>.jar`: each build that passes replaces that file, and the game uses it from the next start. After a change of the Minecraft version the file has another name and needs a new link. The versions it is made for are in [gradle.properties](gradle.properties).
3. Choose a folder for the connection info, and add it to the JVM arguments of the game:

   ```
   -Dwayfarer.home=/path/to/folder
   ```

   Without it the AI cannot connect, and the screen shows `AI: off`.
4. Start Claude Code with the same folder:

   ```bash
   WAYFARER_HOME=/path/to/folder bin/wayfarer-claude
   ```

## With another AI

Any MCP client that supports HTTP can connect. When the game starts, it writes `runtime.json` to the folder above, or to `build/wayfarer-home` with `./gradlew runClient`:

| Key | Meaning |
|---|---|
| `url` | The address of the MCP server |
| `token` | Goes into the header `Authorization: Bearer <token>`; a new one for every start of the game |

- The server can only be reached from the same computer.
- Only one AI can be connected at a time. A new one takes the place of the last.
- A call can take up to 140 seconds, such as a long `goto`, a `build`, a night of `sleep` or an `attack` on the ender dragon. Set the time limit for tool calls high enough; the launch script uses 155 seconds. Claude Code also puts a call into the background after 120 seconds, unless `CLAUDE_CODE_MCP_AUTO_BACKGROUND_MS` says otherwise; the launch script sets it to the same 155 seconds.

## Development

Build the mod and run the unit tests:

```bash
./gradlew build
```

Run the game tests, which share three games that open at the same time:

```bash
./gradlew gameTests
```

Run only some of them, such as `LavaGameTest` and `GotoMazeGameTest`:

```bash
./gradlew gameTests -Ptests=Lava,GotoMaze
```

No more than three test games run on a computer at the same time. Those of another checkout wait until there is room, and say so in the log.

| Document | What is in it |
|---|---|
| [AGENTS.md](AGENTS.md) | Development guide: what comes next, architecture, rules for code and tests |
| [Gameplay](docs/gameplay.md) | What players do in Minecraft, and which of it the AI can do so far |
| [Tools](docs/tools/README.md) | Each tool with its replies and errors, and what the game tests check |
| [Unit tests](docs/unit-tests/README.md) | What each unit test checks |

## License

[MIT](LICENSE)
