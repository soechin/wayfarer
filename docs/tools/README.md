# Tools

The AI plays through these MCP tools. Each page gives what the tool is for, a sample reply, and its errors.

| Tool | What it tells the AI |
|---|---|
| [status](status.md) | Whether it is paused or in a world; position, health, food, game mode |
| [surroundings](surroundings.md) | Position, the block underfoot, weather, nearby mobs |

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
| `TIMEOUT` | The game did not answer in time | try again |
| `INVALID_ARGUMENT` | Unknown tool or bad argument | — |
| `INTERNAL` | A bug in the mod, not a mistake by the AI | try another approach |

## Pause

The player presses **B** (rebindable under Controls > Wayfarer) to pause or resume the AI. While paused, every tool except `status` answers `ERR PAUSED` and does nothing. The HUD line in the top-left corner shows `AI: paused (B to resume)`.

## Tests of shared rules

- `ControlTest` (unit): before pausing every tool is allowed; while paused only `status` is, and others get the `PAUSED` error; resuming allows everything again; the last tool is the last one allowed to run.
- `ToolRegistryTest` (unit): a paused call never runs the tool; an unknown tool is `INVALID_ARGUMENT` even while paused; exceptions become `TIMEOUT` or `INTERNAL`.
- `HudLineTest` (unit): the HUD text for off, ready, the last tool, and paused with the key name.
- `PauseGameTest` (game): pressing B pauses and pressing it again resumes, checked through `status` and `surroundings`. The HUD itself is not checked by a test.
