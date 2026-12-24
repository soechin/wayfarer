# write_note

Writes down what the AI has to know after a restart. Then it remembers nothing of the conversation, but [read_notes](read_notes.md) gives it all notes back. They are kept [in the save folder of the world](#where-the-notes-are), so there are notes only in singleplayer worlds.

## Arguments

| Name | Meaning |
|---|---|
| `name` | What the note is about, such as `bed` or `iron_mine`: small letters from `a` to `z`, digits and `_`, at most 32 characters |
| `text` | The whole note, at most 500 characters. Without it the note is removed |

A note with the same name is replaced as a whole.

## Reply

A new note:

```
OK name=bed n=3
```

One that was there before, first with a new text and then without any:

```
OK name=bed n=3 was="12,64,-5 in the overworld, in the cabin"
OK name=bed removed=true n=2 was="80,70,14 in the overworld, next to the mine"
```

| Key | Meaning |
|---|---|
| `name` | The name of the note |
| `removed` | `true` when it was removed; left out otherwise |
| `n` | How many notes there are now |
| `damaged` | The file with the old notes could not be read, and was kept [under this name](#a-damaged-file); left out otherwise |
| `was` | The text that the note had before, so that one that was replaced or removed by mistake can be written again; left out when it is new |

## What a note is good for

The description tells the AI:

- To write down what no other tool tells and what will be true for long: where the bed, a furnace with iron in it, a chest, a portal or the mine is, with the position and the dimension, and what the user has asked for.
- To leave out what changes all the time and what [get_status](get_status.md) tells, such as health and items.
- To write a note again as soon as it is no longer true. Nothing else checks that.

## Limits

- 500 characters for a text and 32 for a name.
- 8000 characters for all notes together, counted in the reply of [read_notes](read_notes.md), which the AI reads after every start. That is room for 15 notes of the full length, or for 60 of a hundred characters.
- [What a text can have in it](read_notes.md#text): it becomes one line, and `"` becomes `'`. The limits count what is left.
- On a server, also one that somebody else has opened to LAN, there are no notes: the world is not on this computer. In a world that the player has opened to LAN themselves there are.

## Where the notes are

In `wayfarer/notes.json` in the save folder of the world, as a JSON object with the names and texts:

```json
{
  "bed": "12,64,-5 in the overworld, in the cabin",
  "wishes": "a cabin by the river, and no cows killed"
}
```

- They are copied, backed up and deleted together with the world. Whoever gets a copy of the world gets the notes, too, and an AI that plays in a world from somebody else reads theirs.
- Nothing is written outside that `wayfarer` folder. A name is only a name in the file, never a part of a path.
- The player can change the file by hand. It has to follow the same rules as what the AI writes, with each name only once and no comments.
- It is written to `notes.json.tmp` first, which then takes the place of the old file in one step. So a crash leaves the old notes or the new ones.
- The game does not wait for the disk: only the call does.

### A damaged file

A file that is not as `write_note` writes it, such as one with a typing mistake, a comment or the same name twice, is never lost:

- [read_notes](read_notes.md), and `write_note` without a text, answer `NOT_READ` and leave it as it is.
- `write_note` with a text copies it to `notes-damaged-1.json`, or the next number that is free, and begins a new file. `damaged` in the reply says so, and the AI is told to tell the user.

A file that cannot be read for another reason, such as missing rights, is not replaced: every call answers `NOT_READ`.

## Errors

- `INVALID_ARGUMENT`
  - `name` is missing, or has other characters than small letters, digits and `_`.
  - The name or the text is too long; the reason says how long it is and what is allowed.
  - `text` is empty, or has nothing that can be seen.
  - There is no note of that name to remove.
- `NOT_ALLOWED`
  - All notes together would be too long.
  - The world is on a server.
- `NOT_READ`: the file cannot be read, or it is damaged and there is no `text`. Nothing is changed.
- `NOT_SAVED`: the file cannot be written, for example because the disk is full. The notes from before are still there. The log of the game says more.
- `NOT_IN_WORLD`: outside a world.
- `PAUSED`: while paused.
- `TIMEOUT`: the game is busy.

## Tests

### NotesGameTest

Every reply is exactly as expected.

- On the title screen both tools give `NOT_IN_WORLD`.
- In a new world there are no notes. After writing three, replacing one and removing one, `read_notes` has the two that are left, with the new text. A line break has become a space.
- They are in `wayfarer/notes.json` next to `level.dat`.
- In another world there are none, and no event. In the first one they are still there after it was closed and opened again. The first `get_status` there ends with the event, and the second one does not.
- After another AI has connected, its first `get_status` ends with the event as well, and the second one does not.

### Not checked in the game

- The refusal on a server. A unit test checks it, but not that the game says correctly where it is.
- The limits, a damaged file, one that cannot be read or written, and calls at the same time. Unit tests check them with real files.
