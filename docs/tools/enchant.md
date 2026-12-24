# enchant

Lists what an enchanting table within reach offers for an item that the player carries, and answers when they have the item back. That costs nothing.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Position of the enchanting table, whole numbers |
| `item` | Id of the item: `iron_sword`, `book`. `minecraft:` in front may be left out |

## Reply

```
OK item=iron_sword level=12 lapis=5 bookshelves=3
offers
- option=1 needs_level=4 costs_levels=1 costs_lapis=1 shows=unbreaking:1
- option=2 needs_level=7 costs_levels=2 costs_lapis=2 shows=sharpness:1
- option=3 needs_level=9 costs_levels=3 costs_lapis=3 shows=sharpness:2
```

| Key | Meaning |
|---|---|
| `level` | The experience level of the player now |
| `lapis` | How many lapis lazuli they carry now. Renamed ones do not count |
| `bookshelves` | How many bookshelves the game counts for the table; more than 15 change nothing |
| `offers` | What the table offers, one line each, at most three; `none=true` if nothing |
| `needs_level` | The level the player needs for it |
| `costs_levels`, `costs_lapis` | What it takes from them: always as many as the number of the option |
| `shows` | One enchantment and its level that the item gets. There can be more, which the game does not tell |

## How it uses the table

### Which table

- The one at the position, when the player sees and reaches it from where they stand, 4.5 blocks from the eyes in survival mode.
- It does not walk there and does not place one.
- The player looks at it and clicks on it. They do not sneak meanwhile, because then they would place what is in their hand.
- Its screen is usually open for less than a second, and closes then.

### Which item

- One that can be enchanted and is not enchanted yet. Of several, the least worn one.
- One book out of a stack.
- What the player wears or has in the off hand stays. [equip](equip.md) takes off armor.
- It goes back to where it was. If something else lies there by then, it goes to another free slot.

### The offers

All of this is vanilla:

- They depend on the item, on the bookshelves and on a number that the player gets anew with each enchantment. Until then they stay the same, however often the AI looks.
- A bookshelf counts when it is two blocks away to the side, as high as the table or one block higher, and only air or something like grass is in between, one block away from the table.
- Without bookshelves the third offer needs level 8 at most, with 15 always level 30.
- With few bookshelves the second or the third one can be missing.
- For a low level some items, such as a fishing rod, get no enchantment. The table shows such an offer, but nothing happens when it is taken. The tool leaves it out.

### Something in the way

It waits, for at most 3 seconds, while:

- the player has a screen open
- a mob is in front of the table
- the player uses an item, such as a shield

### Ending

When it ends for any reason:

- The table closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- The item comes back. When it ends early, the server does that, and it can be in another slot then.
- The mouse stays free if it was, and the keyboard input comes back.

## Limits

- **Which item** of several is enchanted cannot be told, for example by its name.
- **An offer without an enchantment** makes the look take a second longer, because the tool cannot know that nothing more comes from the server.

## Errors

- `INVALID_ARGUMENT`: `x`, `y` or `z` is missing or not a whole number, `item` is missing or empty, or there is no such item.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while using the table.
- `CANNOT_REACH`: the position is too far away, something is in front of it, or there is no enchanting table.
- `NO_ITEM`: the item is not in the inventory.
- `NOT_ALLOWED`
  - An enchanting table does not enchant the item.
  - Every such item in the inventory is enchanted already. The reason lists the enchantments.
  - The player is in spectator mode.
- `NOT_ENCHANTED`
  - For 3 seconds the player had a screen open or was using an item, or something was in front of the table.
  - The table did not open within 5 seconds, or it was closed too early.
  - The server gave the item back, or did not tell any offers within 5 seconds.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while using the table.
- `BUSY`: another action is already running.
- `PAUSED`: the player paused the AI, before or while using the table.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### EnchantGameTest

What a table offers is random. The test opens one on the server for the same player, and the reply has to be exactly that. What the player carries is compared on the server and on the client.

Offers:

- For a sword without bookshelves, twice in a row. It is back in hand after that, the screen closes, the mouse stays free, and the keyboard input is back. Renamed lapis lazuli does not count.
- With 20 bookshelves, and with stone in front of one of them.
- For a fishing rod, whose first offer does nothing without bookshelves and is not listed.
- For one of 10 books and for one of 35 pickaxes, with no free slot.

None:

- `NO_ITEM`: a helmet that the player wears, and a book in the off hand.
- `NOT_ALLOWED`: dirt, an enchanted axe, an enchanted book, and anything in spectator mode.
- `CANNOT_REACH`: no table there, and one behind glass.
- `INVALID_ARGUMENT`: no item, and one that does not exist.

Stopped:

- A server that does not open the table, one that gives the item back, and one that tells no offers are named as the reason.
- B stops it while the table is open, tried 0 to 5 ticks after it opened. The sword always comes back.

### Not checked in the game

- Waiting for what is in the way, and a table that opens too late. Both work as with a crafting table and a chest, see [craft](craft.md#craftgametest) and [chest](chest.md#chestgametest).
