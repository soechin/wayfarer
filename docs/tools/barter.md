# barter

Barters with a piglin: gives it a gold ingot that the player carries, waits until it throws something for it, and goes on until it has got as many ingots as wanted. It answers what the player got, and where the rest lies. The player stands still all the time.

## Arguments

| Name | Meaning |
|---|---|
| `count` | How many `gold_ingot` to give, from 1 to 64; one if left out |

## Reply

```
OK given=3 left=2
- iron_nugget n=32
- string n=4
```

```
OK given=2 left=0 stopped=no_gold hint="smelt raw_gold, or craft it from 9 gold_nugget, then call barter again"
- ender_pearl n=3
- obsidian pos=-112,38,54
```

| Key | Meaning |
|---|---|
| `given` | How many ingots piglins have taken |
| `left` | How many ingots the player still carries |
| `for_nothing` | How many of the given ones brought nothing, for example because something hurt the piglin meanwhile; left out when there are none |
| `stopped` | Why it ended before `count` ingots were given; left out otherwise |

There is one line for each kind that the player has got, written as in [get_status](get_status.md#items). What the player has not got has a line of its own:

| Key | Meaning |
|---|---|
| `pos` | It lies there, for example because the inventory is full. Pick it up. When there was room for a part of a stack, that part is among what the player has got, and only the rest is here |
| `lost=true` | It is gone, for example in lava, or somebody else picked it up |
| `coming=true` | Only in an error: it was still on its way to the player when the call ended. [get_status](get_status.md) tells whether they have it |

Values of `stopped`, each with a `hint` that says what to do. None of them is an error:

| Value | Meaning | What to do |
|---|---|---|
| `time_up` | It was time to answer | Call `barter` again |
| `event` | Something has happened [to another player](README.md#when-something-happens-to-another-player). The piglin still answers the last ingot | Decide about that, then call `barter` again |
| `no_gold` | The player has no ingot left | Smelt `raw_gold`, or craft one from 9 `gold_nugget` |

## Which piglin

- It has to be grown and within reach, 3 blocks from the eyes in survival mode, with nothing in between. The nearest one is taken, and every ingot can go to another one. When there is none, the player [walks to where they reach one](README.md#getting-within-reach) before the first ingot.
- Passed over are young ones, brutes, those that are after somebody, and those that hold gold already. When no other is left, the error counts them by why. For one that is after somebody or holds gold, the hint says first when to call `barter` again, and then to look for others.
- The player has to wear a piece of gold armor, because piglins attack everybody else. In creative mode and on peaceful difficulty they attack nobody, so it is not needed there.

## How it barters

- The ingots can be anywhere in the inventory. They are swapped with what is in the hand and stay there.
- An ingot counts as given only when the server says so. The player clicks once for each. When the piglin does not take it within 5 seconds, the call ends, so it never gets more than `count`.
- A piglin looks at an ingot for 6 seconds and then throws one kind of item toward the player. What it is, is chance. The next ingot follows at once, before the piglin walks away.
- When the inventory is full and the last ingot leaves an empty slot, the player picks up what lies right beside them. The reply tells how it is at the end.
- A piglin that dies while it looks at an ingot drops it. The reply lists that `gold_ingot` like anything else that came for the one that was given.
- **Time**: a call takes at most 140 seconds, so that the AI gets its answer. After 116 seconds no more is given. That is enough for 19 ingots.
- **When it is stopped**, because the player pauses the AI, a mob attacks or the AI cancels the call, the piglin goes on with the ingot that it has. The error tells what was given and thrown until then, and what is still open:

```
ERR PAUSED | the user paused you while bartering with a piglin; given so far: 2 gold_ingot, for string n=4; the piglin still looks at the last one, and can throw something for it within some seconds | hint=call get_status until it no longer says paused=true, then go on
```

- It says `the piglin may have taken one more` instead when the server had not answered the last click yet, or when the player died before it did. [get_status](get_status.md) tells how many the player still has.

## Limits

- **It does not walk** any more once it has given the first ingot, neither to another piglin nor to something that has `pos`.
- **Why a piglin takes nothing** is not told to the client. In vanilla it takes none for 20 seconds after a player has hit it, nor while it goes for gold that lies on the ground. The hint says so.
- **Piglins attack anyway** when the player opens a chest or breaks gold near them, whatever they wear. The player then [fights back](README.md#fighting-back), and the call ends.
- **A loaded crossbow** in the hand of a piglin, or one that hunts a hoglin, does not count as an attack as long as the player wears gold. They fight it only once it has hurt them.
- **Somebody else's item** that falls next to the piglin in the moment in which it throws can be taken for what it threw. So can something else that the player picks up then.
- **Another piglin takes the next ingot** at once when the first one dies. When the player then picks up the `gold_ingot` that the dead one dropped, the reply says `lost=true` of it. `left` is right.

## Errors

- `INVALID_ARGUMENT`: `count` is not a whole number from 1 to 64.
- `NOT_IN_WORLD`: no world is open, or the player left it meanwhile.
- `NO_ITEM`: the player carries no `gold_ingot`.
- `CANNOT_REACH`: there is no piglin near, the player does not [get within reach](README.md#getting-within-reach) of the next one, or something is in front of it from everywhere near. The error says where it is.
- `NOT_ALLOWED`
  - The player wears no gold armor. The hint names a piece that they carry, if there is one.
  - No piglin that is near takes gold now. The error says why.
  - The player is in spectator mode.
- `NOT_BARTERED`
  - The piglin did not take the ingot.
  - It has looked at it for 12 seconds. The server may be slow.
  - Something was in the way, the player had a [screen with items](README.md#while-a-screen-is-open) open and the gold was outside the hotbar, or they were using something else, for 3 seconds.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player got [into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

An error that comes after an ingot was given tells how many, and what they brought so far.

## Tests

### BarterGameTest

On a platform at y=250 in the overworld, with a piglin two blocks in front of the player that does not turn into a zombified one. When it is to barter, it has its own mind but cannot walk; the test decides what it throws, except once. Every reply is exactly as expected.

Given:

- Three of five ingots, which lie outside the hotbar: two kinds of items come, the same ones and two ingots are in the inventory on the server, and the piglin gets no fourth one. The keyboard input is back.
- Two ingots when five are asked for: `stopped=no_gold`.
- With a full inventory: the reply says where the item lies.
- With room for 4 of 12 `iron_nugget`: the reply says that the player got 4, and where the other 8 lie.
- Three ingots with a full inventory: the last one leaves an empty slot, so the player has the first item, and the reply says where the other two lie.
- In creative mode, without gold armor: two are given, and none is used up.
- From a stack of 64, with items that chance brings: `stopped=time_up` comes in time, and the server has as many ingots as the reply says.

Refused:

- `NO_ITEM`: only nuggets.
- `INVALID_ARGUMENT`: 65 ingots.
- `CANNOT_REACH`: no piglin. To one that is five blocks away the player walks, and barters with it.
- `NOT_ALLOWED`: without gold armor, with a golden helmet that is carried but not worn, with a young one, a brute, one that holds gold, one that is after somebody, and in spectator mode.
- With a gold ingot, the error of [use](use.md) says to call `barter`.

Stopped:

- `NOT_BARTERED`: the server does not let the click through. No ingot is gone.
- Pressing B while the piglin looks at the first of three ingots: the error says so, and the keyboard input is back. The next call says that it is busy. Then the player gets what it throws, and still has two ingots.
- Pressing B while the item flies: the error says `coming=true`, and the player gets it.
- The piglin dies while it looks at the ingot, once before the client has seen it with that: the error says that one was given, that a `gold_ingot` came for it, and where that lies.
- The player dies before the server has answered the click: the error says that the piglin may have taken an ingot, and not that it did.

### Not checked in the game

- `lost=true`, and a piglin that looks for too long. Only unit tests check them.
- A mob that attacks while the player barters.
- That vanilla's piglins attack a player without gold armor, and take nothing after they were hit. That is read from its code.
- Piglins that walk around. While the tool was made, 8 ingots were given at normal speed to two of them in a pen, and each brought something. 133 were given one after the other to one that stands still, and none was refused.
