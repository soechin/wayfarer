# enchant

Lists what an enchanting table within reach offers for an item that the player carries, or takes one of the offers. Answers when they have the item back.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Position of the enchanting table, whole numbers |
| `item` | Id of the item: `iron_sword`, `book`. `minecraft:` in front may be left out |
| `option` | Which offer to take, 1 to 3. Without it the tool only lists the offers, which costs nothing |

## Reply

Without `option`:

```
OK item=iron_sword level=12 lapis=5 bookshelves=3
offers
- option=1 needs_level=4 costs_levels=1 costs_lapis=1 shows=unbreaking:1
- option=2 needs_level=7 costs_levels=2 costs_lapis=2 shows=sharpness:1
- option=3 needs_level=9 costs_levels=3 costs_lapis=3 shows=sharpness:2
```

With `option`:

```
OK item=iron_sword level=10 lapis=3 enchantments=sharpness:1,unbreaking:1
```

| Key | Meaning |
|---|---|
| `item` | What the item is now: a book becomes an `enchanted_book` |
| `level` | The experience level of the player now |
| `lapis` | How many lapis lazuli they carry now. Renamed ones do not count |
| `bookshelves` | How many bookshelves the game counts for the table; more than 15 change nothing |
| `offers` | What the table offers, one line each, at most three; `none=true` if nothing |
| `needs_level` | The level the player needs for it |
| `costs_levels`, `costs_lapis` | What it takes from them: always as many as the number of the option |
| `shows` | One enchantment and its level that the item gets. There can be more, which the game does not tell |
| `enchantments` | Every enchantment that the item got, with its level |

## How it uses the table

### Which table

