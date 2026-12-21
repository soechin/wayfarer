# look

What is around the player, in a few short lines.

## Reply

```
OK under=stone weather=clear
mobs r=16
- pig pos=15,251,-5 dir=e dist=3
- husk pos=8,251,-5 dir=w dist=4
```

First line: `under` is the block the player stands on; `weather` is `clear`, `rain` or `thunder`, in the overworld only.

`mobs` line: mobs within `r` blocks (16), not counting players. `none=true` if there are none. Then one line per species, nearest first:

| Key | Meaning |
|---|---|
| first word | Entity id, e.g. `pig` |
| `n` | How many; omitted when there is one |
| `pos` | Block position of the nearest one |
| `dir` | Compass point from the player to it: `n`, `ne`, `e`, `se`, `s`, `sw`, `w`, `nw` |
| `dist` | Distance in blocks, rounded |

At most 8 species are listed; a last line `more species=N` counts the rest.

## Left out on purpose

These were considered and left out until a tool needs them and they can be reported reliably.

| Left out | Why |
|---|---|
| Facing | Directions to mobs are absolute compass points, and actions will take coordinates, so the AI has no use for it |
| Light level | Mixes block light and sky light; read as "can monsters spawn here" it would mislead, and vanilla's spawn rule is different |
| Open sky / outdoors | No use yet, and "nothing above you" does not tell indoors from underground |
| Day or night | Vanilla's `isBrightOutside()` turns false in a daytime thunderstorm, so it would say night |
| Hostile or passive | Vanilla's `MONSTER` category includes mobs that only attack when provoked, such as endermen; the entity id is given instead |

## Errors

`NOT_IN_WORLD` outside a world, `PAUSED` while paused, `TIMEOUT` if the game is busy.
