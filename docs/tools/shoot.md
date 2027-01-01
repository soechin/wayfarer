# shoot

Shoots with the bow at an end crystal or at a block that the player sees from where they stand, and answers whether an arrow has hit it. For mobs there is [attack](attack.md), which takes the [bow](attack.md#the-bow) by itself where there is no way to them, and which lets [end crystals](attack.md#end-crystals) explode by hand.

## Arguments

| Name | Meaning |
|---|---|
| `entity` | `end_crystal`: the nearest one that an arrow gets to. `minecraft:` in front may be left out |
| `x`, `y`, `z` | Whole numbers: the block to hit, in place of `entity` |
| `count` | How many arrows to shoot at most, 1 to 19, one after the other until one hits. 1 when left out. More could take longer than 140 seconds, the most that a call takes |

## Reply

```
OK hit=end_crystal pos=12,103,40 left=9 shots=1 arrows=31
OK hit=oak_button pos=3,65,8 now=oak_button[face=wall,facing=north,powered=true] shots=1 arrows=30
```

| Key | Meaning |
|---|---|
| `hit` | What was hit, by its id |
| `pos` | Where it is, or was |
| `now` | For a block: what is there right after the hit, with its states, such as the signal of a target. `air` when the arrow broke it |
| `left` | For an end crystal: how many others the player still knows of on their pillars |
| `shots` | How many arrows it took |
| `arrows` | How many arrows the player still has, of all kinds |

## How it shoots

- The player stands still and takes the bow from the inventory. While a [screen with items](README.md#while-a-screen-is-open) is open, it has to be in the hotbar.
- They draw it fully, which takes a second, and look so that the arrow flies in the lower one of the two curves that get there. Then they wait for what comes of it.
- Arrows stray, as in vanilla: by up to 1 block on 60 blocks, and by less the nearer the target is. When one misses, they shoot the next one, until `count` arrows are gone. How many a target is worth is up to the AI.
- They look anew in every tick what the arrow would meet, and shoot only when nothing is in the way. When something stays there for 3 seconds, the error says what.
- When the call ends early, as when the user pauses the AI, they put the bow down. In vanilla, to let go of it would shoot.
- Any kind of arrow is used, in the order in which vanilla takes them.
- The arrows stay where they are.

### End crystals

An end crystal explodes when an arrow hits it, as strongly as a charged creeper, and hurts everything up to 12 blocks away. So the player shoots only at one that:

- is more than 12 blocks away from them;
- has no other player and nothing that [attack spares](attack.md#what-it-does-not-hit) within 12 blocks;
- stands on its pillar as the game has made it. One that a player has put somewhere looks different, and is left alone.

Some have a cage of iron bars around them, through which no arrow gets. The hint then names [attack](attack.md#end-crystals), which breaks those in its way.

### Blocks

- A target gives a signal, and `now` tells how strong it is. It goes out again after a second.
- A wooden button is pressed for 1.5 seconds, and then stays so as long as the arrow touches it, which is a minute in vanilla. The arrow flies through it into the block behind. One that sticks a little above the button can have pressed it on the way: that is a hit, but the button is let go after the 1.5 seconds, although the arrow still sticks there. One that has not pressed or touched it has missed.
- A chorus flower breaks and drops.
- For any other block, the arrow just sticks in it.
- `now` comes from the server, which can tell of it later than the arrow is seen to stick. So the player waits until the block changes, and for a second at most. For a block that no arrow changes, such as a stone, the reply comes that second later.

## What it does not do

- **Mobs**: it refuses them and names [attack](attack.md), so that the bow is used only where there is no way to them.
- **Decorated pots and TNT** are not shot, because an arrow breaks the one and can light the other. The same goes for those behind the block that was named, and there for a chorus flower, too.
- **Hit somebody on the way**: a player, an animal or a mob that is not after the player ends it with `CANNOT_REACH`.
- **Crossbows, tridents, snowballs** and other things to throw are not supported.

## Limits

- **It does not walk.** Use [goto](goto.md) first.
- **At most 64 blocks far.**
- **Only the lower curve** is tried, so that a wall is not shot over from close by.
- **A block that looks the same after the hit** counts as hit when a new arrow sticks in it. When somebody else shoots at it at the same time, that counts, too. So does an arrow in the block beside it, when it sticks right at the edge between the two.
- **When the server takes longer than a second** to tell that the block has changed, `now` is what it was before.
- **What a button or target sets off** is not checked before, such as a trap.
- **Paused right after a shot**: the arrow still flies, and may hit.

## Errors

- `INVALID_ARGUMENT`
  - Neither an entity nor a block is named, or both are, or the position is not complete.
  - `entity` is anything but `end_crystal`.
  - There is no block at that position.
  - `count` is not from 1 to 19.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NO_ITEM`: the player has no bow or no arrow. A bow that is enchanted and about to break counts as none.
- `CANNOT_REACH`
  - There is no end crystal within 64 blocks.
  - It is too far away.
  - It is gone before the first arrow has been shot.
  - Something is in the way of the arrow. The error says what and where.
- `NOT_ALLOWED`
  - The end crystal is too near, was put there by a player, or would hurt somebody.
  - The block is a decorated pot or TNT.
  - The player is in spectator mode.
- `NOT_HIT`
  - None of the `count` arrows has hit. The error says how many are left.
  - The player used another item for 3 seconds.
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

### ShootGameTest

On a platform at y=250, with real arrows. How they stray is not left to chance: they fly straight, or as far to one side as the test says. Every reply is as expected.

Hit:

- A target 8 blocks away, with one arrow. The bow is not in hand at first.
- A stone 42 blocks away and 12 blocks up, with one arrow.
- A button, which is pressed then. The same when the server tells of it 10 ticks after the arrow is seen to stick.
- With the second of at most 3 arrows, because the first one sticks right above a button, or in the stone beside a target.
- A chorus flower, which breaks.
- The nearer one of two end crystals on their pillars, 26 blocks away. The explosion does not hurt the player.

Missed, with how many arrows are left:

- A button, with one arrow when `count` is left out, and with 2 arrows and `count=2`. They stick right above it.

Not shot, with all arrows still there:

- `CANNOT_REACH`: a target behind glass and one behind a villager, an end crystal in a cage of iron bars, and an end crystal where there is none.
- `NOT_ALLOWED`: an end crystal 8 blocks away, one that a player has placed, and one with a villager beside it.
- Pressing B while the bow is drawn. No arrow flies, and the bow is down on the server, too.

### Not checked in the game

- The pillars in the End itself. The end crystals of the test are the same, but stand in the air. Tried out once in the End, from two places near its middle: 7 end crystals about 30 to 60 blocks away exploded with one arrow each, and one in a cage was refused with the iron bars as the reason.
- The other errors, which the unit tests check.
