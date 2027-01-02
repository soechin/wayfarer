# pen_animal

Brings one animal into a pen on a lead. The player goes to the nearest grown one of the kind, puts it on the lead, leads it in through a fence gate, closes that, takes the lead off and picks it up, goes out and closes the gate again. It answers when the animal really is in the pen and the gate is closed, and says who else got out meanwhile.

## Arguments

| Name | Meaning |
|---|---|
| `kind` | Id of the kind of animal, such as `cow` |
| `x`, `y`, `z` | Whole numbers: any place inside of the pen, right above the ground |

## Reply

```
OK penned=cow pos=-2,64,9 gate=0,64,5 animals=3 you=0,64,4
```

```
OK penned=sheep pos=1,64,7 gate=0,64,5 animals=2 you=0,64,4
escaped
- chicken pos=5,64,-2
```

| Key | Meaning |
|---|---|
| `penned` | The kind of animal |
| `pos` | Where it is now |
| `gate` | The gate that the player went through. It is closed |
| `animals` | How many animals are in the pen now |
| `lead_lies` | Where the lead lies when the player has not got it back, for example because the inventory is full; left out otherwise |
| `you` | The block in which the player's feet are now, in front of the gate |

`escaped` lists the animals that have been in the pen since the call began and are somewhere else now. The player does not go after them. A new call for their kind brings them back.

## Which animal

- The nearest one that is grown and at most 32 blocks away.
- Passed over are young ones, tame ones, those on a lead, those in this pen already, those that are cut off from the player, as in another pen, and mobs that nobody can put on a lead, such as villagers. When no other is left, the error counts them by why. It does so for the nearer ones, too, when the next one is too far away.
- An animal is cut off when it gets to the player neither from where it stands nor with one step to the side, down included. So a pig in a hollow that is only one block high is not, when it can step out of there.
- When the player already holds the lead of one of the kind, that is the one.
- Kinds that are wider than 1 block do not fit through a gate and are refused, such as horses, donkeys, mules, camels and polar bears.

## Which pen

