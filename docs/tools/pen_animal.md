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
- Passed over are young ones, tame ones, those on a lead, those in this pen already, those that are cut off from the player, as in another pen, and mobs that nobody can put on a lead, such as villagers. When no other is left, the error counts them by why.
- When the player already holds the lead of one of the kind, that is the one.
- Kinds that are wider than 1 block do not fit through a gate and are refused, such as horses, donkeys, mules, camels and polar bears.

## Which pen

- It is what an animal can walk to from `x`, `y`, `z` while all gates are closed. Something higher than a jump has to be all around it, such as a fence, and it has at most 1024 places to stand.
- A carpet on the fence is no gap. A player can hop over the fence there, but an animal never looks for a way onto a fence, a wall or a gate.
- It has a fence gate with a place to stand on both sides of it at the same height. A dirt path, which is a little lower, will do. With several, it takes the nearest one from which there is a way, or the one that is open.
- An animal on a slack lead stays up to 4 blocks behind the player. So the pen has to go at least 4 blocks straight in behind the gate, or 3 with 2 blocks to the side. In a smaller one the animal would stop in the gate. The player has to get to that place, so it is not in water and not on a hopper.
- The gate can be anywhere in a side of the pen, also right in a corner. In front of it, the animal needs about 4 blocks of open ground, see [Limits](#limits).

## How it goes

- The player walks on ways that [goto](goto.md) would take, too, and waits whenever the lead gets taut. When the animal does not come for 3 seconds, they go back to it, up to 3 times in a walk. A time when they find no way to it, or are not there within 10 seconds, counts as well. After that the call ends and says that it does not follow.
- **At the gate** animals get out within about half a second after it opens, past the side of the player. So the player stands right at the closed gate, in its middle, before they open it from there: nothing but a chicken or its young fits past them then.
- Food in the main hand would draw the animals of the pen to the gate, so the player takes something else in hand first.
- They wait until no animal in the pen walks, for at most 10 seconds. One that is on its way when the gate opens finds the way out at once.
- The player goes in alone first and closes the gate. The animal waits outside on the lead. From the right place in the pen the lead draws it up to the closed gate, and only then the player opens that again. So the gate is open for the animal for about a second, and the animal fills it.
- On the lead, an animal goes to whatever place is nearest to the player, and that can be on another side of the pen, above all with a gate near a corner. So before they go in, the player works out where the lead would draw it. When that is not the gate, they first lead it up to 6 blocks straight away from the gate and come back, so that it stands in front of the gate and not beside the fence. When it does not come although it should, they go out again and do the same, up to 5 times in a call.
- When another animal stands behind the gate, the player walks up to it, and as a rule it goes aside. One in a corner cannot. So after 3 seconds they give way, and it goes away by itself.
- When another animal comes into its way behind the gate, the player closes that at once and tries again. The two would push each other between the posts, and the faster one would get out.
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
- **Some still get out.** See the [measurement](#measured-with-real-animals).
- **A wall close in front of the gate** keeps some animals away: they stop behind it, or beside the fence. With 1 or 2 free blocks between the gate and the wall, one in four does not come in, see the [measurement](#measured-with-real-animals). The call ends with the gate closed and the player outside as a rule, and the hint says to make room.
- **An animal that is wedged** between the one on the lead and the player keeps the gate open. After 30 seconds the call ends, and says so and how to close it all the same.
- **Food in the off hand** stays there and draws the animals of the pen to the gate, see the [measurement](#measured-with-real-animals). [equip](equip.md) puts something else there.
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
  - There is none of the kind near, or the next one is more than 32 blocks away. The error says where it is.
  - A part of the pen is not loaded yet.
- `NO_ITEM`: the player carries no lead. When one lies near, the error says where.
- `NOT_ALLOWED`
  - None of the kind that is near is to be led into the pen. The error says why.
  - The kind does not fit through a gate.
  - The player holds the lead of another kind, or of several animals. The hint says which kind to bring in first, or, for several and for a kind that does not fit through a gate, what the user has to take off the lead.
  - The fence is not closed. The error names a place that an animal gets to.
  - The pen has no gate that can be used, is too small, or has several open gates.
  - The player is in spectator mode.
- `NO_PATH`: no way leads to the gate or to the animal.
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
- With a gate in the corner and a cauldron in the place where the player would wait for the cow, they wait in another one, and it is brought in.
- A chicken comes into the way of the cow as soon as the gate is open for that. The gate is closed in less than 3 seconds, and the chicken is still in the pen. When it has gone away again, the cow is brought in.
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
- A fence between the player and the pen.
- Spectator mode.

### Measured with real animals

This is no test of the repository, because it depends on chance. In each round, a cow, sheep, pig or chicken with its vanilla goals stood somewhere on a meadow of 33 by 33 blocks, and none, 2 or 5 animals of random kinds in a pen. That was 3 to 8 blocks wide and 4 to 9 deep, with the gate anywhere in a side, also in the corner.

| Animals in the pen before | Rounds | Brought in | Rounds in which one got out |
|---|---|---|---|
| 0 | 98 | 98 | 0 |
| 2 | 100 | 100 | 0 |
| 5 | 282 | 282 | 4 |

- In each of these 4 rounds one animal got out, and the reply told of it. The gate was closed at the end of all rounds, and the player had the lead back.
- 4 rounds needed a second call, the others one. One round took 27 seconds on average, and the longest 99.
- In 120 more rounds each, the AI was paused, the call was cancelled, or the lead was cut, at any moment in the first two calls. Then new calls brought every animal in, and got the player out with the gate closed.
- In 120 rounds the animal on the lead died at any moment. The gate was closed at the end of all of them, and the player outside.
- With 4 cows and sheep in the pen and a stick in hand, one call was enough in 75 of 75 rounds. With wheat in the off hand it was in 59 of 75. The others took up to 7, and one of them still ended with the gate open.
- With a wall in front of the gate and along the pen, 84 of 109 animals came in when it left 1 or 2 blocks free, and 68 of 71 when it left 3. None of the other rounds left the gate open.

### Not checked in the game

- `lead_lies`, a player in lava, and a server that does not answer. How the reply tells of a lead is checked by unit tests.
- Goats, bees and parrots.
