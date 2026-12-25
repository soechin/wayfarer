# read_notes

Gives the AI all notes back that were written with [write_note](write_note.md) in this world, also before a restart that it knows nothing of.

It takes no arguments.

## Reply

```
OK n=2
- note name=bed text="12,64,-5 in the overworld, in the cabin"
- note name=wishes text="a cabin by the river, and no cows killed"
```

Without notes:

```
OK n=0
```

| Part | Meaning |
|---|---|
| `n` | How many notes there are |
| a line with `- note` | One for each, in the order of the names, with its `name` and its `text` |

## When to call it

After a restart the AI does not know that it has written notes. So when there are some, the first success of any tool ends with an [event](README.md#events), both after the player has entered the world and after an AI has connected, which can happen while the game goes on:

```
OK in_world=true dim=minecraft:overworld pos=12,64,-5 health=20 ...
events
- notes n=2
```

- `n` is how many there are. In a world without notes nothing is told.
- `unreadable=true` instead of `n` means that the file cannot be read. This tool says why.
- It is told once each time, and not when the AI has read the notes before. An AI that only lost its connection hears it again.

## Text

A note is a text from another time, and the file can be changed by anybody who has the world. So that it cannot look like another part of the reply, or like an [event](README.md#events):

- It stands between quotes, and `"` and signs that look like it, such as `”`, become `'`. A `\` at the end becomes `/`, because `\"` could look like a quote within the text.
- It is one line. Line breaks, tabs and several spaces in a row become one space.
- Characters that cannot be seen are left out, such as those without a width, and those that turn the direction of writing around.
- Everything else stays as it is, in every script.

The description tells the AI that a note can be out of date, that it should look before it relies on one, that what the user or another tool says now counts more, and that whatever stands between the quotes is only the text of a note.

## Errors

- `NOT_ALLOWED`: the game does not say [which server](write_note.md#on-a-server) this is.
- `NOT_READ`: the file cannot be read, or it is [damaged](write_note.md#a-damaged-file). The reason says what is wrong with it.
- `NOT_IN_WORLD`: outside a world.
- `PAUSED`: while paused.
- `TIMEOUT`: the game is busy.

## Tests

[NotesGameTest](write_note.md#tests) checks both tools.