- It is what an animal can walk to from `x`, `y`, `z` while all gates are closed. Something higher than a jump has to be all around it, such as a fence, and it has at most 1024 places to stand.
- A carpet on the fence is no gap. A player can hop over the fence there, but an animal never looks for a way onto a fence, a wall or a gate.
- It has a fence gate with a place to stand on both sides of it at the same height. A dirt path, which is a little lower, will do. With several, it takes the nearest one from which there is a way, or the one that is open.
- An animal on a slack lead stays up to 4 blocks behind the player. So the pen has to go at least 4 blocks straight in behind the gate, or 3 with 2 blocks to the side. In a smaller one the animal would stop in the gate. The player has to get to that place, so it is not in water and not on a hopper.
- The gate can be anywhere in a side of the pen, also right in a corner. In front of it, the animal needs about 4 blocks of open ground, see [Limits](#limits).

## How it goes

- The player walks on ways that [goto](goto.md) would take, too, and waits whenever the lead gets taut. When the animal does not come for 3 seconds, they go back to it, up to 3 times in a walk of at most about 64 blocks. A time when they find no way to it, or are not there within 10 seconds, counts as well. After that the call ends and says that it does not follow.
- A pen that is more than 64 blocks away is reached in several walks, one after the other in the same call. They lead there as several calls of [goto](goto.md#far-targets) would, but never through a door or up a wall.
- **At the gate** animals get out within about half a second after it opens, past the side of the player. So the player stands right at the closed gate, in its middle, before they open it from there: nothing but a chicken or its young fits past them then.
- Food in the main hand would draw the animals of the pen to the gate, so the player takes something else in hand first.
- They wait until no animal in the pen walks, for at most 10 seconds. One that is on its way when the gate opens finds the way out at once.
- The player goes in alone first and closes the gate. The animal waits outside on the lead. From the right place in the pen the lead draws it up to the closed gate, and only then the player opens that again. So the gate is open for the animal for about a second, and the animal fills it.
- On the lead, an animal goes to whatever place is nearest to the player, and that can be on another side of the pen, above all with a gate near a corner. So before they go in, the player works out where the lead would draw it. When that is not the gate, they first lead it up to 6 blocks straight away from the gate and come back, so that it stands in front of the gate and not beside the fence. When it does not come although it should, they go out again and do the same, up to 5 times in a call.
- When another animal stands behind the gate, the player walks up to it, and as a rule it goes aside. One in a corner cannot. So after 3 seconds they give way, and it goes away by itself.
- When another animal comes into its way behind the gate, the player closes that at once and tries again. The two would push each other between the posts, and the faster one would get out.
- When somebody is in the way of the gate as it closes, the player goes up to it, which pushes them aside. As soon as nobody is, the player stops and closes it, so that they do not push an animal into the gate that only stands behind it.
- An animal is in the pen when its whole body is on that side of the middle of the fence.
- The player leads it away from the gate, up to 6 blocks, before the lead comes off. So it is not in the way when they go out.
- A click that the server has not confirmed is not made again: the same click puts the lead on and takes it off, and opens and closes the gate.

## When something comes in between

Whatever ends the call, the player closes the gate if they still can, and the error says how things are:

```
ERR PAUSED | the user paused you while bringing cow into the pen with the gate at 0,64,5; the cow is at 0,64,4, on your lead; the gate at 0,64,5 was open, and you have clicked on it to close it just now; you are at -1,64,8 | hint=call get_status until it no longer says paused=true, then go on
```

- The same call goes on from there: with the animal that is still on the lead, and out of the pen when the player is shut in with it. When the animal on the lead is in the pen already and the player outside, they go in and take it off.
- A gate that is open is closed first, also with an animal on the lead, and when there is no animal left to bring. Only when the player stands right in front of it with an animal on the lead, they go in at once and close it behind them.
- The last click cannot wait for the server, so the error says that it was made, and not that the gate is closed.
- The player does not close the gate on somebody who stands between the posts, themselves included, because whoever is there could come out on the wrong side. The error says then that the gate is open. When it is still not free after another call, [switch_block](switch_block.md) closes it with them in it.

## Limits

- **One animal per call**, and only on a lead. It does not lure with food.
- **A far pen** has to be loaded, so it is within the render distance. The player sets out for the pen with at least 60 of the 140 seconds left for the way through the gate, which leaves time for about 340 blocks of straight way, less what it takes to get the animal. When the time runs out, the animal stays on the lead, and the same call goes on from there.
- **Some still get out.** That is rare, and the reply tells of it.
- **A wall close in front of the gate** keeps some animals away: they stop behind it, or beside the fence. With 1 or 2 free blocks between the gate and the wall, one in four does not come in. The call ends with the gate closed and the player outside as a rule, and the hint says to make room.
- **An animal that is wedged** between the one on the lead and the player keeps the gate open. After 30 seconds the call ends, and says so and how to close it all the same.
- **Food in the off hand** stays there and draws the animals of the pen to the gate. [equip](equip.md) puts something else there.
- **What gets over a fence** gets out again: bees and parrots fly, goats jump up to 5 blocks high. A block right beside the fence is a step over it, for animals that jump as well.
- **Animals outside** that stand before the gate can walk in. `animals` counts them.
- **A full pen** in which animals always stand behind the gate leaves no room for one more. The call ends after 20 seconds with the gate closed.
- **On a server far away** the gate closes later than the player clicks, and an animal can still get into it.

### Items over the fence

[use](use.md#on-an-animal) feeds, shears and milks an animal in the pen from outside, over the fence. The player reaches 3 blocks, which is as far as the first two blocks behind the fence. So in a pen 5 blocks wide, an animal in the very middle is out of reach. Wool that a sheep drops mostly falls into the pen, where the player does not get to it while the gate is closed: `use` lists it under `drops`.

## Errors

- `INVALID_ARGUMENT`
  - `kind`, `x`, `y` or `z` is missing or of the wrong type, or there is no such animal.
  - No animal can stand at that place.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `CANNOT_REACH`
  - There is none of the kind near, or the next one is more than 32 blocks away. The error says where it is, and why nearer ones are passed over.
  - A part of the pen is not loaded yet.
- `NO_ITEM`: the player carries no lead. When one lies near, the error says where.
- `NOT_ALLOWED`
  - None of the kind that is near is to be led into the pen. The error says why.
  - The kind does not fit through a gate.
  - The player holds the lead of another kind, or of several animals. The hint says which kind to bring in first, or, for several and for a kind that does not fit through a gate, what the user has to take off the lead.
  - The fence is not closed. The error names a place that an animal gets to.
  - The pen has no gate that can be used, is too small, or has several open gates.
  - The player is in spectator mode.
- `NO_PATH`: no way leads to the gate or to the animal. With an animal on the lead, the hint is to clear the way, because the lead can break on the way of `goto`.
- `NOT_PENNED`: the call stopped before the animal was in the pen and the gate was closed.
  - The lead came off, or the animal died or got out again.
  - It does not follow, or does not come to the gate. The hint says how to make room in front of that.
  - Others stand behind the gate, or somebody stands in it for 30 seconds.
  - The server did not confirm a click within 5 seconds.
  - It took longer than 140 seconds, or the way through the gate would have.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

An error that comes after the call has begun to lead tells where the animal is, whether it is on the lead, how the gate is, where the player is, where a lead lies, and who has got out.

## Tests

### PenAnimalGameTest

A pen of 5 by 5 blocks on a platform at y=250. The animals have no goals of their own, so that only the lead, the player and the test move them. Where the animals, the gate, the player and the lead are is compared on the server.

- A cow and a chicken are brought into a pen with a sheep and a pig in it. The player is outside with the lead, and the gate is closed.
- With a gate in the corner of a pen, a cow is brought in that stands around the corner, and one that stands in front of the longer side.
- A cow is brought in over a dirt path that goes through the gate.
- A cow is brought into a pen with a carpet on the fence.
- A pig is brought in out of a hollow that is one block high, with the ground in front of it one block lower.
- A cow is brought in from 84 blocks away in one call.
- With a gate in the corner and a cauldron in the place where the player would wait for the cow, they wait in another one, and it is brought in.
- A chicken comes into the way of the cow as soon as the gate is open for that. The gate is closed in less than 3 seconds, and nobody has pushed the chicken, which stands clear of it in the pen. When it has gone away again, the cow is brought in.
- A pig that is put into the pen after the call has begun, and taken out of it while the gate is open: `escaped` says where it is.
- Pressing B while the gate is open for the cow: the gate is closed, and the error says that the player has clicked on it and that the cow is on the lead. The next call brings it in.
- Pressing B while the player is in the pen with the cow: the next call takes the lead off and gets the player out.
- Pressing B while the player stands in the open gate on the way out: the error says that the gate is open. The next call closes it, although there is no other cow to bring.
- The lead is cut while the gate is open: `NOT_PENNED`, and the gate is closed. The next call gets the player out of the pen, although they carry no lead.
- The gate is open and a cow on the lead: the gate is closed before the player goes in with it, and the sheep stays in the pen.
- A cow on the lead is in the pen already and the player outside: they go in and take it off.
- The player has wheat in hand and a cow on the lead: they hold something else when the gate opens.
- A cow on the lead is shut in by a fence of its own: `NOT_PENNED` says that it does not follow.
- A villager that nobody can push stands in the open gate: `NOT_PENNED` says so, before a cow is chosen. `switch_block` closes the gate as the hint says. When the villager is gone, the next call brings the cow in.
- A mob attacks while the gate is open: the player closes it before they fight.
- `use` shears a sheep and milks and feeds a cow in the second row behind the fence. The player stays outside, and the gate closed.

### PenAnimalRefusalGameTest

At the same pen, every reply is as expected:

- No such kind, no cow near, a horse, and a villager.
- Wolves that are young, tame, tied to a fence, in the pen, and in another pen with a carpet on its fence, one of each.
- A pig on the lead when a cow is asked for, and a horse.
- No lead, and one that lies near.
- A place in the fence, a gap in the fence, two open gates, no gate, and a pen of two rows.
- A fence between the player and the pen, without an animal and with one on the lead.
- Spectator mode.

### Not checked in the game

- `lead_lies`, a player in lava, and a server that does not answer. How the reply tells of a lead is checked by unit tests.
- Goats, bees and parrots.
