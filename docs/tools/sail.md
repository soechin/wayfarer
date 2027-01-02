# sail

Takes the player over water in a boat that they carry, and answers on the other shore, or on the water after a part of a long way.

[goto](goto.md) never leads into water and [make_path](make_path.md) builds a bridge. Neither takes a boat; that is up to this tool alone.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `z` | Whole numbers: where the player wants to get to, on land or on the water. The height does not matter |

## Reply

On the shore, with the boat in the inventory again:

```
OK pos=7,63,15 left=4 hint="call goto with the same target to go the rest of the way on foot; when water is in the way again, call sail again"
got
- oak_boat n=1
```

On the water, after a part of the way:

```
OK pos=128,62,-7 left=372 riding=oak_boat hint="call sail again with the same target to go on from there"
```

On the shore, without the boat:

```
OK pos=7,64,15 left=4 left_boat="oak_boat at 6,62,13" why="this bank is too high to pick it up from; it stays on the water until you call sail again" hint="call goto with the same target to go the rest of the way on foot; when water is in the way again, call sail again"
```

| Key | Meaning |
|---|---|
| `pos` | The block in which the player's feet are now |
| `left` | About how many steps it still is from there to the target, one block to a side each. Left out when they are there |
| `riding` | The boat in which they still sit. Left out when they have got out |
| `stopped` | `event` when something has happened [to another player](README.md#when-something-happens-to-another-player), so that the trip ended on the way. The player stays in the boat, and rows on first to where nobody shoots at them. Left out otherwise |
| `left_boat`, `why` | The boat that they have left behind, where it is, and [the reason](#which-boat) |

`got` and `drops` are as with [everything that is picked up](README.md#picking-up-what-drops).

## How it goes

1. **To the water.** The player walks there as [goto](goto.md) does, but opens no doors and does not sprint. Of all places from which they reach the water, it takes the one from which they are at the target the soonest. It is at most 64 blocks away, and no more than 30 seconds to walk. They reach the water from up to 2 blocks above it, and only from where nothing is in front of them, such as sugar cane: vanilla would put the boat down there, on land. Nor is there anything on the water where the boat comes, such as a lily pad or a mob, because vanilla puts none there then. Whoever is in the water already comes up and does all of it from there, and whoever is in the air comes down first. As with `goto`, a player who has [stepped aside](README.md#dodging), such as from an arrow, and does not get back to the route looks for the way again from where they are.
2. **Onto the water.** They put the boat onto the water with one click and get in with another. There is never a second click for either, so there is never a second boat. When they have stepped aside before a click, they first go back to the place from which they reach the water.
3. **Over the water**, see [below](#the-way-over-the-water).
4. **Ashore.** The boat pushes against the shore until it rests, and the player gets out to that side. The ground there has room for the body and nothing that hurts, and is at most 1 block higher than the water. On a bank that is a whole block higher, vanilla puts them on top of the boat instead, and they jump onto the bank from there, for which there has to be room above the boat, too. They get out onto it when the boat is within 0.2 blocks of touching the bank, because one jump does not take them farther. They also wait up to 24 ticks for the boat to begin to sink as it bobs: when it rises meanwhile, they sink into it and cannot jump. Whoever falls into the water, because something has pushed them, ends the call with `STUCK`, and the next one begins with getting into the boat again.
5. **The boat along.** On a bank a whole block higher than the water they leave the boat where it is, because nobody picks up from there what floats, and nobody gets back up there from the water. Otherwise they break it with what they have in hand and pick it up. In place of a spear they take something else in hand, or nothing, because a boat forgets the hits of most spears faster than they come (vanilla). In the water it floats away as an item, so they swim after it, up to 10 blocks and around corners, and then come ashore again. They also swim to the boat first when they cannot hit it from the shore, such as through sugar cane.

A player who sits in a boat already begins with step 3. When the boat is on no water that carries it, they only get out of it and take it along.

A target on the water is reached when the boat rests there. The player stays in it.

### Which boat

| Boat | |
|---|---|
| Any boat, chest boat or raft that the player carries | It is taken |
| The one that `sail` has put onto the water last, where it is not picked up yet, as after a pause or beside a high bank | It is taken, when they get to it on foot, or it is within reach of where they swim, and it has a free seat: one with a chest has a single one, any other has two |
| The one in which the player sits, whoever has put it there | It is rowed. When a call ends before they could take it along, as with a pause, the next one takes it, too |
| Any other | It is left alone, because it may be somebody else's |

When they have got out, they leave the boat there and say why, if:

- `somebody else sits in it`, such as a pig.
- `there may be something in its chest`: it has a chest, and `sail` has not put it there itself. To break it would spill what is in it.
- `there is no room for it in the inventory`.
- `this bank is too high to pick it up from; it stays on the water until you call sail again`. Lowering the bank beside the boat to the height of the water with [break_block](break_block.md) and calling `sail` again gets it back.
- It did not break within 5 seconds.

## The way over the water

A search over the corners of blocks, choosing the way with which the player is at the target the soonest, with the rest of it on foot in a straight line. So it leads around islands and out of bends, and to the shore from which that is the least. A* tries at most 25,000 corners. On open sea that is fewer than are loaded. What lies beyond is then as unknown as what is not loaded: the boat goes toward the target as far as the search got, and the way is [looked for again](#far-targets) from there.

- **A boat goes on** still water that is at least 2 blocks wide each way, with 2 blocks of room above it.
- **It keeps out of** water that flows, still water right beside lower water, which pulls a boat along as well, falls, bubble columns, of which those over magma pull a boat down, [geysers](goto.md#out-of-water), and of what is not loaded. Where one of them is near, the player rows so that the boat would come to rest before it if they let go of the keys. A boat that is in one already, such as at the edge of a current or under a low branch, they row out of it.
- **It is only stopped by** land, ice, whatever is built, and other boats.
- **Lily pads** it pushes away once it floats, as in vanilla. That takes time, so a way around them that is up to 4 blocks longer is taken.
- **A shore where they keep the boat** is the better one when it is up to about 16 blocks away along the bank from one that is too high for that. A new boat would cost them about 6 seconds, for two logs by hand.
- **To a shore that the player also gets to on foot** they go by boat only when that is quicker. Besides the way, a boat costs them about 4 seconds (measured) to put it onto the water, to turn it, to get out and to take it along.

### Rowing

In every tick the player presses the keys with which the boat, when it is let go after that, comes to rest the nearest to the point ahead. That is calculated with what vanilla does in `AbstractBoat`: forward adds 0.04 blocks a tick, a key to the side turns it by 1 degree more each tick, and water takes 10% of both. A boat gets to 8 blocks a second, and glides 3.6 blocks on without a key.

### Far targets

- One call goes about 128 blocks over the water, twice as far as `goto` on land, which takes about 17 seconds. It ends on the water then, with `riding`, at the first place that is nearer to the target than the player was when it began.
- **While something shoots at the player** that they cannot fight, such as a guardian below them, the call does not end there, where the boat would lie still, but goes on until nothing does.
- **Where no more is loaded** or the search has gone no farther, the boat goes as far as is known, looks for the way again every second, and ends there when it has not loaded within 3 seconds.
- **On land they get out only when that is nearer** to the target than where they began. Who sits in the boat already gets out at any shore, if none is nearer.
- After 89 seconds a call ends on the water at the latest, so that there is always time to get out and to take the boat along.

Between two calls the player sits in the boat, which lies still.

## While the player sits in a boat

- [get_status](get_status.md) says `riding=oak_boat`.
- `goto` and all other tools that walk refuse with `you sit in a boat`, and so do those that place blocks, because the player would get off. Their hint is to call `sail` with a place on land.
- What works from where they sit works as ever, such as [break_block](break_block.md), [attack](attack.md), [eat](eat.md) and [fish](fish.md).
- **When a mob attacks while they row**, they row on, because nothing in the water is as fast as a boat. No fight begins, unless the boat has not got any farther for 1.5 seconds, or is at the shore, where a creeper would wait for them.
- **At any other time** they [fight back](README.md#fighting-back) against what they can hit from the boat, and stay in it. With what they cannot hit, such as a skeleton on the shore or a guardian below them, no fight begins, so that the AI can call `sail` at once. An event says `attacked by=skeleton fought=false`.
- Against arrows they raise the [shield in their off hand](README.md#dodging) while the boat lies still, and do not step aside. While they row they go on and may be hit: in vanilla nobody uses an item with their hands on the oars, and to stop for every arrow would keep them in reach for longer.

## Errors

- `INVALID_ARGUMENT`: `x` or `z` is missing or not a whole number.
- `NOT_IN_WORLD`: the player is not in a world, or left it on the way.
- `NO_ITEM`: they carry no boat, or no longer carry it once they are at the water. When the one that `sail` has put onto the water still floats somewhere, the reason says where, and why it is of no use, such as that they do not get to it or that somebody else sits in it.
- `NO_PATH`
  - No water was found that they can walk to and that carries a boat. The hint is `goto` to a place beside such water, and [make_path](make_path.md) when there is none.
  - No way over the water was found that takes them nearer to the target and is quicker than to walk. The hint is `goto`, and [make_path](make_path.md) when that finds no way.
  - All banks nearer to the target than the player are 2 blocks or more higher than the water, or have no room above them: the reason says so. The hint is the same.
  - They sit in a boat, and no shore was found where they can get out, for the same reason. The hint is to lower a bank within reach with `break_block`, which works from the boat, and to go to one first when there is none.
  - They have stepped aside on the way to the water, and no way leads there any more. The hint is to call `sail` again, which looks for other water.
  - They cannot walk at all, as with [goto](goto.md#errors), or the target is beyond the border of the world.
- `STUCK`
  - The boat was broken, or something took the player out of it.
  - The boat got no farther for 3 seconds, twice in a row, with another way looked for in between, or no way leads on any more.
  - A click on the water or on the boat did nothing within 5 seconds, or none was possible for 3 seconds. The reason names what was in the way, such as a mob that has got to where the boat would come.
  - Somebody else was quicker to sit down in the boat, and it has no free seat. They do not click on it then, because that would open the chest of one that has any.
  - The walk to the water stopped, as with `goto`.
  - They did not get from the top of the boat onto a high bank within 2.5 seconds. The reason says where the boat is.
  - The AI cancelled the call. It does not see this reply.
- `PAUSED`: the player paused the AI. The reason says where they are, and whether they sit in the boat, it lies on the water, or it is an item that they have not picked up yet. The next call goes on from there. When the boat [has to stay](#which-boat), the reason says why. The next call does not know a boat that is an item by then. The player picks it up with `goto` when it is on land. In the water it is lost, unless it floats to them.
- `ATTACKED`: a mob [attacked](README.md#fighting-back), but not while they rowed.
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Limits

- It does not get out onto a bank that is 2 blocks or more higher than the water, and brings no boat along from one that is 1 block higher.
- The way on foot behind a shore is not looked at. When a mountain is there, another shore can be the better one.
- It does not go through canals that are 1 block wide, over water that flows, or under what is lower than 2 blocks above the water. A boat on ice, on which it is faster, is not used either.
- The player walks to water at most 64 blocks away, and only on ways that are open.
- Mobs that sit down in the boat ride along. The player does not chase them out.

## Tests

### SailGameTest

On water that is drawn for each scenario, high above the ground. In all of them the reply says where the player is, and they have the boat again unless it says otherwise.

- Over a straight river 12 blocks wide. On the other side the same call says that there is no way that is nearer.
- Around an island with banks two blocks high, which is too high to get out.
- Out of a bend whose way leads away from the target first.
- With a chest boat and with a raft, from a bank one block higher than the water.
- To a shore with sugar cane, through which nobody can hit the boat, and back from there.
- From a bank with lily pads in front of it, but for one end, and through a row of them across the river.
- From beside a cow that is in the water where they would come to it the soonest.
- From the water, in which the player swims, and from 5 blocks below the surface.
- From a boat in which the player sits already. `get_status` says `riding` meanwhile.
- From under a low branch, where no boat goes by itself.
- They leave a boat with a chest that was not theirs, one with a pig in it, and one for which there is no room.
- Out of a boat that stands on land.
- With a wooden spear in hand: they have the boat again all the same.
- To a target on the water, where they stay in the boat.
- To a target on still water that pulls a boat into a gap in the bank: they do not stay there, and get out beside it.
- To a far target in two calls, with `riding` and `left` after the first. With a skeleton that aims at them where the first one ended, a single call takes them ashore.

### SailHighBanksGameTest

Over a river 12 blocks wide whose banks are all one block higher than the water. The boat stays on the water, and the reply says where and why, unless it says otherwise.

- There, and back in the same boat, with a boat, a chest boat and a raft.
- From six places so near to the bank that the boat still bobs when they get there. Their first jump takes them onto the bank.
- `PAUSED` on top of the boat, before they jump. The next call takes them onto the bank.
- `STUCK` when something has taken them into the water before they jump. The next call takes them onto the bank.
- After `break_block` has lowered the bank beside the boat, the next call takes the boat along.

### SailStopsGameTest

- `NO_ITEM` without a boat, also when somebody else's lies beside the player.
- `NO_PATH` without water.
- `STUCK` when a cow gets to where the boat would come while they walk there: the reason names it.
- `NO_ITEM` when they no longer carry the boat once they are at the water.
- `NO_PATH` when the banks are two blocks higher than the water, on foot and in the boat: the reason says how high the ground may be. After `break_block` has lowered the bank by two blocks from the boat, the same call takes them ashore.
- `PAUSED` on the water. The player stays in the boat and has the keyboard back. `goto` and `place_block` say that they sit in a boat. The same call then goes on.
- Something takes the boat back again and again on the way to a shore: after 89 seconds the player still sits in it, and the reply says `riding`. The next call takes them ashore.
- `PAUSED` right after they have got out. The next call takes the boat along, also one in which they sat already at first. Of a boat with a chest that was not theirs the reply says why it stays there.
- `PAUSED` while the broken boat floats as an item: the reply says where.
- `NO_ITEM` when their boat floats in the middle of the river and they do not sit in it: the reply says where it is.
- `STUCK` when a pig sits down in their boat with a chest while they walk there, and `NO_ITEM` for the next call. No chest opens.
- `STUCK` when the boat is gone.
- A mob hits them while they row: they row on and get ashore.
- A mob hits them in the boat while the AI thinks: they kill it, and still sit in the boat.
- Three arrows from the shore while the AI thinks: the shield takes them, and no fight begins.

### Not checked in the game

- Bubble columns, falls and what is not loaded. How the boat keeps away from them is checked by the [unit tests](../unit-tests/sailing.md), with the same calculation as in the game.
- A server that does not allow boats.
