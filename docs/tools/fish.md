# fish

Fishes with a fishing rod that the player carries: casts into water within reach of a cast, waits for a bite, reels in, and goes on until there are enough catches. It answers what the server has confirmed as caught. The player stands still all the time.

## Arguments

| Name | Meaning |
|---|---|
| `count` | How many catches, from 1 to 64; one if left out |

## Reply

```
OK caught=3 uses=61
- cod n=2
- salmon
```

```
OK caught=2 uses=5 stopped=no_rod hint="repair it with anvil, or craft one from 3 stick and 2 string, then call fish again"
- cod
- leather pos=3,62,-8
```

| Key | Meaning |
|---|---|
| `caught` | How many catches. Several of an item that come at once, such as 10 `ink_sac`, are one |
| `uses` | How often the rod in hand can still be used; left out when it does not wear out |
| `treasure` | Only as `treasure=false`: there is no [treasure](#treasure) where the line was last |
| `stopped` | Why it ended before there were `count` catches; left out otherwise |

There is one line for each kind that the player has got, written as in [get_status](get_status.md#items), also with the enchantments of a book or a bow. What the player has not got has a line of its own:

| Key | Meaning |
|---|---|
| `pos` | The catch did not get to the player and is there |
| `lost=true` | It is gone, for example in lava, or somebody else picked it up |
| `coming=true` | Only in an error: it was still on its way to the player when the call ended. [get_status](get_status.md) tells whether they have it |

Values of `stopped`, each with a `hint` that says what to do. None of them is an error, and `caught` can be 0 with `time_up`:

| Value | Meaning | What to do |
|---|---|---|
| `time_up` | It was time to answer | Call `fish` again |
| `event` | Something has happened [to another player](README.md#when-something-happens-to-another-player). The line comes in at once | Decide about that, then call `fish` again |
| `inventory_full` | No inventory slot is empty | [drop](drop.md) or store something |
| `no_rod` | No rod is left that may be used | Repair one, or craft one from 3 `stick` and 2 `string` |

## Where the player can fish

- The player stands on something or rides, with their head above water.
- The water is at most 12 blocks away, to the side and down, and no higher than their eyes. It is a source, not flowing, with air above it.
- The nearest water is taken, with [treasure](#treasure) before any other, for which both of these hold, whatever chance does to the speed of the cast:
  - The bobber gets into it, past everything that is in between. That includes water that flows or has lower water beside it, because it carries the bobber along.
  - A catch gets from there to the player. It comes flying in an arc, and a high bank holds it back. On level ground, so does one that is more than 9 blocks away.
- So the best place is right at the edge of the water and not high above it. Two blocks above a pond that is only two blocks wide, there is no such water one step behind the edge.

### Treasure

Treasure, such as an enchanted book, a bow or a `name_tag`, comes up now and then, but only from open water. The bobber has to be in the middle of 5 by 5 blocks

- of still water that is 3 blocks deep. Vanilla asks for 2, but looks again when the bite has pulled the bobber down.
- with nothing but air or lily pads for 2 blocks above it.

Everywhere else there are only fish and things such as leather and string, and the reply says `treasure=false`. To find treasure, go to a lake, a wide river or the sea.

## The rod

- Of the rods that the player carries, it takes the one with the most enchantments. Of equal ones it takes the one in hand, then the first.
- A rod is not used until it breaks: its last 5 uses stay, because a mob that gets in the way takes as many. One with enchantments keeps its last 10 uses for a repair, as with other tools.
- When a rod is used up, it goes on with the next one.
- A catch takes one use, or two in water that is one block deep, where the bite pulls the bobber to the bottom. A line that comes in without one takes none, or two when the bobber lies on a block.
- A rod in the off hand is not used. A line that was cast with it comes in with one from the inventory.

## How it fishes

- The rod can be anywhere in the inventory. It is swapped with what is in the hand and stays there.
- What the player looks at does not matter: no chest opens.
- A bite takes 6 to 34 seconds, less in rain and with Lure, and more without open sky above the water. The player reels in as soon as the server tells of it.
- It then waits until the catch is in the inventory, or lies somewhere, before it casts again. A player who rides has it at once.
- When there is a line in the water already, it is used. It comes in with the rod that would be taken for a cast.
- When the player takes something else in hand, the line is gone. With a rod in the off hand it stays, and to reel in, the tool takes one in hand again.
- **Time**: a call takes at most 140 seconds, so that the AI gets its answer. After 2 minutes there is no new cast, and a line that is still out comes in 8 seconds later.
- **When it is stopped**, because the player pauses the AI, a mob attacks or the AI cancels the call, the line stays out, and the next call uses it. In a fight the player takes a weapon in hand, so there it is gone. The error tells what was caught until then:

```
ERR PAUSED | the user paused you while fishing; caught so far: cod n=2, salmon | hint=call get_status until it no longer says paused=true, then go on
```

## Limits

- **It does not walk**, neither to the water nor to a catch that has `pos`.
- **Mobs in the way** are not seen before the cast. When the bobber catches one, the line comes in and the call ends. That takes up to 5 uses of the rod.
- **A slot has to be empty**, also when the player carries a stack of cod that has room.
- **Somebody else's item** that falls next to the bobber in the moment of a catch can be taken for it. So can something else that the player picks up then.

## Errors

- `INVALID_ARGUMENT`: `count` is not a whole number from 1 to 64.
- `NOT_IN_WORLD`: no world is open, or the player left it meanwhile.
- `NO_ITEM`: the player carries no rod, or only ones that are about to break.
- `CANNOT_REACH`
  - The player does not stand on anything, or is under water.
  - There is no water in reach. The hint says how to find some.
  - There is, but the bobber may miss it, or its bank may hold back the catch. The error names the nearest.
- `NOT_CAUGHT`
  - No inventory slot is empty.
  - The bobber landed on a block. The error says where.
  - The bobber caught a mob or an item. The error says what it is and where.
  - The bobber is gone, for example because the player took something else in hand.
  - The player had a [screen with items](README.md#while-a-screen-is-open) open and the rod was outside the hotbar, or they were using something else, for 3 seconds.
  - The server did not answer the click for 5 seconds.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `NOT_ALLOWED`: the player is in spectator mode.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

An error that comes after a catch tells what was caught so far.

## Tests

### FishGameTest

On a platform at y=250 with a pond four blocks in front of the player, and without mobs. The test decides what is caught and, except once, has the server let something bite soon or never. Every reply is exactly as expected.

Caught:

- Three catches of two kinds, with the rod outside the hotbar and a chest in front of the player. No screen opens, the mouse stays free, the line is in afterwards, and the keyboard input is back.
- In the same pond when it is one block deep: the reply says `treasure=false`. In both cases the server is asked whether it agrees.
- In that shallow pond when its nearest row flows: the bobber lands farther out, and the player gets the catch.
- 10 ink sacs at once, with a bite that comes when chance brings it.
- With an enchanted rod that has 10 uses left and a plain one that has 6: the plain one catches one, and the reply says `stopped=no_rod`.
- With a damaged helmet with mending in the inventory and a shield in the off hand: the shield stays there until something bites, the catch [repairs the helmet](README.md#repairing-with-experience), and both are back in their places.
- With one empty slot: `stopped=inventory_full` after one catch.
- With a wall that rises between the player and the water after the cast: the reply says where the catch lies.
- From a boat, in which the client never sees the catch fly.
- With a rod in the off hand and an ender pearl that the player takes in hand while the line is out: the line comes in, and the pearl is still there.

Refused:

- `NO_ITEM`: no rod, and only rods that are about to break.
- `INVALID_ARGUMENT`: 65 catches.
- `CANNOT_REACH`: no water around, a wall in front of it, and a player under water.
- `NOT_CAUGHT`: no empty slot.
- `NOT_ALLOWED`: spectator mode.
- With a fishing rod, the error of [use](use.md) says to call `fish`.

Stopped:

- `NOT_CAUGHT`: the pond gets a lid of glass while the bobber flies, and a cow appears in front of the bobber. The errors say where they are, and the line is in afterwards. The cow takes 5 of the 6 uses of the rod, which does not break.
- Pressing B after the first catch: the error tells of it, and the keyboard input is back. The next call uses the line that is still out.
- Pressing B while a catch flies: the error says `coming=true`, and the player gets it.
- `NOT_CAUGHT`: the player takes something else in hand, or the inventory stays open with the rod outside the hotbar.
- When nothing bites, the answer `stopped=time_up` comes in time, and the line is in.

### Not checked in the game

- `lost=true`, which only a unit test checks.
- A mob that attacks while the player fishes.
- Water at other distances and heights. While the tool was made, 588 catches were tried once, from rivers and ponds of 2 to 12 blocks, with the player up to 7 blocks above the water: 581 got to the player, and the reply said of the other 7 where they were.
- Riding anything but a boat. 96 catches were tried once, from boats, horses, a strider and a happy ghast: all got to the player.
- Treasure that chance brings.
