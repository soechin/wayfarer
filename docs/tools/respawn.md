# respawn

Brings the player back to life after they died, and answers when they can go on.

It takes no arguments.

## Reply

```
OK dim=minecraft:overworld pos=8,70,-3 died_dim=minecraft:the_nether died_pos=120,45,-60 died_of=mob killer=piglin hint="call get_status to see what you still have; the rest of what you carried lies at died_pos= in the dimension died_dim=, and disappears after 5 minutes, which pass only while a player is near: go there with goto, first through a portal with enter_portal when you are in another dimension"
```

| Key | Meaning |
|---|---|
| `dim` | The dimension the player is in now |
| `pos` | Block position `x,y,z` of the player's feet now |
| `died_dim` | The dimension the player died in |
| `died_pos` | Where they died |
| `died_of` | [What killed them](#what-killed-the-player) |
| `killer` | The kind of mob that did it, or that they were fighting when something else did, such as lava. `player` for another player, and `self` when they did it themselves, as with their own TNT. Missing when nobody was involved, as with a falling anvil or an arrow from a dispenser |
| `hint` | What has become of [what the player carried](#what-the-player-carried): where it lies, or that it is gone after `lava` and `out_of_world` |

## How it respawns

### When to call it

The AI learns that the player is dead from:

- `ERR DEAD`, from every tool that does something in the world
- `health=0` in [get_status](get_status.md)

### Where the player comes back

The server decides, as in vanilla:

- at the bed that the player last used, with [sleep](sleep.md) or by themselves, or at the respawn anchor
- at the spawn point of the world, when there is none, when it is blocked, or when the anchor has no charge left

### What the player carried

- It fell where the player died, at `died_pos` in the dimension `died_dim`, together with some of the experience. When `dim` is another one, the way back leads through a portal, with [enter_portal](enter_portal.md).
- It disappears after 5 minutes. The time stands still while nobody is near.
- With the game rule `keep_inventory` the player still has it.

### What killed the player

`died_of` tells whether going back makes sense. It is the key of the message on the death screen in a short form, so there can be others than these:

| `died_of` | What happened |
|---|---|
| `mob`, `arrow`, `explosion` | Hit by a mob, shot, or blown up, as by a creeper. The `killer` may still be there |
| `lava` | In lava, which also burns what falls into it, except for things of netherite |
| `in_fire`, `on_fire` | In a fire, or burning after it. A fire also burns what falls into it |
| `fall`, `fly_into_wall` | A fall, from whatever; or against a wall with an elytra |
| `drown`, `in_wall`, `starve`, `freeze` | No air under water, inside a block, no food, in powder snow |
| `out_of_world` | Fell out of the world, and what they carried with them |
| `bad_respawn_point` | Used a bed in the nether or the end, or a respawn anchor elsewhere, which explodes |
| `generic_kill` | The command `kill` |

It is missing when the server does not tell:

- The game rule `show_death_messages` is off. Then `killer` is missing, too.
- The player left the world while dead and came back.

### Coming back without this tool

The player can come back before the AI calls it: they click on Respawn themselves, or the game rule `immediate_respawn` is on, and then there is no death screen. The tool answers `NOT_ALLOWED`, and the next success of any tool ends with an [event](README.md#events), which is also how [get_status](get_status.md) tells of the death before the player is back:

```
OK in_world=true dim=minecraft:overworld pos=8,70,-3 health=20 ...
events
- died of=mob killer=piglin dim=minecraft:the_nether pos=120,45,-60 hint="when health=0, call respawn first; call get_status to see what you still have; the rest of what you carried lies at pos= in the dimension dim=, and disappears after 5 minutes, which pass only while a player is near: go there with goto, first through a portal with enter_portal when you are in another dimension"
```

- `of` and `killer` are what `died_of` and `killer` are in the reply, and `dim` and `pos` are where the player died. The `hint` is the same, too, but begins with `respawn`, because the player can still be dead.
- It is told once, and only for the last death. Once the reply of `respawn` has told of a death, there is no event for it.
- With `immediate_respawn`, a running action still ends with `ERR DEAD` as a rule. When the player is back within the same tick, it ends with its own error for a player who respawned.

### What it waits for

The tool does the same as the Respawn button of the death screen. Then it waits until:

1. the server has brought the player back, for at most 5 seconds
2. the world around them has loaded. After 30 seconds vanilla lets the player in anyway

So a `goto` can follow at once.

### The death screen

- The button of the death screen waits for a second, so that nobody clicks on it by accident. The tool does not.
- When the player is back, the game takes the mouse, as in vanilla. When another window is in front, it does not.
- **B** pauses the AI there and in the loading screen that follows, so that the player can stop it. To resume, the player respawns first and then presses B again.

## Limits

- **In a hardcore world** it does nothing. There the game only lets the player look around as a spectator, and that is up to them.
- **Paused right after the call**, once the server has been asked: the player still comes back to life.

## Errors

- `NOT_IN_WORLD`: the player is outside a world, or left the world while respawning.
- `NOT_ALLOWED`
  - The player is not dead. They may have [come back without this tool](#coming-back-without-this-tool).
  - The world is a hardcore world.
- `DEAD`
  - The server did not answer for 5 seconds.
  - The player came back, but died again before the world had loaded.
  - The AI cancelled the call. It does not see this reply.
- `BUSY`: another action is already running.
- `PAUSED`: the player paused the AI, before or while respawning.
- `TIMEOUT`
  - The player is alive, but the world around them did not load.
  - It did not end in the time it can take. It is cancelled.

## Tests

### RespawnGameTest

Every reply is exactly as expected.

- On the title screen it gives `NOT_IN_WORLD`.
- When the player is alive it gives `NOT_ALLOWED`.
- After dying in the nether, `get_status` says `health=0`, and the player comes back at their spawn point in the overworld. No screen is open, and a `goto` right after it arrives.
- After dying in lava, by a husk that has a name, by themselves, and under a falling anvil, the reply says so, with the kind of the husk and not its name. The anvil is no `killer`. Without death messages it says neither `died_of` nor `killer`.
- `get_status` tells of the death while the player is dead, but only once, and after they respawned by themselves. When `respawn` tells of it, there is no event, neither in that reply nor in the next `get_status`.
- In a world that respawns at once, `respawn` gives `NOT_ALLOWED`, the next `get_status` tells of the death, and the one after it does not.
- Pressing B in the death screen gives `PAUSED`, also when it is pressed again, and the player stays dead. After the player clicked on Respawn, B resumes.
- When the server does not answer it gives `DEAD`.
- In a hardcore world it gives `NOT_ALLOWED`, and the player stays dead.

### Not checked in the game

- A world that does not load, and dying again while it loads. When it ends is a rule of its own in `RespawnProgressTest`.
- Pausing a respawn that is under way. `PlayerControlGameTest` checks it for every action that outlasts death.
- Other causes than these. Except for the anvil, which really falls, the test uses the command `damage`, which makes the same message as the real thing. How the words are made is checked by `DeathCauseTest`.
