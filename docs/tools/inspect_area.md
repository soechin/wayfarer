# inspect_area

Which block is where in a small box, so that the AI can plan where to build, dig and place. [get_surroundings](get_surroundings.md#blocks) lists only blocks worth knowing about, and [find_blocks](find_blocks.md) only the kinds that the AI names.

## Arguments

| Name | Meaning |
|---|---|
| `x1`, `y1`, `z1` | One corner of the box |
| `x2`, `y2`, `z2` | The opposite corner |

- Both corners belong to the box. In each direction either of them can be the lower one.
- The player's feet are at the `y` of `pos` in `get_status`, and the block they stand on is one below, or at that `y` if it is a partial one such as a slab or farmland. So from farmland, the crops of the field are at `y` + 1.
- The box has at most 1000 blocks, such as 10 by 10 by 10 or 25 by 2 by 20.
- It can be anywhere, but what is far away from the player is not loaded.

## Reply

```
OK from=10,63,-5 to=14,65,-2 air=33
- grass_block n=14 at=10..14,63,-5;13..14,63,-4..-2;10..12,63,-2
- farmland[moisture=7] n=5 at=10..12,63,-4;11..12,63,-3
- water at=10,63,-3
- wheat[age=7] n=4 at=10..11,64,-4;11..12,64,-3
- wheat[age=3] at=12,64,-4
- oak_door[facing=east] at=14,64,-3
- oak_door[facing=east,half=upper] at=14,65,-3
```

| Part | Meaning |
|---|---|
| `from`, `to` | The lowest and the highest corner of the box |
| `air` | How many of its places are air. That is every place that no line has |
| a line with `-` | One for each kind of block, in the order in which they are met from the bottom up |
| `n` | How many blocks of that kind there are; left out when there is one |
| `at` | Where they are, separated by `;` |
| `not_loaded` | A line with the places that the game does not know, with `n` and `at` as well; left out when there are none |
| `outside_world` | The same for places where no block can be, such as above the build height |

### Positions

- Equal neighbors are joined into boxes: `10..12,63,-4` is a row of three blocks, and `13..14,63,-4..-2` a field of two by three.
- No place is told twice.
- Each block counts by itself: a door is two, with a line for each half.

### Block states

In brackets is what differs from the default state of the block, the one that the command `setblock` places when nothing is said about it. Most defaults are what one would expect:

| Left out | Meaning |
|---|---|
| `facing` | A door, chest, bed, furnace or stairs faces north |
| `half`, `type` | The lower half of a door, stairs that are not upside down, a slab at the bottom |
| `axis` | A log stands upright |
| `open`, `lit`, `powered` | Closed, not lit, without power. Only campfires and redstone torches are lit by default |
| `waterlogged` | Without water in it. Only coral, sea pickles and conduits have some by default |
| `age` | A crop that was just planted |
| `level` | A source of water or lava. With `level=1` to `7` it flows, and from `8` on it falls |

Never told is `distance`, by which the game decides whether leaves decay and whether scaffolding falls. It would split the leaves of one tree into up to 7 lines.

### What it tells

- Blocks hidden behind others are told as well, such as ore inside the rock.
- All kinds of air are the same, also those of caves.
- Not told: what is in a chest, what is written on a sign, which [read_text](read_text.md) tells, and mobs or items in the box.

## Why at most 1000 blocks

A long reply costs the AI time and room to think. Claude Code even puts one with more than 50,000 characters or 25,000 tokens [into a file](https://code.claude.com/docs/en/mcp), which the AI cannot read here.

With 1000 blocks (measured at 7,660 places, in random terrain and around villages, strongholds and other structures):

| Replies | Characters |
|---|---|
| Half of them | at most 2,000 |
| 99 of 100 | at most 7,000 |
| The longest | 9,000 |

- When no two neighbors are equal, as in a checkerboard of two kinds, it gets 18,000 characters long. By a rough estimate, that is 11,000 tokens.
- Only a place with hundreds of different blocks could get above 50,000.

Reading takes about half a millisecond, and in 99 of 100 cases at most 1 (measured on an Apple M6).

## Errors

- `INVALID_ARGUMENT`
  - A coordinate is missing or not a whole number.
  - The box has more than 1000 blocks; the reason says how long its sides are, and the limit.
- `NOT_IN_WORLD`: outside a world.
- `PAUSED`: while paused.
- `TIMEOUT`: the game is busy.

A box that is not loaded at all is no error. Then everything is in the line `not_loaded`.

## Tests

### InspectAreaGameTest

- On the title screen the reply is exactly the `NOT_IN_WORLD` error.
- With the higher corner given first, the whole reply about a small floor at y=250 is exactly as expected:
  - The floor of stone with two holes for farmland, one wet and one dry, is joined into four boxes.
  - Ripe wheat and wheat that was just planted have a line each, and so do the halves of an open door, and a source of water and what flows from it.
  - Two blocks of leaves with a different `distance` are one box.
  - A block of another mod that is called `stone` too keeps the name of its mod.
  - The air of caves counts as air.
- At the top of the world, the places above it are in the line `outside_world`.
- A box of 10 by 11 by 10 is refused.
- Without the chunk to the west, its places are in the line `not_loaded`, and the block beside it is told.

### Not checked in the game

- Boxes far outside the world, and how long the reply gets. Unit tests check them.
