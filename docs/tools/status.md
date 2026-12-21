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

| Key | Meaning | Where it comes from |
|---|---|---|
| `paused` | `true` while the player has paused the AI; left out otherwise | The pause key (B) |
| `in_world` | Whether the player is in a world; the keys below appear only when it is `true` | Whether the client has a player and a level |
| `dim` | Dimension id, e.g. `minecraft:the_nether` | The client level's dimension |
| `pos` | Block position `x,y,z` of the player's feet | The player's block position |
| `health` | Current health; 20 is full for a normal player. Can have a fraction, e.g. `19.5` | Vanilla `getHealth()` |
| `food` | Food level, 0 to 20 | Vanilla food data |
| `mode` | `survival`, `creative`, `adventure` or `spectator` | The client's game mode |

## Errors

`TIMEOUT` if the game is busy, e.g. loading a world.

## Tests

Game tests (`src/gametest`):

- `StatusGameTest`: on the title screen the reply is exactly `OK in_world=false`. In a new world, after teleporting to a fixed column and landing, the reply is exactly the expected line: overworld, that position, full health and food, and the client's game mode.
- `PauseGameTest`: while paused the reply starts with `OK paused=true in_world=true`; before pausing and after resuming it starts with `OK in_world=true`.