- The one at the position. The player reaches it up to 4.5 blocks from the eyes in survival mode, with nothing in front. When they do not from where they stand, they first [walk to where they do](README.md#getting-within-reach).
- It does not place one.
- The player looks at it and clicks on it. They do not sneak meanwhile, because then they would place what is in their hand.
- Its screen is usually open for less than a second, and closes then.

### Which item

- One that can be enchanted and is not enchanted yet. Of several, the least worn one.
- One book out of a stack. To enchant it, there has to be a free slot, unless it is the only one.
- What the player wears or has in the off hand stays. [equip](equip.md) takes off armor, and takes back what is in the off hand.
- It goes back to where it was. If something else lies there by then, it goes to another free slot.

### The offers

All of this is vanilla:

- They depend on the item, on the bookshelves and on a number that the player gets anew with each enchantment. Until then they stay the same, however often the AI looks.
- A bookshelf counts when it is two blocks away to the side, as high as the table or one block higher, and only air or something like grass is in between, one block away from the table.
- Without bookshelves the third offer needs level 8 at most, with 15 always level 30.
- With few bookshelves the second or the third one can be missing.
- For a low level some items, such as a fishing rod, get no enchantment. The table shows such an offer, but nothing happens when it is taken. The tool leaves it out.

### Taking an offer

- The tool reads the offers, and takes the one that was asked for if it is there and the player has the level and the lapis lazuli for it. Otherwise it takes the item back, and nothing is spent.
- It puts in the lapis lazuli and presses the button in the same game tick, so that nothing can come in between.
- It presses the button only once, also when the server does not answer.
- Renamed lapis lazuli stays.
- In creative mode it needs no level and no lapis lazuli, as in vanilla.

### Something in the way

It waits, for at most 3 seconds, while:

- the player has a screen open
- a mob is in front of the table
- the player uses an item, such as a shield

### Ending

When it ends for any reason:

- The table closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- The item comes back. When it ends early, the server does that, and it can be in another slot then.
- When that happens after the button, the reason says which enchantments the item got, or that it may be enchanted already:

  ```
  ERR NOT_ENCHANTED | the enchanting_table was closed; the user did it, or it is out of reach or gone; you took option 1, so the book may be enchanted already; it is not if enchant without option still says lapis=5 | hint=call enchant without option to see what the table offers
  ```

  `enchant` without `option` then tells which it is, and costs nothing: with as much lapis lazuli as before nothing has happened. With less it is done, and also when the reply says that the item is enchanted already or, after the only book, that there is none. Offers alone do not mean that nothing has happened, because they can be for another item of the kind that the player carries.
- The mouse stays free if it was, and the keyboard input comes back.

## Limits

- **Which item** of several is enchanted cannot be told, for example by its name.
- **An offer without an enchantment** makes the look take a second longer, because the tool cannot know that nothing more comes from the server.
- **In creative mode** a stopped call only says that the item may be enchanted already, because no lapis lazuli is taken.
- **An item on the ground**: if the player picks something up meanwhile and the call is stopped before its end, the item can fall on the ground without the reply saying so.

## Errors

- `INVALID_ARGUMENT`: `x`, `y` or `z` is missing or not a whole number, `item` is missing or empty, there is no such item, or `option` is not from 1 to 3.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while using the table.
- `CANNOT_REACH`: the player does not [get within reach](README.md#getting-within-reach), something is in front of it from everywhere near, or there is no enchanting table.
- `NO_ITEM`: the item is not in the inventory, or there is too little lapis lazuli for the option.
- `NOT_ALLOWED`
  - An enchanting table does not enchant the item.
  - Every such item in the inventory is enchanted already. The reason lists the enchantments.
  - The table does not offer this option for the item. The reason lists those it offers.
  - The level is too low for the option.
  - There is no room for an enchanted book.
  - The player is in spectator mode.
- `NOT_ENCHANTED`
  - For 3 seconds the player had a screen open or was using an item, or something was in front of the table.
  - The table did not open within 5 seconds, or it was closed too early.
  - The server gave the item back, or did not tell any offers within 5 seconds.
  - The server did not confirm within 5 seconds that the item is enchanted.
  - The player picked something up meanwhile, and there is no room for the item any more. It falls on the ground.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while using the table.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while using the table.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### EnchantGameTest

What a table offers is random. The test opens one on the server for the same player, and the reply has to be exactly that. What the player carries is compared on the server and on the client.

Offers:

- For a sword without bookshelves, twice in a row. It is back in hand after that, the screen closes, the mouse stays free, and the keyboard input is back. Renamed lapis lazuli does not count.
- With 20 bookshelves, and with stone in front of one of them.
- For a fishing rod, whose first offer does nothing without bookshelves and is not listed.
- For one of 10 books and for one of 35 pickaxes, with no free slot. `inventory_full` comes with the first look and not again with the second, although the slot of the pickaxe is empty while it lies in the table.

Enchanting:

- A sword with option 3 at level 30, with lapis lazuli out of two stacks. The enchantments, the level and the lapis lazuli in the reply are those on the server, and the enchantment that the table showed is among them.
- One of three books.
- In creative mode, with no level and no lapis lazuli.

Refused, with nothing spent and the item back:

- `NO_ITEM`: a helmet that the player wears, a book in the off hand, and too little lapis lazuli.
- `NOT_ALLOWED`: dirt, an enchanted axe, an enchanted book, anything in spectator mode, level 29 for an offer that needs 30, an offer for a fishing rod that does nothing, and a book without room for it.
- `CANNOT_REACH`: no table there. To one that is out of reach or behind glass the player walks.
- `INVALID_ARGUMENT`: no item, one that does not exist, and options 0 and 4.

Stopped:

- A server that does not open the table, one that gives the item back, and one that tells no offers are named as the reason.
- A server that does not enchant is named, too. The sword and the lapis lazuli come back, and the next call lists as much lapis lazuli as before.
- When dirt takes the last free slot meanwhile, the reply says that the sword falls on the ground, and it lies there.
- B stops it while the table is open, tried 0 to 5 ticks after it opened, and 0 to 8 ticks with an option. The sword always comes back, level and lapis lazuli are only spent when it is enchanted, and the reply never hides that.
- When the table is closed right after the button, the reply says that the sword may be enchanted already, and the next call says that it is. With one of three books, the next call has offers for the second book, and one lapis lazuli less.

### Not checked in the game

- Waiting for what is in the way, and a table that opens too late. Both work as with a crafting table and a chest, see [craft](craft.md#craftgametest) and [chest](chest.md#chestgametest).
