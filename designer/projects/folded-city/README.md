# The Folded City

[繁體中文](README.zh-TW.md)

Four trams stand on the plain. Five more cling to a street high above them. The road turns through 90° over a bend of radius 80, flanked by two rows of tilted arches. Two clocks stopped at the same instant. Their tips at (92,138,143) and (92,141,140) nearly touch. Survivors laid new floors through the sideways towers, linking them with switchbacks, bridges and two small settlements.

## Site and construction

Choose a level 241 × 241 site with clear air above it. Local X, Y and Z run from 0 to 240, 222 and 240 respectively. The origin is the northwest floor block, one above the supporting ground. With the top block at Y=319 in the Overworld, the highest possible origin is Y=97. Allow extra room to work.

For ground at Y=63 use **(-120,64,-240)** for every file. The south entrance floor is at world (0,64,0) and the highest block is at Y=286. Other coordinates below are local. Add the origin to each position to get world coordinates. Heights refer to floors.

Use `read_design` on `folded-city`. Begin with `build_design` and these arguments.

```json
{"design":"folded-city/01-meridian.txt","part":1,"x":-120,"y":64,"z":-240}
```

Follow numeric filename order and start each file with part 1. On a reply with `left`, follow the hint, restock or move as needed and retry that part. Record the origin, file and completed part after each call. Use the translated section bounds to approach distant work sites in stages.

| Files | Work |
|---|---|
| 01–04 | Street grid, wall, spillway, canal crossings and tilted arches |
| 05–22 | Sun Clock, low city, station, tree-lined streets and trams |
| 23–31 | Long ascent, first gallery, five fallen towers, market and switchbacks |
| 32–48 | Next three galleries and their towers, including the Moon Clock and the lookout |
| 49–54 | Three checkpoint frames and controls in pairs. Add water after these |

In `designer/reports/folded-city/build-order.json`, `number` is global. Use `file` and `build` as the tool's design and part. See `materials.csv` for item counts. Each door or bed takes one placement. Bring extra helper blocks and water buckets.

## Walk and operate

Go north from (120,0,240) through the station to (127,0,144). Nine flights lead to (127,90,29). Walk west on the gallery at Z=27 and turn south at X=120 for the market and floor 16 of the Sun Clock. Return to X=126 and go north for the switchbacks. Galleries are at 90, 130, 170 and 200. At 130 go west to X=92 and south inside the Moon Clock. Leave through the east opening at (103,130,65) to reach (100,130,143) beside the needles. Return to the switchbacks and climb to the headwaters at 220. Use the stairs for travel. The curved roads show the original street grid.

Each checkpoint has an iron door with a stone pressure plate on each side, and a separately switched lamp. Step on either plate, pass through the open door and leave the opposite plate to let it close. Face north on the south side and use the lever on the right, or call `switch_block` with its world position and state `on` or `off`. The left sea lantern stays lit.

| Site | Lower door | Plate Z | Lever | Lamp |
|---|---|---|---|---|
| Station | 120,1,213 | 212 and 214 | 123,2,214 | 123,2,213 |
| Moon Clock | 92,131,40 | 39 and 41 | 95,132,41 | 95,132,40 |
| Cloud Bank | 207,171,40 | 39 and 41 | 210,172,41 | 210,172,40 |

Build the frame and lamp, then the plates and lever, then the door. The lamp's south face is the lever's only possible support. All redstone parts are included. If an importer skips neighbour updates, try the switch and plates, check the support blocks and reinstall the controls if necessary.

## Finishing by hand

After all 54 files, place 25 rows of nine water sources each at X=144..152, Y=1 and Z=219 down to 75 in steps of six. Release the falls with one final row at (144..152,220,3). With the sample origin the channel is at X=24..32, Y=65, Z=-21 down to -165. The lip is at (24..32,284,-237). The report lists all ranges under `manual`. The dry design shows dark prismarine and glass. Water flow, freezing and the contents of storage blocks depend on the player and world. Clocks and trams are static.

## Source and checks

From the repository root run `python3 -B designer/designer.py generate folded-city`, then `draw folded-city` with the same prefix. Run `./gradlew build` before `validate folded-city --wayfarer`. The six sheets show the city, clocks, street plan, elevated galleries, settlements and controls.

- `model.py` holds site dimensions and materials. `fold.py` samples the quarter circle and tilted arches. `streets.py` supplies the station, landscaping and traffic.
- `towers.py` lists both skylines and transforms each shell before furnishing it in world coordinates. `transit.py` lays out the routes and circuits. `haven.py` links the clocks. `__init__.py` gives the order.
- `labels.py` reads the localized names, file comments and drawing labels from the [Traditional Chinese edition](README.zh-TW.md). `atlas.py` draws the actual construction files.
- Designer checks section attachment, overlaps, headroom, stair direction, walkability to markers, specified roof coverage, material assets and Java parsing. The tests also check the channel and the three copies of the circuit, and repeat the walkability check with the planned stream blocked off. `./gradlew gameTests -Ptests=BuildDesign` exercises one translated checkpoint in an isolated world. Full construction, real walking across the whole site and water flow still need in-game verification.
