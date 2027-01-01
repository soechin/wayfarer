# drop

Throws away items that the player carries, to where they do not pick them up again, and answers when the server has done it.

## Arguments

| Name | Meaning |
|---|---|
| `item` | Id of what to throw away: `diorite`, `stone_pickaxe`. `minecraft:` in front may be left out |
| `count` | How many of it; all that the player carries when left out |
| `x`, `y`, `z` | A block to throw it toward, such as lava, or where another player stands, which is their `pos` under [players](get_surroundings.md#players); when left out, the tool picks the direction. All three or none |

One kind of item for each call.

## Reply

```
OK dropped=cobblestone n=80 pos=10,251,3 left=58 free=34
```

| Key | Meaning |
|---|---|
| `dropped` | What was thrown away |
| `n` | How many |
| `pos` | The block in which they come to rest. It is worked out before, so it can be off by a block |
| `left` | How many of it the player carries now, also what they have just picked up because there is room again |
| `free` | Empty inventory slots now, as in [get_status](get_status.md) |

## How it drops

### Which ones

- It takes as many as asked for, or none when the player carries fewer.
- Small stacks go first, because that empties the most slots.
- Of several tools or enchanted books, the one with the fewest enchantments goes first, then the most worn one.
- What the player wears or has in the off hand stays. [equip](equip.md) takes off armor, and takes back what is in the off hand.

### Which way

In vanilla the player can pick up what they have thrown after 2 seconds, when it lies about one block away or closer. In a tunnel they have dug, that is easily the case: it bounces off the wall and falls at their feet. A player who rides also picks up what lies around their horse or boat. So the tool works out where the items would come to rest, for eight directions and three angles, and takes the way that ends farthest from the player.

With `x`, `y` and `z` it throws only in the direction of that block, at the angle that ends closest to it.

When the items would come back whichever way they are thrown, it throws nothing, and the error says so. What ends in lava does not come back.

### No screen

- The items are thrown with clicks on the slots of the inventory, which does not open, as with [equip](equip.md#no-screen).
- A whole stack flies as one. Of a stack that is not dropped as a whole, the items fly one by one.
- The player looks where they throw, and goes on looking there.
- While the player has a screen open it waits, for at most 3 seconds.

## Limits

- **Up a stairway**, some of it can fall back. Vanilla throws a little higher or lower by chance, and what does not stay on the second step comes back. `get_status` shows it when it is back.
- **Water** carries items on, also back to the player. The tool does not work out where.
- **Walking over them** picks them up again, as long as they lie there. [get_surroundings](get_surroundings.md#drops) lists them.
- **Lava** is not avoided. What is thrown away may land in it and burn.
- **Enchantments and names** are not in the reply; [get_status](get_status.md#items) lists them. The tool cannot be told which of several to drop, and when the last one of a kind is a good one, it goes when asked for.
- **Paused right after the call**, once the server has been asked: the items are still thrown. The reason says `which may be done by now`.

## Errors

- `INVALID_ARGUMENT`
  - `item` is missing or not a text, `count` is not a whole number or less than 1, or only a part of `x`, `y` and `z` is there.
  - There is no such item.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NO_ITEM`: the player does not carry it in the inventory, or fewer than `count`.
- `NOT_ALLOWED`
  - The items would land so close that the player picks them up again.
  - The player is in spectator mode.
- `NOT_DROPPED`
  - The player had a screen open for 3 seconds.
  - The server did not do it for 5 seconds.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### DropGameTest

Every reply is exactly as expected, and what the player carries is compared on the server and on the client.

Dropped:

- In a tunnel one block wide, facing its closed end: 80 of 138 cobblestone in three stacks, then the rest. After 3 seconds they still lie within 1.5 blocks of `pos`, and the player has picked up none. The keyboard input is back.
- At the foot of a stairway in the stone, cobblestone onto the second step. Whether it stays there is left to chance, so that is not checked.
- With 36 full stacks of cobblestone and one more at the feet: the reply is `OK`, although the player picks that one up into the empty slot before the next tick of the game.
- Toward lava three blocks away: it burns.
- One of three stone pickaxes: the most worn one without an enchantment. One of two enchanted books: the one that holds fewer enchantments.

Not dropped:

- `NOT_ALLOWED`: in a hole that is closed all around, on a horse in a closed cell of 3 by 3 blocks, and anything in spectator mode.
- `NO_ITEM`: a helmet that the player wears, a shield in the off hand, and 4 of 3 dirt.
- `INVALID_ARGUMENT`: a `count` of 0, an item that does not exist, and `x` without `y`.

### Not checked in the game

- Waiting for a screen, a server that does not do it, and pausing. This is the same code as in `equip`, and `EquipGameTest` checks it.
