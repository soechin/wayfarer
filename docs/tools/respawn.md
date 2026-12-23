# respawn

Brings the player back to life after they died, and answers when they can go on.

It takes no arguments.

## Reply

```
OK dim=minecraft:overworld pos=8,70,-3 died_dim=minecraft:the_nether died_pos=120,45,-60
```

| Key | Meaning |
|---|---|
| `dim` | The dimension the player is in now |
| `pos` | Block position `x,y,z` of the player's feet now |
| `died_dim` | The dimension the player died in |
| `died_pos` | Where they died |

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

- It fell where the player died, at `died_pos`, together with some of the experience.
- It disappears after 5 minutes. The time stands still while nobody is near.
- With the game rule `keep_inventory` the player still has it.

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
  - The player is not dead. They may have respawned by themselves.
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
- Pressing B in the death screen gives `PAUSED`, also when it is pressed again, and the player stays dead. After the player clicked on Respawn, B resumes.
- When the server does not answer it gives `DEAD`.
- In a hardcore world it gives `NOT_ALLOWED`, and the player stays dead.

### Not checked in the game

- A world that does not load, and dying again while it loads. When it ends is a rule of its own in `RespawnProgressTest`.
- Pausing a respawn that is under way. `PlayerControlGameTest` checks it for every action that outlasts death.
