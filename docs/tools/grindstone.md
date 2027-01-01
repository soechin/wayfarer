# grindstone

Takes the enchantments off an item that the player carries, for experience, or makes one item out of two worn ones of the same kind, at a grindstone within reach. Without `apply` it only tells what would come out. Answers when the player has everything back.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Position of the grindstone, whole numbers |
| `item` | Id of the item: `iron_sword`, `enchanted_book`. `minecraft:` in front may be left out |
| `join` | `true` to make one out of two. Without it the enchantments are taken off one |
| `apply` | `true` to do it. Without it nothing changes |

## Reply

Without `apply`:

```
OK done=false item=iron_sword uses=200 takes_off=sharpness:2,unbreaking:1 xp=9-17 enchanted=1
```

With `apply=true`:

```
OK done=true item=iron_sword uses=200 took_off=sharpness:2,unbreaking:1 xp=9-17
```

With `join=true`, without and with `apply`:

```
OK done=false item=iron_sword uses=142 uses_now=70 takes=iron_sword n=1 carried=3
OK done=true item=iron_sword uses=142 took=iron_sword n=1
```

| Key | Meaning |
|---|---|
| `done` | Whether it was done, or would come out like that |
| `item`, `uses`, `enchantments` | What comes out: its uses left, and the curses that stay. Left out when it does not wear out or has none |
| `trim` | The trim on armor, which stays: its pattern and its material, such as `coast:gold`. Left out when it has none |
| `takes_off`, `took_off` | The enchantments that are gone after that, with their levels |
| `xp` | How many points of experience that gives, from the least to the most |
| `enchanted` | How many such items the player carries that have something to take off |
| `uses_now` | The uses left of the better one of the two |
| `takes`, `took`, `n` | What is used up, and how many |
| `carried` | How many such items the player carries that can be joined |

## How it uses the grindstone

### Which grindstone

- The one at the position. The player reaches it up to 4.5 blocks from the eyes in survival mode, with nothing in front. When they do not from where they stand, they first [walk to where they do](README.md#getting-within-reach).
- It does not place one.
- The player looks at it and clicks on it. They do not sneak meanwhile, because then they would place what is in their hand.
- Its screen is usually open for less than a second, and closes then.

### Which item

- **To take enchantments off**: one that has some besides curses. Of several the one that is missed least: without a name, then with the fewest enchantments, then the most worn, and then with the lowest levels.
- **To join**: the two most worn ones without enchantments and without a name. A grindstone would take the enchantments off both, and the name of the second would be lost.
- What the player wears or has in the off hand stays. [equip](equip.md) takes off armor, and takes back what is in the off hand.

### What comes out

All of this is vanilla:

- All enchantments go but curses. A name and the uses stay.
- An `enchanted_book` becomes a `book`.
- Two become one with the uses of both and 5% of all uses.
- For an [anvil](anvil.md) the item then costs as little as if it had never been in one, or a little more with a curse.
- It costs no levels. The experience is random between the two numbers and comes as orbs, which fly to the player only after the reply.

### Doing it

- The tool puts the things in, and the server tells what comes out.
- It takes that only with `apply`, and when an enchantment goes or the uses are more than the better one of the two has. Otherwise it takes everything back.
- `done=true` means that the server has given the item. The tool asks for it, and asks then what is in the grindstone and in the inventory. It never goes by what the client expects.
- It asks for it only once, and waits up to 5 seconds until the server has given or refused it. When something else changes meanwhile, such as when the player picks up an item, that does not count as an answer.
- It cannot be undone.

### Something in the way

It waits, for at most 3 seconds, while:

- the player has a screen open
- a mob is in front of the grindstone
- the player uses an item, such as a shield

### Ending

When it ends for any reason:

- The grindstone closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- What was put in comes back. When it ends early, the server does that, and it can be in another slot then.
- When that happens after the tool has asked for the item, the reason says what was done, or that it may be done:

  ```
  ERR NOT_CHANGED | the grindstone was closed; the user did it, or it is out of reach or gone; you took what came out, so it may be done already; it is not if grindstone without apply still says enchanted=1 | hint=call it again without apply to see what would come out
  ```

  The same call without `apply` then tells which it is. When it is done, it tells another number, or that there is nothing to do any more.
- The mouse stays free if it was, and the keyboard input comes back.

## Limits

- **Which item** of several is used cannot be told. `uses` and `takes_off` tell which one it is. To keep that one, put it into a chest first.
- **Single enchantments** cannot be taken off. That is how the game is.
- **The level** after it is not in the reply, because the orbs are still on their way.
- **An item on the ground**: if the player picks something up meanwhile and the call is stopped before its end, what was put in can fall on the ground without the reply saying so.

## Errors

- `INVALID_ARGUMENT`: `x`, `y` or `z` is missing or not a whole number, `item` is missing or empty, or there is no such item.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while using the grindstone.
- `CANNOT_REACH`: the player does not [get within reach](README.md#getting-within-reach), something is in front of it from everywhere near, or there is no grindstone.
- `NO_ITEM`: the item is not in the inventory, or with `join` there are fewer than two without enchantments and without a name.
- `NOT_ALLOWED`
  - No such item in the inventory has enchantments, or only curses.
  - With `join` the item does not wear out, or the result would have no more uses than the better one of the two.
  - There is no room for what comes out. This is only an error with `apply`.
  - The player is in spectator mode.
- `NOT_CHANGED`
  - For 3 seconds the player had a screen open or was using an item, or something was in front of the grindstone.
  - The grindstone did not open within 5 seconds, or it was closed too early.
  - The server did not give what comes out.
  - The server had not answered after 5 seconds, or had put the items back. When it was asked for what comes out by then, the reason says that it may be done.
  - The player picked something up meanwhile, and there is no room any more for what was put in. It falls on the ground.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while using the grindstone.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while using the grindstone.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### GrindstoneGameTest

What the player carries is compared on the server and on the client.

Looking and doing:

- A sword with an enchantment and a curse, twice in a row without `apply`: it stays as it is. Then it loses the enchantment and keeps the curse, a renamed enchanted sword stays, and the player gets as much experience as the reply said.
- An enchanted book becomes a book, and goes onto the others. Of three enchanted books it is the one with the fewest enchantments and the lowest level, although it comes last.
- Two swords become one, out of five. The better, the enchanted and the renamed one stay, and what earlier uses of an anvil had added to its price is gone.

Refused, with and without `apply`, with everything back:

- `NO_ITEM`: an enchanted helmet that the player wears, a shield in the off hand, and one pickaxe to join.
- `NOT_ALLOWED`: only curses, no enchantments, two new axes, dirt, and spectator mode.
- `CANNOT_REACH`: no grindstone there. To one out of reach the player walks.
- `INVALID_ARGUMENT`: an item that does not exist.

Stopped:

- A server that does not open the grindstone is named as the reason.
- B stops it while the grindstone is open, tried 0 to 5 ticks after it opened, and 0 to 8 ticks with `apply`. The sword always comes back, the client knows of it, and the reply never hides that the enchantments are gone.
- When the grindstone is closed right after the server has given the sword, the reply says that it may be done or that it is, and the next call says that there are no enchantments.

### Not checked in the game

- A server that does not give what comes out, that does not answer or that is slow, and having no room for something that was picked up. All of that works as with an anvil, see [anvil](anvil.md#anvilgametest).
- Waiting for what is in the way, and a grindstone that opens too late. Both work as with a crafting table and a chest, see [craft](craft.md#craftgametest) and [chest](chest.md#chestgametest).
