# look

What is around the player, in a few short lines.

## Reply

```
OK under=stone light=15 open_sky=true
world time=day weather=clear
mobs r=16
- hostile species=husk pos=8,251,-5 dir=w dist=4
- passive species=pig pos=15,251,-5 dir=e dist=3
```

First line:

| Key | Meaning |
|---|---|
| `under` | The block the player stands on |
| `light` | Light level at the player's feet, 0 to 15 |
| `open_sky` | Whether nothing blocks the sky above the player |

`world` line, in the overworld only: `time` is `day` or `night`; `weather` is `clear`, `rain` or `thunder`.

`mobs` line: mobs within `r` blocks (16), not counting players. `none=true` if there are none. Then one line per species, hostile first, then by distance:

| Key | Meaning |
|---|---|
| first word | `hostile` (monsters) or `passive` (everything else) |
| `species` | Entity id |
| `n` | How many; omitted when there is one |
| `pos` | Block position of the nearest one |
| `dir` | Compass point from the player to it: `n`, `ne`, `e`, `se`, `s`, `sw`, `w`, `nw` |
| `dist` | Distance in blocks, rounded |

At most 8 species are listed; a last line `more species=N` counts the rest.

## Errors

`NOT_IN_WORLD` outside a world, `PAUSED` while paused, `TIMEOUT` if the game is busy.
