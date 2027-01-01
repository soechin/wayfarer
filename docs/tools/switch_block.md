# switch_block

Opens and closes doors, trapdoors and fence gates, switches levers, presses buttons, and sets repeaters, comparators and daylight detectors that the player can see and reach, and answers when the server has confirmed it. When the block is too far away or behind something, they first [walk to where they reach it](README.md#getting-within-reach).

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: the block to switch. Either half of a door will do |
| `state` | What it shall be, see below |

| Block | `state` | When it is left out |
|---|---|---|
| Doors, trapdoors, fence gates | `open` or `closed` | An error, which says what it is now |
| Levers | `on` or `off` | The lever changes from what it is now |
| Buttons | `on` | The same as `on` |
| Repeaters | `1`, `2`, `3` or `4`: the delay, in steps of 2 game ticks | An error, as for a door |
| Comparators | `compare` or `subtract` | An error, as for a door |
| Daylight detectors | `day` or `night`: when they give a signal | An error, as for a door |

A door has to be told, because the same call made twice would close it again. The same goes for what has an error in the last column.

## Reply

```
OK block=oak_door pos=12,64,-5 state=open
OK block=lever pos=3,65,8 state=on changed=false
```

| Key | Meaning |
|---|---|
| `block` | Id of the block, without `minecraft:` |
| `pos` | Where it is |
| `state` | What it is now, as the server has confirmed it |
| `changed` | `false` when it was in that state already, and nothing was clicked; left out otherwise |
| `you` | The block in which the player's feet are now; only there when that has changed, as after a trapdoor opened under them |

When something came off the block, the player [picks it up](README.md#picking-up-what-drops) and goes back, and the reply tells of it:

```
OK block=oak_trapdoor pos=12,66,-5 state=open
got
- lantern n=1
```

## How it switches

- The player looks at the block, clicks on it and stands still.
- It does not matter what they have in hand, and nothing of it is used: vanilla asks the block first, and the item only when the block does nothing. So a door opens with a block in hand, and an axe does not scrape a copper door.
- When a mob is in front of the block, the player clicks on a part of it that shows beside the mob, up to its very edge.
- While something is in the way it waits, for at most 3 seconds: a mob that hides all of the block, or an item in use, such as a shield.
- Before the click it looks at the block again in every tick. When somebody else has opened the door by then, it does not close it again.
- The client changes most blocks by itself first, and the server can undo that. So it answers only when the server has.

### Repeaters

- One click makes the delay one step longer, and after 4 comes 1. So it can take up to 3 clicks, and it waits for the server after each.
- When it is stopped in between, the repeater stays at the delay it has got to. The error then says so, such as `; repeater went from 1 to 2 before that`.

### Buttons

- A button goes off by itself, one of stone after 1 second and one of wood after 1.5 (vanilla).
- While it is on, a click does nothing in vanilla. Then the reply has `changed=false`, and what the button works was set off before and not again.

### What comes off

- An open trapdoor holds nothing up: a torch or a rail on it comes off, and so does a lantern that hangs from it. The same goes for a torch or a ladder on the side of a door or trapdoor, whichever way that turns.
- The player picks it up. They do not put it back.
- Sand and gravel on a trapdoor stay on it. What floats beside the block, as world generation leaves it, falls. The reply does not tell of that, unless it breaks and drops as an item.

### What it works elsewhere

The reply tells only of the block itself. What a lever or button does to other blocks, such as an iron door or a lamp, is not told: that can be far away and come later. [inspect_area](inspect_area.md) tells the states of blocks.

## What it does not do

- **Iron doors and iron trapdoors** do not open by hand. They take a redstone signal, such as from a button, a lever or a pressure plate beside them. When one is in the wanted state already, that is no error. The hint names what gets the AI through: [goto](goto.md#pressure-plates) over a pressure plate of wood or stone right in front of the door, otherwise a lever, which it can place itself. A button is off again before the next call of the AI.
- **It does not drop the player**: a trapdoor or gate under them stays closed when they would fall 4 blocks or more, or into something harmful, by the same rule as for [the block underfoot](break_block.md#the-block-underfoot). A fall that is safe is allowed, and the reply comes when they have landed, or after 2 seconds if they float.
- **It lets nothing fall on the player**: a block stays as it is when gravel, sand or the like floats beside it and would come down on them, or give way under them, by the same rules as for [break_block](break_block.md#what-it-leaves-alone). Closing is no different from opening.
- **Other blocks** that a click changes, such as note blocks and bells. For what changes with an item, there is [use](use.md).

## Limits

- **Going through**: [goto](goto.md#opening-doors) opens doors on its way in the same way and closes them again, but walks through a fence gate only when it is open.
- **What a lever or button sets off** is not checked before, such as a trap.
- **Water and lava**: that something comes off the block and lets them flow is not checked before.
- **Right at the hinge** of a trapdoor in the upper half of its block, the open trapdoor would still hold the player. It counts as a fall all the same.
- **Paused right after the click**, before the server has answered: the block still switches. The error then says that there was a click.

## Errors

- `INVALID_ARGUMENT`
  - `x`, `y` or `z` is missing or not a whole number, or `state` is not a text.
  - `state` is missing, and the block is no lever or button.
  - The block does not take that `state`. The hint says which it takes.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `CANNOT_REACH`
  - The player does not [get within reach](README.md#getting-within-reach) of the block, or something is in front of it from everywhere near.
  - There is nothing to switch at that position. The error says what is there.
- `NOT_ALLOWED`
  - The door or trapdoor does not open by hand.
  - The player would fall, or something would fall on them.
  - The player is in spectator mode, or in adventure mode for repeaters, comparators and daylight detectors.
- `NOT_SWITCHED`
  - The player used an item, or something was in the way, such as a mob, for 3 seconds.
  - The server undid it or did not do it. The error says what is there now.
  - The server did not answer for 5 seconds.
  - The player respawned or changed dimension before the server confirmed it.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### SwitchBlockGameTest

On a platform at y=250. Every reply is exactly as expected, and the block is compared on the server.

Switched:

- A door, opened at its lower half and closed at its upper one. Both halves change.
- A trapdoor and a fence gate, opened and closed.
- All of these with cobblestone in hand, which is still there afterwards, and a rusty copper door with an axe in hand, which leaves the rust on it.
- A gate in a wall across the platform, and then a door. `goto` gets through each of them afterwards.
- A door, while the inventory is open.
- An open gate with a cow in it, of which only the edge shows beside the cow.
- A lever, on and off, without a state.
- A button. A lamp beside it, which changes with each signal, is lit, and the button goes off by itself.
- A repeater from 1 to 4 and back to 1, a comparator, and a daylight detector.
- A repeater to 4 that somebody else sets to 4 after the first click.
- A trapdoor under the player, 2 blocks above a floor. The reply comes when they stand on it and says where that is, also with Slow Falling.
- A trapdoor with a lantern below, and one with a torch on it. The player has got both, and stands where they stood.

Left as it is, with `changed=false`:

- A door that is open, a lever and a button that are on, a repeater with the right delay, and an iron door that a lever has opened.
- A door that somebody else opens while a villager is in the way.

Refused:

- `NOT_ALLOWED`: an iron door and an iron trapdoor. The cobblestone in hand is not placed against them.
- `NOT_ALLOWED`: a trapdoor under the player with nothing below, where the body touches the open trapdoor.
- `NOT_ALLOWED`: a trapdoor beside gravel that floats above the player, to open and to close.
- `NOT_ALLOWED`: a door in spectator mode, and a repeater in adventure mode.
- `INVALID_ARGUMENT`: a door without a state.
- `CANNOT_REACH`: stone. To a lever that is too far away and to a trapdoor behind a stone the player walks.

Waiting and stopping:

- `NOT_SWITCHED`: a villager stays in front for 3 seconds. The door is still closed.
- `NOT_SWITCHED`: the server undoes it.
- Pressing B after the first of three clicks on a repeater, or a stone that comes in front of it then. The error says that it went from 1 to 2.
- Pressing B while a villager is in the way stops it, and the gate stays closed.
- Pressing B right after the click: the reply either has the new state or says that there was a click. The gate is open on the server, and the keyboard input is back.

### Not checked in the game

- A server that does not answer. When it gives up is a rule of its own in `ClickProgressTest`.
- A button that takes the player to another dimension or kills them.
