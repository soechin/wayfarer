# get_surroundings

What is around the player, in a few short lines.

## Reply

```
OK pos=12,251,-5 under=stone time=day weather=clear
mobs r=16
- pig n=3 pos=15,251,-5 dir=e dist=3 others=16,251,-7;12,251,1
- husk pos=8,251,-5 dir=w dist=4
blocks r=16
- oak_log n=5 pos=12,251,-11 dir=n dist=6 others=12,252,-11;12,253,-11;12,254,-11;12,255,-11
- crafting_table pos=12,251,11 dir=s dist=16
```

## First line

| Key | Meaning | Where it comes from |
|---|---|---|
| `pos` | Block position `x,y,z` of the player's feet, as in `get_status` | The player's position, rounded down |
| `under` | Block id (without `minecraft:`) of the block that holds the player up | Vanilla `Entity.getOnPos()` |
| `time` | `day`, `dusk`, `night` or `dawn`; see below. Only in the overworld; left out elsewhere | The overworld clock as the client sees it |
| `weather` | `clear`, `rain` or `thunder`. Only in the overworld; left out elsewhere | Vanilla `isThundering()` and `isRaining()` as the client sees them |

Which block `under` is:

- On a slab or another partial block, it is that block, at `pos` itself.
- On the edge of a block over a drop, it is the block beside `pos`.
- When nothing holds the player up, it is the block at the bottom of the feet, such as `air` in a jump or `water`.

### Time of day

Vanilla has no such four parts. Each one begins (`DayTime`) when the game changes what monsters do under the open sky or whether a player can sleep:

| `time` | Ticks of the day | From here on |
|---|---|---|
| `day` | 23460 to 12522 | Zombies, skeletons and the like burn in the sun |
| `dusk` | 12523 to 13178 | It is dark enough to sleep |
| `night` | 13179 to 22821 | Monsters can appear in the open |
| `dawn` | 22822 to 23459 | No more appear in the open, but those that are there do not burn yet |

- The ticks are those of clear weather. In rain it gets dark a little earlier, which `time` does not show.
- `time set night` sets the clock to 13000, which is still `dusk` here.
- How long it lasts until the next part is not told.

## Mobs

The `mobs` line gives the radius `r` (16 blocks). It ends with `none=true` when no mob is in range.

A mob is counted when it is:

- a vanilla `Mob`, so not a player, an armor stand or a mannequin
- alive
- at most 16 blocks away in a straight line from the player's feet, including up and down

Only entities the client knows about are seen; at 16 blocks that is all of them.

Then come the lines, one per species.

## Blocks

The `blocks` line is the same for blocks.

### Which blocks

Only blocks that the AI may want to gather, use or keep away from are listed (`NotableBlocks`):

- logs, crimson and warped stems
- ores, ancient debris
- water, lava, fire
- crafting tables, furnaces, chests, beds
- nether portals, end portals, end gateways

Everything else, such as stone, dirt and leaves, is left out. The AI does not learn of a block that is missing in the table.

### How they are counted

- Blocks hidden behind others are listed as well, such as ore inside the rock; the AI may have to dig to get there.
- The distance is from the block of the player's feet to the block, at most 16 in a straight line, including up and down.
- Each block counts: a bed and a large chest are two, and flowing water counts like still water.

Then come the lines, one per block id, so `coal_ore` and `deepslate_coal_ore` have a line each.

## Lines

| Part | Meaning |
|---|---|
| first word | Entity or block id without `minecraft:`, e.g. `pig` |
| `n` | How many of that kind are in range; left out when there is one |
| `pos` | Block position of the nearest one |
| `dir` | Compass point from the player to the nearest one; see below |
| `dist` | Straight-line distance to the nearest one in blocks, rounded |
| `others` | Block positions of the next nearest ones, at most 5, nearest first, separated by `;`; left out when there is one |

`dir` is one of `n`, `ne`, `e`, `se`, `s`, `sw`, `w`, `nw`:

- North is -z and east is +x.
- Each point covers 45 degrees.
- It is `here` if the nearest one is straight above or below.

Order of the lines:

- Kinds are ordered by the distance of their nearest one, nearest first.
- Equal distances go by id.
- Every kind in range is listed.

## Errors

- `NOT_IN_WORLD`: outside a world.
- `PAUSED`: while paused.
- `TIMEOUT`: the game is busy.

## Tests

### GetSurroundingsGameTest

- On the title screen the reply is exactly the `NOT_IN_WORLD` error.
- Alone on a stone platform at y=250, at noon in clear weather, `time` is `day` and both lists are `none=true`.
- With two pigs 3 and 5 blocks east and a husk 4 blocks west, all without AI, the whole reply is exactly as expected:
  - Left out: an armor stand, the stone, and a chest with a cow above it, 17 blocks away in a straight line and 12 along each axis.
  - Listed: coal ore enclosed in stone, two logs, and a crafting table 16 blocks away.
- On a slab `under` is the slab.
- At the edge of the platform, with the middle of the body over the drop, `under` is `stone`.
- `day`, `dusk`, `night` and `dawn` each begin on the tick when the game starts to do what the table says, and not one tick earlier.
- In rain and in a thunderstorm `weather` is `rain` and `thunder`. In the nether there is neither `time` nor `weather`.

### PauseGameTest

- While paused the reply starts with `ERR PAUSED`.
- After resuming it starts with `OK pos=`.
