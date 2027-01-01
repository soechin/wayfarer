# write_note

Writes down what the AI has to know after a restart. Then it remembers nothing of the conversation, but [read_notes](read_notes.md) gives it all notes back. Each world has notes of its own, also one [on a server](#on-a-server) or one that somebody else has opened to LAN. They are always kept [on this computer](#where-the-notes-are).

## Arguments

| Name | Meaning |
|---|---|
| `name` | What the note is about, such as `wishes` or `iron_mine`: small letters from `a` to `z`, digits and `_`, at most 32 characters |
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

- To write down what no other tool tells and what will be true for long: what the user has asked for, what it is going to do next, where the mine or a village is, with the position and the dimension, and what is still in a furnace.
- To leave out what other tools tell at any time: where chests, beds, portals and stations are and what is in the chests ([find_places](find_places.md)), and health and items ([get_status](get_status.md)).
- To write a note again as soon as it is no longer true. Nothing else checks that.
- To take a task or a goal that is done out of its note, whether the user asked for it or the AI chose it. Before that, it writes what stays useful, such as positions and rules that the user has set, into the notes that it belongs to, so that nothing is lost when it is interrupted in between.
  - What is done is still true, so it would stay otherwise.
  - The rest of the note stays, such as the next steps toward a goal. The note is removed when nothing else is left in it.
  - Cost: the AI no longer knows that it has done this.

## Limits

- 500 characters for a text and 32 for a name.
- 8000 characters for all notes together, counted in the reply of [read_notes](read_notes.md), which the AI reads after every start. That is room for 15 notes of the full length, or for 60 of a hundred characters.
- [What a text can have in it](read_notes.md#text): it becomes one line, and `"` becomes `'`. The limits count what is left.

## Where the notes are

In a file `notes.json`, which is a JSON object with the names and texts:

```json
{
  "bed": "12,64,-5 in the overworld, in the cabin",
  "wishes": "a cabin by the river, and no cows killed"
}
```

| World | Where the file is |
|---|---|
| on this computer, also when the player has opened it to LAN | in `wayfarer` in the save folder of the world |
| on a server, or opened to LAN by somebody else | in `wayfarer/notes/<key>` in the folder of the game, where `saves` is as well |

- Those of a world on this computer are copied, backed up and deleted together with it. Whoever gets a copy of the world gets the notes, too, and an AI that plays in a world from somebody else reads theirs.
- Nothing is written outside those two `wayfarer` folders. The name of a note is only a name in the file, never a part of a path.
- The player can change the file by hand. It has to follow the same rules as what the AI writes, with each name only once and no comments.
- It is written to `notes.json.tmp` first, which then takes the place of the old file in one step. So a crash leaves the old notes or the new ones.
- The game does not wait for the disk: only the call does.

### On a server

A server does not say which world it has. So the world is known again by what the player sees before joining:

| How the player joins | Known again by | Key |
|---|---|---|
| LAN world from the list of servers | the name in the list, which is that of the player who opened it and that of the world | `lan-...` |
| Realm | its name | `realm-...` |
| any other server, also a LAN world whose address was typed in | the address with the port; capital letters do not count, and neither does the name in the list | `server-...` |

The dots stand for a hash of the name or the address, so that it can be the name of a folder.

- A LAN world has another port each time it is opened, so its address does not count. Then two worlds with the same name of the same player share their notes.
- After joining a LAN world by its address, the notes are found again only at the same address with the same port, and not when it is joined from the list. The game does not tell such a world from any other server.
- When the player who opened the world, the world, the Realm or the address gets another name, there are no notes at first. The old ones are still in their folder.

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
  - All notes together would be too long. The reason names the 5 longest others, each with the number of characters of its text, such as `iron_mine=500`.
  - The game does not say which server this is. That happens only when another mod has joined it.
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
- On a server there are none of the notes of the world on this computer, and they are still there afterwards. The tests have only one game, so it is made to believe that the player has joined one:
  - What was written in a LAN world is there again when its address is another one, and not in a LAN world with another name at the same address. The same goes for a Realm, which does not share notes with a LAN world of the same name.
  - What was written on another server is there again with capital letters in the address, with the default port written out and with another name in the list, but not at another port.
  - Each has a file of its own in the folder of the game.
  - When the game does not know the server, the reply is `NOT_ALLOWED`.

### Not checked in the game

- Joining a world on a real server.
- The limits, a damaged file, one that cannot be read or written, and calls at the same time. Unit tests check them with real files.
