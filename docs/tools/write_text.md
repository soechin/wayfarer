# write_text

Writes on a sign within reach, or in a book that the player carries, and signs that.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Position of a sign. Leave all three out for a `writable_book` that the player carries |
| `text` | What to write. A line break begins a new line, and in a book, a line with only `---` begins a new page. Can be left out to sign a book as it is |
| `side` | Optional, for a sign: `front` or `back`. The side that the player stands before if left out |
| `title` | Optional, for a book: signs it with this title, up to 15 characters. Nobody can change it after that |
| `book` | Optional: which one of the books that the player carries, by its `n` in the list of [read_text](read_text.md). [Writing in a book can change the numbers](#which-book) |
| `replace` | Optional: `true` if a text that is there already may go |

## Reply

A sign:

```
OK sign=oak_sign pos=12,64,-5 side=front text="Keep out of the / mine"
```

A book, with `title` and `by` when it is signed:

```
OK book=written_book n=2 title="Ores" by=Steve pages=3
```

| Part | Meaning |
|---|---|
| `sign`, `book` | Its id |
| `side` | Which side it is on |
| `n` | Which one of the books that the player carries it is now. When something moves in the inventory, or a text is written in a book, that can change |
| `title`, `by`, `pages` | As in [read_text](read_text.md) |
| `already` | `true` when the same text was there before, so that nothing was done |
| `altered` | `true` when the server has changed the text, such as bad words on a public server |
| `text` | What the server has there now, as [read_text](read_text.md) tells it: `/` stands for a line break, and empty lines are left out |

It comes once the server has told the sign or the book with the new text. The text of a book is not in the reply; read_text tells it.

## What fits

On a sign:

- A side has four lines. A line is 90 pixels wide, and 60 on a hanging sign. That is about 15 and 10 letters, and 10 and 6 Chinese characters.
- What is too wide goes on in the next line, after a space if there is one, and otherwise in the middle of the word.
- More than four lines are refused, and nothing is written. Vanilla would not let a player type them either.
- Spaces at both ends of a line are left out; the game puts each line in the middle.

In a book:

- A page has 14 lines, each 114 pixels wide. That is about 19 letters, or 12 Chinese characters.
- The text fills one page after the other, broken into lines as when a player types it. Empty lines at the top and at the bottom of a page are left out.
- A book has 100 pages. A text that takes more is refused, and nothing is written.

## Which book

- A blank `writable_book` is taken first, wherever it is in the inventory. One in the off hand is not found.
- When there is no blank one, it is the one with a text, and only with `replace=true`. All its pages go then. When there are several, the AI says which with `book`.
- It is chosen when the call begins. When the player has moved it before anything is written, such as in their open inventory, nothing is written: a text in another book must not go in its place.
- To add to a book, read it, and write all of it again, with `replace=true` and its number as `book`. Without the number, a blank one is written in when there is one, and the old text stays as it is.
- When one of the books has exactly this text and this title already, nothing is done, so that a call that is made again does not use up a second book. With `book`, only that one is looked at.
- The server takes a text only for a book in the hotbar. One that is elsewhere changes places with something there first. The text is only sent once the server has confirmed that, because until then it could go into another book that is in that place. When a book with the same text is in that place already, that one is written in.
- The books are numbered in the order of the inventory, the hotbar first. So the one that comes into the hotbar can get a lower number, and the one that makes room for it a higher one: the same `book` can be another one after that. The reply has the new number of the one with the text, and read_text those of the others.
- The book does not open, so the player sees nothing of it.

## Which sign

- On a sign that the player sees within reach. When it is too far away, behind something, or they stand before the other side than `side` names, they first [walk to where they reach it](README.md#getting-within-reach). This tool does not place a sign: that is [place_block](place_block.md).
- On the side that the player stands before, as in vanilla. So for the other one they walk around the sign. When they cannot, the error says on which side of the sign that is. A sign that is flat on a wall has only a front.
- Not on a waxed one, nor over a text that only commands can make, such as the name of a block in the language of each player.
- Over another text only with `replace=true`. It can be of another player, and it is gone then.

## What the player does at a sign

- They take an empty hand or a harmless item, look at the sign and click on it. The server opens the screen to write on it, and the text is put into that at once. Then the screen closes, and the mouse stays as it was.
- An item can change the sign instead: dye, ink and honeycomb do, and a block would be placed when the server does not open the screen. When the player carries nothing but such items, and has no empty slot, they do not click.
- In that moment B [pauses](README.md#pause) the AI, and other keys do nothing. On a sign that the player writes on themselves, B is a letter.

## Errors

- `CANNOT_REACH`:
  - There is no sign at that position, the player does not [get within reach](README.md#getting-within-reach) of it, or something is in front of it from everywhere near.
  - The player stands before the other side, and cannot walk around the sign.
- `NO_ITEM`: the player carries no `writable_book`.
- `NOT_ALLOWED`:
  - There is a text already, and `replace` is not given.
  - The book is signed, or there is nothing in it to sign.
  - The sign is waxed, or has a text that only commands can make.
  - `back` of a sign that is flat on a wall.
  - The player carries only items that a click would use, see above.
  - Adventure or spectator mode; in adventure mode a book is fine.
- `NOT_WRITTEN`: it stopped before the server had confirmed the text:
  - The player had a screen open, or something else was in the way, for 3 seconds.
  - Something moved the book before the text could be written.
  - The server did not open the sign. Another player is writing on it, or the place is protected. The server does not say which.
  - The server did not move the book into the hotbar within 5 seconds, or did not tell the new text within 5 seconds.
  - The AI cancelled the call. It does not see this reply.
- `INVALID_ARGUMENT`:
  - A text or title that does not fit, or one with a character that the game does not take, such as `§`.
  - A `side` that there is not, a `side` for a book, or a `title` for a sign.
  - Only a part of a position, or a position together with `book`.
  - A `book` that is not there, or none when it has to be said.
- `BUSY`, `DEAD`, `ATTACKED`, `INTERRUPTED`, `IN_LAVA`: as for other actions.
- `NOT_IN_WORLD`: outside a world.
- `PAUSED`: while paused, or when the player presses B while the sign is open.
- `TIMEOUT`: the game is busy. When it stopped while the player was writing, the hint is to call read_text, because the text may be there, and the numbers of the books can be others.

When it stops after the text was sent, the reason of `PAUSED` and the like says so: `the text may be there` for a sign, and `which may be done by now` for a book.

## Tests

### WriteTextGameTest

- On the title screen the reply is exactly the `NOT_IN_WORLD` error.
- A sign that stands, with the mouse in the game and free, one flat on a wall, and one that hangs. The reply, and the lines that the server has, are exactly as expected. The screen closes, and the mouse stays as it was.
- Behind a sign, without `side` the back is written on. With `front` the player walks around the sign and writes there.
- Five lines are refused. A line of Chinese characters without spaces is broken where it is full.
- A text that is there stays without `replace`, goes with it, and is not written again when it is the same.
- With dye, honeycomb, a block or glow ink in hand, the text is written, the item stays, and the sign is not dyed, waxed or glowing. With nothing but blocks in all slots it is refused.
- A stone, a waxed sign, a text of a command, a wrong `side`, a character that is not allowed, and adventure mode are refused, and the sign stays empty.
- While another player writes on the sign, and when it is waxed between the click and the text, the reply is `NOT_WRITTEN`, and the sign stays empty.
- B while the player waits for the server to confirm the text stops it, and the reason says that the text may be there.
- B in the very tick in which the sign opens pauses the AI. The screen closes, and neither the text nor the letter is on the sign.
- When the call is cancelled right after the click, the screen, which opens only after that, closes too.
- On a sign that the player has placed, B is a letter while the AI waits, also when it waits to place another sign. The screen stays open, and what the player types is not replaced.

### WriteBookGameTest

- With a blank book, a signed one and one with a text, the blank one is written in, with the mouse in the game and free. No screen stays open, the other books stay as they are, and read_text tells the text. The same call once more changes nothing.
- A book outside a full hotbar is written in and signed. The signed book that it changes places with does not pass for it.
- While the server takes long to bring the book into the hotbar, no text is sent, and the diary in that place keeps its own. The same is so when the server refuses, and when the player puts the book back before it is written in.
- When a book with the same text is in that place, nothing has to move.
- The second of two books, outside the hotbar, is number 1 after a text was written in it, and the other one, which keeps its text, is number 2. The reply and read_text say so.
- The menu that pauses the game while the server brings the book, for longer than the call waits: `ERR TIMEOUT` with the hint to call read_text.
- 400 words fill pages of exactly 14 lines, in which not one word more has room, and no word is lost. A line with `---` begins a page.
- A book is signed as it is, and together with a text. After that nobody can write in it. A title of 16 characters is refused.
- A text that is there stays without `replace` and goes with it. With two such books the AI has to say which, and only that one changes.
- When the player changes the places of two books while the tool waits for their inventory to close, both keep their text.
- Without a `writable_book`, without a text, and as a spectator, it is refused.

### Not checked in the game

- A server that changes the text. A unit test checks the reply.
- A second player. The test tells the server that one is writing on the sign.
- A server that does not take the text of a book, and a call that stops after it was sent.
