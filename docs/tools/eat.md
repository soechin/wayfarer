# eat

Eats or drinks one thing that the player carries, and answers when the server has confirmed it.

## Arguments

| Name | Meaning |
|---|---|
| `item` | Id of what to eat or drink: `bread`, `milk_bucket`. `minecraft:` in front may be left out |

Which potions the player carries is what [get_status](get_status.md#items) tells with `kind`. When they carry several kinds, `item` has to say which one: `potion[healing]` for `kind=healing`. Without that, the error names them.

```
ERR INVALID_ARGUMENT | you carry several kinds of potion: potion[fire_resistance], potion[healing] | hint=give one of these as item
```

## Reply

```
OK ate=bread food=17 left=3
OK ate=golden_apple food=20 effects=absorption:120s,regeneration:5s left=0
OK ate=milk_bucket food=20 left=0 carry=bucket
```

| Key | Meaning |
|---|---|
| `ate` | What the player ate or drank |
| `food` | Food points now, 0 to 20, as in [get_status](get_status.md) |
| `effects` | The effects that came with it, each with how long it lasts; left out when none came |
| `left` | How many of it the player still carries |
| `carry` | What remains of it, such as `bucket`, `glass_bottle` or `bowl`; left out when nothing does |

## What can be eaten

| | When |
|---|---|
| Most food | With less than 20 food points |
| `golden_apple`, `enchanted_golden_apple`, `honey_bottle` | Any time |
| `milk_bucket` | Any time. It ends all effects, good and bad ones |
| `potion` | Any time, unless it is harmful |

### What is refused

The tool reads from the item which effects it can give, and refuses it when one of them is harmful, even if that is only a matter of luck:

- `spider_eye`, `poisonous_potato` and `pufferfish` can poison the player.
- Harmful potions, such as poison, weakness and slowness. The turtle master counts as one, because it also slows the player down.
- `ominous_bottle` brings a raid to the next village.
- `suspicious_stew` does not show its effect, and that can be poison.
- `chorus_fruit` teleports the player to a random place nearby.

### What is worth it

`rotten_flesh` and raw `chicken` can give the effect hunger, but are not refused. In its 30 seconds hunger costs less than one food point, and they give 4 and 2. The reply says whether it came.

## How it eats

- The player stands still until it is eaten. For most things that takes 1.6 seconds, for honey 2.
- The food is taken in hand from anywhere in the inventory, and changes places with what was there. The off hand is not used.
- It does not matter what the player looks at: no chest opens, and no animal is fed.
- It eats exactly one. The key is let go as soon as the server has confirmed it.
- While the player has a [screen with items](README.md#while-a-screen-is-open) open and the food is outside the hotbar it waits, for at most 3 seconds. A screen that opens during the meal does not matter, unless it stops the whole game, as the menu of Esc does in singleplayer. That ends the meal. Nothing is lost then.
- When the player pauses the AI, or the AI cancels the call, the key is let go at once. Nothing is eaten, and nothing is lost.

## Limits

- **No choice of food**: the AI says what to eat.
- **Creative mode** is refused. The player does not get hungry there, and nothing is used up that would show that it was eaten.
- **Splash and lingering potions** are thrown and not drunk, so this tool does not take them.
- **Cake** is a block and cannot be eaten from the hand.
- **A pause in the very moment** in which the server finishes the meal: it is eaten, but the reply says `PAUSED`.

## Errors

- `INVALID_ARGUMENT`
  - `item` is missing or not a text.
  - There is no such item, or it is nothing to eat or drink.
  - The player carries several kinds of this potion.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NO_ITEM`: the player does not carry it, or no longer does. The reason lists what they carry to eat or drink, without what is refused.
- `NOT_ALLOWED`
  - It is [refused](#what-is-refused).
  - The player is not hungry, and it cannot be eaten any time.
  - The player is in creative or spectator mode.
- `NOT_EATEN`
  - The player had a [screen with items](README.md#while-a-screen-is-open) open and the food was outside the hotbar, or they were using something else, for 3 seconds.
  - The player took something else in hand or opened the pause menu during the meal.
  - The server did not confirm it for 5 seconds after it should have been eaten, or gave it back in the end, as one with a plugin can.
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

### EatGameTest

On a platform at y=250, on easy difficulty and without mobs. Every reply is exactly as expected.

Eaten:

- Bread from outside the hotbar, with a chest in front of the player, and another one right after it. No screen opens, the mouse stays free, the keyboard input is back, and no third one is eaten.
- A golden apple with 20 food points.
- Rotten flesh. The reply says whether hunger came.
- Milk, which ends an effect and leaves a bucket.
- One of two bottles of honey.
- One of two kinds of potion. When it is not said which one, the error names both.
- Bread while the inventory opens in the middle of it, and another one while it stays open.
- Bread that the player at the keyboard has begun to eat, right after another one. They let go of the key, and it is eaten all the same.

Refused:

- `NOT_ALLOWED`: bread with 20 food points.
- `NOT_ALLOWED`: each item named under [What is refused](#what-is-refused), and of the potions the one of harming.
- `NOT_ALLOWED`: anything in creative and in spectator mode.
- `NO_ITEM`: bread that the player does not carry. The error lists the apple, and not the spider eye.
- `INVALID_ARGUMENT`: a stick, and an item that does not exist.
- With something to eat, the error of [use](use.md) says to call `eat`.

Stopped:

- Pressing B in the middle of it: the player lets go of the key at once, on the server too. Nothing is eaten afterwards, and the keyboard input is back.
- Cancelling while the inventory is open, in the middle of it and at the first bite: the same.
- `NOT_EATEN`: the player takes something else in hand, or takes the last bread in the off hand, or the inventory stays open.
- `NOT_EATEN`: the server does not let the player eat, from the first bite on or only at the end. The key is let go.

### Not checked in the game

- Harmful effects of modded food. They are read in the same way as those of vanilla.
