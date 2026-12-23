---
name: claude-play
description: Let real Claude Code play a saved Minecraft world with the Wayfarer tools for as long as it takes, stage by stage up to the ender dragon, and find out what stops it. Use when the user asks to let the AI play, to go on with the playthrough, or to try something with a real AI or in the real game. Not for checking the rules of the mod; unit tests and game scenarios do that.
---

# Claude play

Real Claude Code plays the ordinary game in a world that is kept, so a playthrough goes on over many days. It knows only the descriptions of the tools and `prompts/how-to-play.md`, the same as when the user starts it. You sit next to it as the player who tells it what to do, and you find out how far the tools carry it.

The commands below start the game, use local ports and need the user's Claude login, so they do not run inside a sandbox.

## Starting

1. Choose the world: a folder in `run/saves`. If there is none, ask the user to run `./gradlew runClient` and create a survival world, with a name of plain English letters and no spaces, because it is part of the commands below. If there are several, ask which one. Never create, copy or delete a world yourself.
2. Read `run/claude-play/<world>/progress.md` if it exists: it says how far the last session got.
3. If the game is already running (the `pid` in `build/wayfarer-home/runtime.json` is alive), use it. Otherwise make sure that `run/options.txt` says `pauseOnLostFocus:false`, or the world stands still whenever another window is in front, and start the game in the background:

```bash
./gradlew runClient --args="--quickPlaySingleplayer <world>"
```

The world is open when the output says `joined the game`.

## Playing

Write what you want to say to `run/claude-play/<world>/words.txt`, then tell the AI:

```bash
.claude/skills/claude-play/say.py <world> "$(cat run/claude-play/<world>/words.txt)"
```

Run this in the user's Terminal panel (`mcp__terminal__run_in_terminal`) so that they can watch, always in the same tab, and show the panel the first time. The panel takes only plain English letters, hence the file. Where there is no such panel, run it in the background.

The command ends when the AI ends its turn, which can take long. To be told when, wait in the background until the script is gone, then read the newest log:

```bash
while pgrep -f "[s]ay.py <world>" > /dev/null; do sleep 2; done
```

The AI remembers the earlier calls for the same world until the game is started again. Then it begins a new conversation, because the tools may have changed and it would go by what they used to do. So the first time after a start, also tell it what `progress.md` says about where it is and what it has.

Everything that happens is kept in `run/claude-play/<world>/<time>.txt`:

- `says`: what the AI wrote
- `calls` and `gets`: a tool with its arguments, and the answer
- `usage`: how much of the user's Claude limits is used up
- `prints` and `fails`: Claude Code itself had something to say or could not go on
- `stopped with Ctrl-C`: the user stopped the AI, and with it the player
- `total`: how often each tool was called, and how many errors there were

The terminal shows the same in short, for the user who watches, so judge from the log. Instead of `calls` and `gets` it has:

- one line that counts the calls in a row that succeeded: `16:58:55 break_block x7 (stone x5, dirt x2), goto x2`
- a line of its own for each error, without its hint, and for each answer of a tool that is used less often, such as `smelt`
- `event`: an event at the end of an answer

Its `usage` has only the percentages, not whether a limit is still `allowed`.

Speak like a player, in the language of the user: say what you want, not which tool to call, nor what to do about an error. What the AI does by itself is the result. Begin with the goal of the whole playthrough, then go from stage to stage:

| Stage | Reached when |
|---|---|
| Wood | it has wooden tools |
| Stone | it has stone tools and a safe place for the night |
| Iron | it has iron tools, armor and a bucket |
| Nether | it has been there and come back |
| Eyes of ender | it has enough blaze rods and ender pearls |
| Stronghold | it stands at the end portal |
| Dragon | the ender dragon is dead |

When a turn is over, read what happened and decide from the answers of the tools, not from what the AI says, whether the stage is reached. Then tell it to go on, name the next stage, or answer its question with what a player would know.

## Stopping

Stop when one of these is true:

- The dragon is dead, or the user says so or presses Ctrl-C.
- The next stage needs something no tool can do.
- The same thing stopped the AI three turns in a row.
- `five_hour` usage has reached 80%, or any limit is no longer `allowed`. The rest belongs to the user's own work.

If you started the game, end it with `kill` and the `pid` from `runtime.json`. It saves the world first; wait until the process is gone. Gradle then reports a failed build, which is normal here. Leave a game alone that was already running.

## Afterwards

Write `run/claude-play/<world>/progress.md`: the date, the stage reached, where the player is, and what stopped it.

Tell the user the same, and what to build or fix next. Look for the cause on our side first: a tool that is missing, a description that leaves something out, a reply that does not say what the AI needs next. Add a rule to `prompts/how-to-play.md` only for a habit that no tool can correct. Quote the lines that show it, and count the attempts.

A playthrough never decides whether a slice of development is done: the same words can go differently next time.

## What it cannot show

The AI runs without its screen, so pressing Esc, permission prompts and the display of Claude Code are not covered.
