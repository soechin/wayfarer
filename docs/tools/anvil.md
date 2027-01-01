# anvil

Repairs an item that the player carries, joins it with a second one of its kind or with an enchanted book, or gives it a name, at an anvil within reach. Without `apply` it only tells what would come out and what that costs. Answers when the player has everything back.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Position of the anvil, whole numbers. A `chipped_anvil` or a `damaged_anvil` works as well |
| `item` | Id of the item to change: `iron_pickaxe`, `name_tag`. `minecraft:` in front may be left out, here and below |
| `with` | Id of what to use up for that: what the item is made of, the same id as `item` for a second one, or `enchanted_book`. Without it the item only gets a name |
| `count` | With what the item is made of: how many of that to use up at most. Without it as many as it takes |
| `enchantment` | With `enchanted_book`: what the book must hold, such as `mending`, with the level `sharpness:5`, or several with commas in between: `looting:2,mending:1`. Only needed when the player carries several kinds of books |
| `name` | Name to give the item, up to 50 characters |
| `apply` | `true` to do it. Without it nothing is spent |

`with` or `name` is needed, and both together work, too.

## Reply

Without `apply`:

```
OK done=false item=iron_sword uses=174 enchantments=sharpness:2 uses_now=50 costs_levels=2 level=12 takes=iron_ingot n=2 carried=5
```

With `apply=true`:

```
OK done=true item=iron_sword uses=174 enchantments=sharpness:2 level=10 took=iron_ingot n=2 anvil=chipped_anvil damaged=true
```

| Key | Meaning |
|---|---|
| `done` | Whether it was done, or would come out like that |
| `item`, `uses`, `enchantments` | What comes out: its uses left and all its enchantments. Left out when it does not wear out or has none |
| `trim` | The trim on armor: its pattern and its material, such as `coast:gold`. Left out when it has none |
| `named` | `true` when it gets the name |
| `uses_now` | The uses that the item has left now. This tells which one of several it is |
| `costs_levels` | How many levels it costs |
| `level` | The experience level of the player now |
| `takes`, `took`, `n` | What is used up, and how many |
| `carried` | How many of that the player carries. Those with a name do not count |
| `has_name` | When it only gets a name: how many such items have this name already |
| `anvil` | What the anvil is now: `anvil`, `chipped_anvil`, `damaged_anvil`, or `broken` when it is gone |
| `damaged` | `true` when it got worse this time |

## How it uses the anvil

### Which anvil

