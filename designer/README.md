# Wayfarer Designer

[繁體中文](README.zh-TW.md)

Run from the repository root with Python 3.10 or later. Designer uses the standard library. It writes files locally and never starts the game.

```sh
python3 designer/designer.py list
python3 designer/designer.py generate sakuragi-academy
python3 designer/designer.py validate --all
python3 designer/designer.py draw sakuragi-academy
python3 designer/designer.py world sakuragi-academy
```

[The Folded City](projects/folded-city/README.md) covers 241 × 241 blocks and rises 223 blocks. Use `folded-city` with the same commands. The project guide includes the walking route, three automatic doors, switched signals and the water rows to place at the end.

[The smelting line](projects/smelting-line/README.md) is a small works for a player in survival: `smelting-line` sorts what one pours in, smelts it and makes stone bricks at the push of a button.

[The hopper works](projects/hopper-works/README.md) hangs several lines together: `hopper-works` grows bamboo, makes fuel, planks and chests out of it, smelts the raw iron that one brings, and puts hoppers together. The machines that both use are in `components/machines.py`.

`generate`, `validate`, `draw` and `world` accept a project name or `--all`. After running `./gradlew build`, add `--wayfarer` to `validate` to check the client assets and call the Java blueprint parser at two origins.

| Directory under `designer/` | Contents |
|---|---|
| `projects/<name>/` | Editable source, materials, descriptions and optional drawing layouts |
| `designs/<name>/` | Numbered UTF-8 text files for `read_design` and `build_design` |
| `drawings/<name>/` | SVG sheets generated from the construction files |
| `reports/<name>/` | Global section numbers in `build-order.json`, item counts in `materials.csv` and the save from `world` in `<name>.zip` |

Keep the source in Git. Designer generates the last three directories locally. To use the files in a game, point its `wayfarer/designs` symbolic link directly at `designer/designs` in this checkout, or copy the generated project folders into the game's `wayfarer/designs` directory. Wayfarer skips symbolic links inside that directory.

Generation validates a temporary copy before replacing changed files for the selected project. Edit descriptions in the source. Regeneration replaces edits made directly to generated text. For Sakuragi Academy the [Traditional Chinese table](projects/sakuragi-academy/README.zh-TW.md) contains the original descriptions, the shared coordinate note and drawing labels.

## A finished world

`world` writes `reports/<name>/<name>.zip`, a save of the vanilla game in which the project is already built. It needs the result of `generate`, and the game files that `./gradlew build` leaves in the checkout tell it the version. Unzip it into the `saves` directory of a game of the version in [gradle.properties](../gradle.properties), so that `saves/<name>/level.dat` exists, and open it like any other world. Python writes the files itself. It touches no world in a game directory, and each run replaces only the archive.

The project stands on flat grass at Y=63, with its entrance at X=0, Z=0. The player starts 16 blocks in front of the entrance, or where the `start` of the project says, in creative mode, with commands allowed and the difficulty at peaceful. A project with `survival=True` puts them into survival mode at normal difficulty instead. The water listed under `manual` is in place, containers hold what the project puts into them, and the signs have their texts. They are waxed, so that a click on one does not open it. The Nether and the End are ordinary.

The save leaves the shapes of stairs, fences, walls, panes, bars and redstone wire to the game, which completes them when it loads a chunk for the first time. Redstone wakes a tick later, and hoppers wait a second for it. For the same reason a viewer that reads the files without the game shows them unconnected.

## Construction

Use the file name and local part number from `read_design` and the same world origin for all files of the project. The academy covers 501 × 546 blocks, of which the southern 45 are the road and the shops outside its gate, with its floor one above the supporting ground. With the ground at Y=63, an origin of (-250, 64, -500) puts the gate at (0, 64, 0). The fountain and pool need water after construction. See the `manual` entries in the report.

A design file has no place for the text of a sign, so a comment such as `# sign 247,3,75: 櫻城學園 | 中央圖書館` in front of the blocks of a section says what comes on which sign. A bar separates the lines. Whoever builds from the files writes it on the sign afterwards, an AI with `write_text`. Add the origin to the position. What lies in a container from the beginning stands in a comment, too, such as `# holds 4,7,9: 0 18 cobblestone | 1 1 paper Filter`: the slot, how many of what, and their name if they have one. A slot of a crafter that is to be closed says `closed`. `materials.csv` counts only the blocks. `section` leaves these comments out, so take the texts from the design file.

The academy wall (`36-perimeter.txt`) follows the perimeter clockwise from the south gate. The city stairs (`23-long-ascent.txt`) rise from the foot in four sections reaching heights 30, 50, 70 and 90. If either file is partly built with the previous section order, resume that file at part 1 after regenerating. Matching blocks count as complete.

To obtain plain blocks strings for `build`, use a **global** section number or export to a new directory. The second command also prints the translated water coordinates.

```sh
python3 designer/designer.py section sakuragi-academy 1 --origin -250 64 -500
python3 designer/designer.py section sakuragi-academy --export site --origin -250 64 -500
```

## Adding a theme

Create `designer/projects/pier/__init__.py` with a project object. Designer discovers each package by directory name. Use lowercase letters and digits with hyphens or underscores between words. Each project provides a function that yields fresh parts in construction order.

```python
from components.blocks import Part
from core.project import Project


def parts():
    deck = Part("deck")
    deck.tile(0, 0, 6, 2, "oak_planks")
    deck.marker("landing", 6, 0, 1)
    yield deck


project = Project(parts, width=7, depth=3, entrance=(0, 0, 1),
                  descriptions={"deck": "A pier with a landing at the east end."})
```

Run `generate pier` then `draw pier` with the same command prefix. The default sheets show the top and south views. Projects can provide a `draw` function like the academy's atlas. Use `entrance` and `marker` for static walking checks. `start=(3, 0, 1)` names the floor block on which the player of a saved world starts. Provide a `floor(block, y)` predicate for elevated floors. `deck.sign(6, 2, 1, "south", "Pier", "Landing")` hangs a sign with two lines on the block to the north of it, for a reader in the south. `deck.fill(3, 1, 1, Stack(0, "bread", 5))` puts five loaves into the first slot of the container there. A block can have any states, as in `repeater[facing=west,delay=2]`. Check actual placement in the game.

For a linear structure, assign every block or bed column a sequence number with `part.runs[x, z] = n`. Give a flight, its landing and its supports the same number to keep them together. Designer packs consecutive runs into each section in ascending order up to the span and placement limits. A single run must fit. Set `part.batch` to lower the project's placement limit for that structure. Doors still come last.

## Tests

Run the Python tests with `python3 -B -m unittest discover -s designer/tests -t designer`.

What only the game can tell is checked by the tests in `gametest`. They run Designer with `python3` and open the saves that it writes. They are apart from the game tests of the mod, so run them after a change to Designer or to a project:

```sh
./gradlew runDesignerTests
./gradlew runDesignerTests -Pdesigns=HopperWorks,SmeltingLine
```

| Test | What it checks |
|---|---|
| `FinishedDesign` | Every block of the academy and the text of every sign are as in the design files |
| `SmeltingLine` | The machines of the smelting line work, and what comes out is counted |
| `HopperWorks` | The same for the hopper works |

A new test goes into the list in `gametest/resources/fabric.mod.json`.
