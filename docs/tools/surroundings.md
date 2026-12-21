# surroundings

What is around the player, in a few short lines.

## Reply

```
OK pos=12,251,-5 under=stone weather=clear
mobs r=16
- pig pos=15,251,-5 dir=e dist=3
- husk pos=8,251,-5 dir=w dist=4
```

## First line

| Key | Meaning | Where it comes from |
|---|---|---|
| `pos` | Block position `x,y,z` of the player's feet, as in `status` | The player's position, rounded down |
| `under` | Block id (without `minecraft:`) of the block below the player's feet | The block one below the player's block position. Standing on the edge of a block over a drop can give `air` |
| `weather` | `clear`, `rain` or `thunder` | Vanilla `isThundering()` and `isRaining()` as the client sees them. Only in the overworld; left out elsewhere |

## Mobs

The `mobs` line gives the radius `r` (16 blocks). It ends with `none=true` when no mob is in range.

Counted: every living entity that is alive, is not a player, and is at most 16 blocks away in a straight line from the player's feet, including up and down. Only entities the client knows about are seen; at 16 blocks that is all of them.

Then one line per species:

| Part | Meaning |
|---|---|
| first word | Entity id without `minecraft:`, e.g. `pig` |
| `n` | How many of that species; left out when there is one |
| `pos` | Block position of the nearest one |
| `dir` | Compass point from the player to the nearest one: `n`, `ne`, `e`, `se`, `s`, `sw`, `w`, `nw`. North is -z and east is +x; each point covers 45 degrees. `here` if it is straight above or below |
| `dist` | Straight-line distance to the nearest one in blocks, rounded |

Species are ordered by the distance of their nearest member, nearest first; equal distances go by id. At most 8 species are listed; a last line `more species=N` counts the rest.

## Errors

`NOT_IN_WORLD` outside a world, `PAUSED` while paused, `TIMEOUT` if the game is busy.

## Tests

Unit tests (`src/test`):

- `CompassTest`: the eight points with north as -z, picking the nearest point between two, and `here` with no horizontal distance.
- `CoordsTest`: positions round down to the block, also below zero.
- `MobListTest`: no mobs gives no lines; one line per species with the count and the nearest one; nearer species first; equal distance ordered by id; species past 8 counted in `more`.

Game tests (`src/gametest`):

- `SurroundingsGameTest`: on the title screen the reply is exactly the `NOT_IN_WORLD` error. In a fixed scene (stone platform at y=250, noon, clear weather, a pig 3 blocks east and a husk 4 blocks west, both without AI) the whole reply is exactly as expected.
- `PauseGameTest`: while paused the reply starts with `ERR PAUSED`; after resuming it starts with `OK pos=`.