- The one at the position. The player reaches it up to 4.5 blocks from the eyes in survival mode, with nothing in front. When they do not from where they stand, they first [walk to where they do](README.md#getting-within-reach).
- It does not place one.
- The player looks at it and clicks on it. They do not sneak meanwhile, because then they would place what is in their hand.
- Its screen is usually open for less than a second, and closes then.

### Which item

It changes one item, out of the inventory:

- **To repair**: a worn one. Of several the one with the most enchantments, and then the most worn.
- **To join**: one that has a name, because the game keeps the name of this one. Then the one with the most enchantments, and then the least worn.
- **To give a name**: one without a name, and only then one that has another name. Out of a stack only one gets it.

It uses up:

- What the item is made of out of the largest stack.
- Of second ones and books the one with the fewest enchantments, and then the most worn. When there are several kinds of books, the AI has to name an enchantment. When several kinds that hold it are as plain, such as `sharpness:3` and `sharpness:5`, the tool refuses and lists them.
- Never something that has a name.

What the player wears or has in the off hand stays. [equip](equip.md) takes off armor, and takes back what is in the off hand.

### What comes out

All of this is vanilla:

- One ingot or the like repairs a quarter of all uses, and costs a level.
- A second one adds its own uses and 12% of all uses. Its enchantments come along if they fit.
- Of two equal enchantments the item gets the next level, up to the highest one there is.
- An enchantment that does not fit the item or another enchantment is left out.
- Each repair and each enchantment makes the next use for the same item cost more; only giving a name does not. From 40 levels on it is too expensive; only a name is always possible. A [grindstone](grindstone.md) makes an item cheap again, but takes its enchantments off.
- With a chance of 12%, a use makes the anvil worse. The third time it is gone.
- In creative mode it costs no levels, nothing is too expensive, and the anvil stays as it is. What is used up is gone, too.

### Doing it

- The tool puts the things in, and the server tells what comes out and what it costs. The tool does not count that itself.
- It takes that only with `apply`, and when it changes something, the levels are enough and there is room. Otherwise it takes everything back, and nothing is spent.
- With `with`, more uses or other enchantments have to come out. A name alone does not count, because the book would be gone for nothing.
- `done=true` means that the server has given the item. The tool asks for it, and asks then what is in the anvil and in the inventory. It never goes by what the client expects.
- It asks for it only once, and waits up to 5 seconds until the server has given or refused it. When something else changes meanwhile, such as when the player picks up an item, that does not count as an answer.
- What the player types meanwhile does not get into the name, and neither does the name that the screen fills in by itself.

### Something in the way

It waits, for at most 3 seconds, while:

- the player has a screen open
- a mob is in front of the anvil
- the player uses an item, such as a shield

### Ending

When it ends for any reason:

- The anvil closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- What was put in comes back. When it ends early, the server does that, and it can be in another slot then.
- When that happens after the tool has asked for the item, the reason says what was done, or that it may be done:

  ```
  ERR NOT_CHANGED | the anvil was closed; the user did it, or it is out of reach or gone; you took what came out, so it may be done already; it is not if anvil without apply still says carried=5 | hint=call it again without apply to see what would come out
  ```

  The same call without `apply` then tells which it is, and costs nothing. When it is done, it tells another number, or that there is nothing to do any more.
- The mouse stays free if it was, and the keyboard input comes back.
- The game puts the cursor into the field for the name by itself. The tool takes it out when a key is pressed, so **B** still pauses the AI meanwhile. At an anvil that the player has opened themselves, B is a letter, also while the AI waits for them to close it.

## Limits

- **Which item** of several is changed cannot be told. `uses_now` tells which one it is. To change another one, put the others into a chest first.
- **The name** that something has is not in any reply, and neither is the name that it gets. `named=true` says that it was given.
- **A name cannot be taken off.**
- **Which one is used up** cannot be told, except for a book by what it holds. To keep one of several, put it into a chest first.
- **An item on the ground**: if the player picks something up meanwhile and the call is stopped before its end, what was put in can fall on the ground without the reply saying so.

## Errors

- `INVALID_ARGUMENT`
  - `x`, `y` or `z` is missing or not a whole number, or `item` is missing or empty.
  - There is no such item.
  - Both `with` and `name` are missing.
  - `count` is less than 1, or `enchantment` is given without `with=enchanted_book`.
  - The name is empty, longer than 50 characters, or has a character that the game does not allow in one, such as `§`.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while using the anvil.
- `CANNOT_REACH`: the player does not [get within reach](README.md#getting-within-reach), something is in front of it from everywhere near, or there is no anvil.
- `NO_ITEM`: the item, or what to use up for it, is not in the inventory. Something that has a name does not count for using up.
- `NOT_ALLOWED`
  - An anvil does nothing with these two.
  - The item is not worn, or has the name already.
  - What comes out would be no better, for example because the enchantment does not fit the item.
  - It is too expensive. The reason says how many levels it would cost.
  - The player carries several kinds of enchanted books that can be meant. The reason lists them, and what it says about one can be given as `enchantment`.
  - The level is too low. This is only an error with `apply`.
  - There is no room for what comes out. This is only an error with `apply`.
  - The player is in spectator mode.
- `NOT_CHANGED`
  - For 3 seconds the player had a screen open or was using an item, or something was in front of the anvil.
  - The anvil did not open within 5 seconds, or it was closed too early.
  - The server did not give what comes out.
  - The server had not answered after 5 seconds, or had put the items back. When it was asked for what comes out by then, the reason says that it may be done.
  - The player picked something up meanwhile, and there is no room any more for what was put in. It falls on the ground.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while using the anvil.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while using the anvil.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### AnvilGameTest

What the player carries and their level are compared on the server and on the client. What a reply says about the anvil has to be the block that the server has.

Looking and doing:

- A worn sword with iron ingots, twice in a row without `apply`: nothing is spent. Then with two of them, and out of two worn swords the enchanted one, with one ingot. Renamed ingots stay.
- Two swords become one. The renamed one keeps its name, and the enchanted third one is left.
- A sword with an enchanted book, out of two kinds of books. The plainer one of two with the same enchantment, although the richer one comes first, and one of two levels.
- One of four name tags gets a name with spaces, and the next use does not cost more after that. A sword gets a name together with a repair.
- While a key, a letter and Backspace are pressed in every tick, a name tag gets the name that the AI wants, a sword gets none, and the price stays the same. The same name comes out when the size of the window changes meanwhile.
- In creative mode at level 0, a repair that would be too expensive in survival mode.
- One anvil is used until it breaks. How often that takes is random; every reply is right, also the last one, when the server closes the screen. The mouse stays free then, too.

Refused, with nothing spent and everything back:

- `NO_ITEM`: a helmet that the player wears, a shield in the off hand, and a second sword that is not there.
- `NOT_ALLOWED`: too expensive, a book that does not fit, also with a name, a new pickaxe, gold for iron, the name that it has, several kinds of books, a level too low, a name tag out of a stack without room for it, and spectator mode.
- `CANNOT_REACH`: no anvil there. To one out of reach the player walks.
- `INVALID_ARGUMENT`: items that do not exist, neither `with` nor `name`, a name with 51 characters, and one with a color.

Stopped:

- A server that does not open the anvil, and one that does not give the sword, are named as the reason. The sword is as worn as before. So are one that puts the items back at once, one that never answers, and one that stops answering when it is asked for the sword; then the reply says that it may be done.
- When the server hears of the clicks half a second late and the player picks up dirt meanwhile, the tool waits for it and tells what the server did, looking as well as repairing.
- When dirt takes the only free slot meanwhile, the reply says that something falls on the ground, and the sword lies there.
- B stops it while the anvil is open, with the cursor in the field for the name, tried 0 to 5 ticks after it opened, and 0 to 8 ticks with `apply`. Everything always comes back, levels and ingots are only spent when the sword is repaired, the client knows of the sword then, the sword gets no name, and the reply never hides a repair.
- When the anvil is closed right after the server has given the sword, the reply says that it may be done or that it is, and the next call says that the sword is as good as new.
- At an anvil that the player has opened, B does not pause the AI while the cursor is in the field for the name. While the AI waits to drop something, B becomes a letter of the name, and the AI goes on once the anvil is closed.

### Not checked in the game

- Waiting for what is in the way, and an anvil that opens too late. Both work as with a crafting table and a chest, see [craft](craft.md#craftgametest) and [chest](chest.md#chestgametest).
