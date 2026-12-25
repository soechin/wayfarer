# equip

Puts on armor or something else to wear that the player carries, or takes it off, and answers when the server has done it.

## Arguments

| Name | Meaning |
|---|---|
| `item` | Id of what to put on or take off: `iron_helmet`, `elytra`. `minecraft:` in front may be left out |
| `take_off` | `true` to take it off; it is put on when left out |

One piece for each call, so a full set of armor takes four.

## Reply

```
OK worn=iron_helmet uses=165 took_off=leather_helmet
```

```
OK took_off=iron_helmet uses=165
```

| Key | Meaning |
|---|---|
| `worn` | What the player wears now |
| `uses` | How often it can still be used before it breaks; left out for what does not wear out |
| `took_off` | What was taken off, also to make room for `worn`; left out when nothing was |

When the player already wears the best piece of that item, nothing happens, and the reply is the same without `took_off`.

## How it equips

### What can be worn

- Everything that vanilla lets a player wear on the head, the chest, the legs or the feet: armor, elytra, carved pumpkins and heads.
- A shield, which goes into the off hand. What was there comes into the inventory. The player [raises it in a fight](attack.md#the-shield) by themselves, and the other tools leave it down.

### Which piece

- It puts on only what is asked for, also over something better, and does not look for better armor by itself.
- When the player wears one of that item already, it is changed only for a better one.

Of several pieces of that item, the best is the first by this order:

1. One that is not about to break. Diamond, netherite and enchanted pieces with 10 uses or fewer left are kept until they are repaired, which [anvil](anvil.md) does, as `break_block` keeps such tools.
2. The one with the most enchantments. Curses do not count.
3. The one with the most `uses` left, as [get_status](get_status.md) lists them.

A piece that is about to break is put on when there is no other.

### What was worn before

It changes places with the new piece, so this works with a full inventory, too.

Carved pumpkins and heads lie in stacks, and only a single item can change places. When there are several in the stack and the player wears something there, nothing happens, and the error says what to take off first.

### The curse of binding

What has this curse cannot be taken off once it is worn. [get_status](get_status.md#items) lists it as `binding_curse:1`. The tool looks out for it by itself:

- It never puts on a cursed piece. When there is another one without the curse, it takes that.
- When the player wears a cursed piece already, the error says that it stays on.
- In creative mode the curse holds nothing on, so the tool pays no attention to it.

### No screen

- The items move with clicks on the slots of the inventory, which does not open.
- All clicks are sent in the same tick, so that as little as possible comes in between. Nothing gets lost.
- The items move on the screen only when the server has moved them, and the reply comes then.
- While the player has a screen open it waits, for at most 3 seconds.

## Limits

- **Tools and weapons** are not worn either. [break_block](break_block.md) and [place_block](place_block.md) take things in hand by themselves.
- **What is in the off hand** is not put on, as with the other tools, and only a shield is taken off from there.
- **Enchantments** are only counted. Neither their level nor what they are good for matters, as when a mob picks up armor in vanilla.
- **Armor that wears out** stays on until the AI calls the tool again, also when it is about to break. An [event](README.md#events) says so then.
- **Paused right after the call**, once the server has been asked: the items still move. The reason says `which may be done by now`.

## Errors

- `INVALID_ARGUMENT`
  - `item` is missing or not a text, or `take_off` is not `true` or `false`.
  - There is no such item, or it cannot be worn.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NO_ITEM`
  - The player does not carry it; the reason lists what they carry to wear.
  - It is to be taken off, and the player does not wear it; the reason lists what they wear.
- `NOT_ALLOWED`
  - It has the curse of binding, or what the player wears in its place has.
  - Several of it lie in one stack, and the player wears something in its place.
  - The player is in spectator mode.
- `NOT_EQUIPPED`
  - The player had a screen open for 3 seconds.
  - There is no room in the inventory for what is to be taken off.
  - The server did not do it for 5 seconds.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### EquipGameTest

Every reply is exactly as expected. What the player wears and carries is compared on the server and on the client.

Changed:

- A full set of iron armor, piece by piece, one of them used and one outside the hotbar. No screen opens, the mouse stays free, and the keyboard input is back.
- An iron helmet for a leather one, with a full inventory.
- A helmet for the one of three that lasts longest. The next call changes nothing.
- An enchanted helmet, although a plain one lasts longer and another one has more enchantments but is about to break.
- A plain helmet for an enchanted one that is about to break, although there is another one with a curse.
- A helmet taken off.
- A cursed helmet taken off and put on again in creative mode.
- One carved pumpkin of a stack. The others are still there.
- A shield for the torches in the off hand, and taken off again. `place_block` and `eat` work with it there.

Not changed:

- `NO_ITEM`: a helmet that the player does not carry, and boots to take off that they do not wear.
- `NOT_ALLOWED`: a cursed helmet, and a cursed one on the head, both to change and to take off.
- `NOT_ALLOWED`: a stack of carved pumpkins with a helmet on, and anything in spectator mode.
- `INVALID_ARGUMENT`: horse armor, a stick, an item that does not exist, and a `take_off` that is a text.
- `NOT_EQUIPPED`: a helmet to take off with a full inventory.

Waiting and stopping:

- While the inventory is open it waits, and puts on the helmet when it closes. When it stays open, it gives up after 3 seconds.
- When the helmet is gone by the time the inventory closes, the reply says so, and what the player wears stays on.
- When the server ignores the clicks, the reply says so, and the helmet is still in the inventory.
- Pressing B while it waits for the server stops it. The reply says that it may be done by now, and the keyboard input is back.

### Not checked in the game

- Which one it takes of a cursed piece and one without the curse. How it chooses is a rule of its own in `EquipRulesTest`.
