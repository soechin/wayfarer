# find_blocks

Where the nearest blocks of the kinds are that the AI names, up to 64 blocks away. [get_surroundings](get_surroundings.md#blocks) lists only blocks worth knowing about, and only within 16 blocks.

## Arguments

| Name | Meaning |
|---|---|
| `blocks` | Ids of 1 to 8 kinds of blocks, separated by commas: `obsidian,lava`. `minecraft:` in front may be left out |

- It takes the ids of blocks, not of items: `wheat`, not `wheat_seeds`.
- An ore has an id of its own in deepslate, so a search for diamonds takes `diamond_ore,deepslate_diamond_ore`.
- A kind that is named twice counts once.

## Reply

```
OK pos=66,-45,-15 r=64
- lava n=12 pos=60,-54,-20 dir=nw dist=12 others=60,-54,-21;59,-54,-20;60,-55,-20;59,-54,-21;60,-55,-21
- obsidian n=3 pos=76,-55,20 dir=s dist=38 others=77,-55,20;76,-55,21
not_found blocks=spawner
```

| Part | Meaning |
|---|---|
| `pos` | Block position of the player's feet, from which everything is measured |
| `r` | How far it has looked, in blocks |
| `partly_loaded` | `true` when the game has not loaded all of that area, so there can be more, with a `hint` to look again; left out otherwise |
| a line with `-` | One for each kind that it found, nearest first, with the same parts as in [get_surroundings](get_surroundings.md#lines) |
| `not_found` | The kinds of which it found none, in the order in which they were named; left out when there is something of each |

## What it finds

- Blocks hidden behind others are found as well, such as ore inside the rock. How to get there is up to [goto](goto.md) or [make_path](make_path.md); [mine](mine.md) goes to ore and trees by itself.
- The distance is from the block of the player's feet to the block, at most 64 in a straight line, including up and down. So every one of them is near enough for one `goto`.
- Each block counts: a bed and a large chest are two.
- Of water and lava only sources count. What flows does not fill a bucket or become obsidian. Water inside other blocks, such as kelp or a waterlogged slab, is not found.
- Only blocks that the server has sent are known. With a view distance of 3 chunks or more that is the whole area. With 2, the least there can be, or right after going to another place, it is a part of it, and `partly_loaded` says so.

### How long it takes

The search goes over many blocks, so it is done in parts of about 5 ms, almost always one in a frame, and the game does not stutter.

- Parts of the world without any of the kinds cost next to nothing. Diamond ore takes 1 to 4 ms in all (measured on an Apple M6).
- The most there can be is 8 kinds of rock underground, about a million blocks: 12 to 14 ms, and the first time after the start of the game up to 43 ms (measured as well).
- What changes in the world meanwhile can be told as it was before.

## Errors

- `INVALID_ARGUMENT`
  - `blocks` is missing or not a text, or has no id in it.
  - There are more than 8 kinds.
  - There is no block with one of the ids; the reason names all of them. Nothing is searched then, so that a wrong id is not taken for a block that is not there.
  - One of them is air.
- `NOT_IN_WORLD`: outside a world.
- `PAUSED`: while paused.
- `TIMEOUT`: the game is busy.

## Tests

### FindBlocksGameTest

- On the title screen the reply is exactly the `NOT_IN_WORLD` error.
- At y=250, where there are no other blocks, the whole reply is exactly as expected:
  - Listed: the source of water that flows toward the player, although the flowing water is nearer; two blocks of clay, one of them exactly 64 blocks away; nether bricks enclosed in andesite 64 blocks below; a block of another mod that is called `stone` too.
  - Not found: lava, and a spawner that is 65 blocks away in a straight line and 46 along each axis.
- All 70 blocks of a floor that lies in four chunks are counted, and the one below the feet is the nearest.
- `INVALID_ARGUMENT`: two ids that are no blocks, and air.
- Without the chunk of the farther clay, the reply has `partly_loaded=true` and only the other clay.
- With time for only one chunk in each frame, the replies with and without that chunk stay the same. Otherwise the search is over within one frame here.
- A part of the search that has no time left stops after one chunk.

### Not checked in the game

- More than 8 kinds, and no id at all. Unit tests check them.
