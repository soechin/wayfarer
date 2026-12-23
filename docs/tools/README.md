# Tools

The AI plays through these MCP tools. Each page gives what the tool is for, a sample reply, and its errors.

| Tool | What it tells the AI |
|---|---|
| [status](status.md) | Whether it is paused or in a world; position, health, food, game mode |
| [surroundings](surroundings.md) | Position, the block underfoot, weather, nearby mobs, and nearby blocks worth knowing about |
| [goto](goto.md) | Walks to a block position; answers when it arrives, gets stuck or is paused |
| [break_block](break_block.md) | Breaks one block within reach, whatever it is; answers when it is gone, may not be broken or cannot be broken |

## Replies

A reply is plain text. Success starts with `OK`, followed by `key=value` pairs; values with spaces or special characters are quoted. Some replies add more lines.

An error is one line:

```
ERR CODE | reason | hint=next step
```

| Code | Meaning | Hint |
|---|---|---|
| `NOT_IN_WORLD` | The player is not in a world, e.g. on the title screen | wait for the player to open a world |
| `PAUSED` | The player paused the AI | wait, and call status to see when you are resumed |
| `DEAD` | goto or break_block was called while the player is dead, or the player died meanwhile | ask the player to respawn, then call status to see where you are |
| `NO_PATH` | goto found no walking route | pick another target, or call surroundings to look around |
| `STUCK` | goto stopped before the target: a step took too long, or something disturbed the walk | call goto again, or pick another target |
| `NOT_ALLOWED` | The block must stay; the reason names the rule | pick another block |
| `CANNOT_REACH` | break_block found no block there, or the player cannot see or reach it from here | go closer with goto |
| `NOT_BROKEN` | break_block stopped before the block was gone for good | call break_block again, or pick another block |
| `BUSY` | goto or break_block was called while one of them was still running | wait for the current action to finish |
| `TIMEOUT` | The game did not answer in time | try again |
| `INVALID_ARGUMENT` | Bad argument | — |
| `INTERNAL` | A bug in the mod, not a mistake by the AI | try another approach |

## Pause

The player presses **B** (rebindable under Controls > Wayfarer) to pause or resume the AI. While paused, every tool except `status` answers `ERR PAUSED` and does nothing, and a running `goto` or `break_block` stops where it is. The HUD line in the top-left corner shows `AI: paused (B to resume)`.

## Mouse

The player presses **Left Alt** (rebindable in the same place) to let go of the mouse and use other windows while the AI plays on, and again to take it back. A click into the game takes it back too; in vanilla that click also counts as an attack.

## Cancelling

When the AI cancels a call (MCP `notifications/cancelled`), a running `goto` or `break_block` stops where it is, before it does anything in the next tick. One that is still waiting for the game does not start at all. The other tools answer at once, so there is nothing to stop.

The same happens when the AI ends its session or connects again: whatever it was still doing in the old session is over. An AI that just disappears is noticed when it connects again; until then a `goto` walks on to its target and a `break_block` finishes its block.

## Tests of shared rules

- `PauseGameTest`: pressing B pauses and pressing it again resumes, checked through `status` and `surroundings`. The HUD itself is not checked by a test.
- `PlayerControlGameTest`: an action with a bug ends, its caller gets the exception, the keyboard input is back and the next action can start; the game goes on. An action that is cancelled before its start, or before its first tick, does nothing, and the next one can start without waiting for a tick.
- `MouseKeyGameTest`: pressing Left Alt lets go of the mouse without opening a screen or pausing the game, and pressing it again takes the mouse back.
- `GotoGameTest`: pressing B during a walk stops it with `ERR PAUSED` and gives the keyboard back; so does cancelling the call. After connecting again during a walk, a new `goto` works at once.
