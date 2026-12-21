# status

Whether the AI is paused, whether the player is in a world, and if so where and how the player is. Works while paused.

## Reply

On the title screen:

```
OK in_world=false
```

In a world:

```
OK in_world=true dim=minecraft:overworld pos=12,64,-5 health=20 food=20 mode=survival
```

While paused, `paused=true` comes first:

```
OK paused=true in_world=true dim=minecraft:overworld pos=12,64,-5 health=20 food=20 mode=survival
```

| Key | Meaning |
|---|---|
| `paused` | Present only while paused |
| `in_world` | Whether the player is in a world; the other keys appear only when it is `true` |
| `dim` | Dimension id |
| `pos` | Block position `x,y,z` of the player's feet |
| `health` | Health points; 20 is full |
| `food` | Food level; 20 is full |
| `mode` | `survival`, `creative`, `adventure` or `spectator` |

## Errors

`TIMEOUT` if the game is busy, e.g. loading a world.
