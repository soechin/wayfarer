# use

Uses an item that the player carries on a place or an animal they can see and reach, and answers when the server has confirmed what it did.

## Arguments

| Name | Meaning |
|---|---|
| `item` | Id of the item, from the table below. `minecraft:` in front may be left out |
| `x`, `y`, `z` | Whole numbers: the place to use it on. The player's feet are at the `y` of `pos` in `get_status`, and the block they stand on is one below, or at that `y` if it is a partial one such as a slab or farmland |
| `entity` | The kind of animal to use it on, such as `sheep`, instead of `x`, `y` and `z`. [The tool picks which one](#which-animal) |

Give either all of `x`, `y` and `z`, or `entity`. Otherwise the error says which of them the item takes.

### On a place

| Item | The place is | What it does |
|---|---|---|
| `bucket` | the water or lava to take | Takes it, and is a `water_bucket` or `lava_bucket` afterwards |
| `water_bucket` | where the water is to be | Pours it, and is a `bucket` afterwards |
| `lava_bucket` | where the lava is to be | The same, but only [where it becomes obsidian](#where-lava-may-be-poured) |
| `flint_and_steel` | where the fire is to be, or an empty place in the frame of a nether portal | Lights a fire, but only [where it does not spread](#where-fire-may-be-lit), or [the portal](#lighting-a-nether-portal) |
| `bone_meal` | the crop, sapling or other plant, or a `grass_block` | [Makes it grow](#growing-with-bone-meal) |
| `ender_eye` | the `end_portal_frame` | Puts the eye into it. [The twelfth opens the portal](#opening-the-end-portal) |

### On an animal

| Item | `entity` | What it does |
|---|---|---|
| `shears` | `sheep` | Takes the wool, which falls on the ground |
| `bucket` | `cow`, `mooshroom`, `goat` | Milks it, and is a `milk_bucket` afterwards |
| what the animal eats | [one of these](#what-animals-eat) | [Feeds it](#having-young) |

## Reply

```
OK used=water_bucket pos=69,20,-13 now=water carry=bucket
OK used=shears on=sheep pos=12,64,8 drops=white_wool
OK used=wheat on=cow pos=14,64,9 left=11
```

| Key | Meaning |
|---|---|
| `used` | The item that was used |
| `on` | The kind of animal. `pos` is where it stood when the server confirmed it |
| `now` | Only for a place: what was at `pos` when the server confirmed it: `air`, `water`, `obsidian`, `fire`, `nether_portal`. For `bone_meal` and `ender_eye` with its properties: `wheat[age=5]`. Between other sources, water that was taken is back soon after |
| `carry` | What a bucket has become; left out when the player does not carry it, as in creative mode, where a full bucket stays full |
| `changed` | Only for `bone_meal`, and only as `changed=false`: the block is as it was, [though the bone meal is used up](#growing-with-bone-meal) |
| `opened` | Only for `ender_eye`, and only as `opened=end_portal`: the portal is open |
| `left` | For `bone_meal`, `ender_eye` and food: how many the player still carries |
| `drops` | Only for `shears`: the wool. It lies on the ground near `pos`, 1 to 3 of it. Go there with [goto](goto.md) to pick it up |
| `baby` | Only for food, and only as `baby=true`: a young animal ate it. It grows faster, and has no young |

With an item that it does not work with, the error lists those that the player carries and it works with:

```
ERR INVALID_ARGUMENT | use does not work with dirt; of what you carry it works with: bucket | hint=call place_block for it
```

## Making obsidian

- Water that is poured beside or above a source of lava turns the lava into obsidian at once. The reply is about the water, so it has `now=water`.
- Lava that is poured beside or below water turns into obsidian itself. That is how obsidian gets into a certain place.
- [get_surroundings](get_surroundings.md) lists water, lava and obsidian nearby.

## Lighting a nether portal

- The position is any empty place in the frame that has a block of the frame beside it, such as one on its bottom.
- The reply has `now=nether_portal`. With `now=fire` instead, the frame is not complete, or something is in it, such as water.
- Things that burn beside the frame do not matter, because there is no fire then.
- [goto](goto.md) does not walk into a portal that is lit. So to go through, `goto` the empty frame first and light it from inside. After 4 seconds the game takes the player to the other side, and `goto` walks out of the portal there.
- **Through a portal that is lit already**, as on the way back: break a block of the frame that touches the portal, which puts it out. Put the block back, and then do the same. For obsidian that takes a diamond pickaxe.
- It does not work in the End, where vanilla has no such portals.

## Growing with bone meal

```
OK used=bone_meal pos=12,64,-3 now=wheat[age=5] left=11
OK used=bone_meal pos=12,64,-3 now=oak_sapling[stage=0] changed=false left=10
```

- A crop such as wheat grows each time, by some steps. It takes several to make it ripe.
- A sapling, a mushroom or an azalea grows only by chance, in less than half of the cases. The bone meal is used up either way, so `changed=false` means: use it again.
- A tree also needs room. Without it, bone meal is used up and nothing comes of it.
- On a `grass_block`, grass and flowers grow on and around it. The block itself stays as it is, so it always has `changed=false`.
- A tall flower stays as it is, too. It drops another one.
- When the server uses up none, the answer is `NOT_USED`. A single dark oak sapling is such a case: it needs four in a square.

In creative mode nothing is used up, so there `changed=false` can also mean that the server did not allow it.

## Opening the end portal

```
OK used=ender_eye pos=1023,30,-514 now=end_portal_frame[eye=true,facing=south] opened=end_portal left=0
```

- Each of the twelve frames takes one eye. The last one has `opened=end_portal` in its reply.
- [goto](goto.md) does not walk into the open portal. To go to the End, stand inside the ring when you put in the last eye: the player is taken there at once. In a stronghold there is lava below the ring, so place blocks to stand on first.
- Who does not want to go yet stands outside the ring.
- Eyes are not thrown to find a stronghold.

## Which animal

With several of a kind around, the tool takes the nearest one:

- that the player can see and reach, which is up to 3 blocks from their eyes;
- to which the item does something. Sheep without wool, young ones for shears and buckets, and armadillos that are rolled up are passed over;
- that is grown, when it is fed. A young one is fed only when no grown one eats.

When it is none of them, the error says where the next one is and how far away, or why the item does nothing to them:

```
ERR CANNOT_REACH | the next cow to use wheat on is at 14,64,9, 7.3 blocks away; you reach 3.0 blocks from your eyes | hint=go closer with goto
ERR NOT_ALLOWED | shears does nothing now to the sheep near you (too young: 1, sheared already: 2); the nearest is at 12,64,8 | hint=look for others farther away; the wool comes back when a sheep eats grass
```

It looks for them as far as [get_surroundings](get_surroundings.md) does.

## Having young

- Two grown animals of a kind that were both fed walk to each other and have a young one. So call `use` twice with both in reach.
- The second call goes on to the other animal by itself. The game does not tell which ones were fed, so it offers the food to the nearest one first and waits for 1 second.
- One call tries at most 5 animals. In a large herd, go next to one that was not fed yet.
- A fed animal eats again after 30 seconds, and one that had young after 5 minutes.

### What animals eat

| Animal | Food |
|---|---|
| `cow`, `mooshroom`, `sheep`, `goat` | `wheat` |
| `pig` | `carrot`, `potato`, `beetroot` |
| `chicken` | seeds, such as `wheat_seeds` |
| `rabbit` | `carrot`, `golden_carrot`, `dandelion` |
| `turtle` | `seagrass` |
| `bee` | flowers, but not `wither_rose` and `open_eyeblossom`, which only harm it |
| `fox` | `sweet_berries`, `glow_berries` |
| `frog` | `slime_ball` |
| `axolotl` | `tropical_fish_bucket` |
| `armadillo` | `spider_eye` |
| `sniffer` | `torchflower_seeds` |
| `strider` | `warped_fungus` |

## How it uses an item

### Where it clicks

- **To take** water or lava, it looks at a point of it that is in sight, near its surface if possible.
- **To pour or to light something**, it looks at the side of a block beside the place, as [place_block](place_block.md) does.
- **For bone meal and ender eyes**, it looks at the block itself, at any point that is in sight.
- **For an animal**, it looks at any point of its body that is in sight, and follows it in each tick while it walks.
- For a bucket on a place it does not matter what else the crosshair would meet: no chest opens, and no mob is touched.
- On a place, the player sneaks. So the water comes beside a chest or a slab and not into it, and tnt is not lit.
- A campfire, a candle or a cake with a candle that does not burn is not clicked on, because that would light it.

### What is in hand

An item from elsewhere in the inventory changes places with what is in hand. What is in the off hand is never used.

### Something in the way

It waits for at most 3 seconds:

- While the player has a screen open, or uses an item such as a shield.
- While a mob is where lava is to become obsidian, or where the fire is to be.
- While a mob is in front of the block that the item is used on.

What is in front of an animal is not waited for. The error names it.

### On the way

Until the click, everything is checked again in each tick. When it is no longer possible, the tool stops and says why.

### Confirmation

The client changes the place by itself first, and the server may undo it. So the reply comes only when the server has answered. Bone meal counts as used when the block has changed or there is less bone meal.

On an animal it is confirmed when the server has shown that the sheep has no wool, or that a bucket or some food was used up.

## What it does not do

### Taking

- **What flows** fills no bucket. The error names up to 3 sources that the player sees within 7 blocks of it.
- **What holds up gravel**, sand or the like is not taken when that would fall on the player or give way under them.
- **Water in another block**, such as a slab or seagrass, is not taken.
- **Without room**: one bucket of several needs a free slot for the full one. A single one does not.

### Pouring

- Not where a block is that vanilla does not replace. Vanilla would wash off a torch or a crop.
- Not where the same is already. That would only empty the bucket.
- Not where grass or snow covers all that the player could click on. Vanilla would pour beside it.
- Not outside the world, and not where sand, gravel or the like would fall on the player or give way under them.
- No water in the nether, where it evaporates.
- No water into a source of lava. The lava would be gone, and there would be no obsidian.

### Where lava may be poured

Lava flows on, burns things and hurts the player. So it is poured only where it becomes obsidian at once:

- There is water right above the place or on one of its four sides. Water that flows is enough. Water below it is not.
- The player's body is not in the place.

### Where fire may be lit

- Not where the player's body is, and not while a mob is there.
- Not where it would spread. Fire gets to empty places up to 1 block to a side, 1 below and 4 above it when something beside them burns, such as wood, leaves, grass or tnt. The error names the nearest block of that kind.
- Only in an empty place: not in grass, snow or water.
- Only where vanilla lets fire be: on top of a solid block.
- Fire on soul sand or soul soil does not spread, so there it does not matter what burns nearby.

Campfires, candles and tnt are not lit.

### Bone meal and ender eyes

- No bone meal on what never grows, is fully grown, or has no room now, such as a `grass_block` with a block on it.
- No bone meal on the ground under water, where vanilla lets seagrass grow.
- An ender eye goes only into an `end_portal_frame` that has none.

### Animals

- It does not walk to them.
- **Tamed ones** are not fed: wolves, cats, horses and others that have to be tamed or won over first.
- **Hoglins** are not fed, because they attack.
- **Pandas** are not fed, because they also eat bamboo when nothing comes of it, and **happy ghasts** are not, because only young ones eat.
- **On a lead**: no shears, which would cut the lead. When the player holds the lead, nothing else either, because they would let go of it.

## Limits

- **Water spreads** from where it is poured, up to 7 blocks far and down any drop. It washes off torches, crops and the like, and pushes the player. Take it back with the bucket.
- **Fire goes out** by itself, except on some blocks such as netherrack. While it burns, it hurts whoever walks into it.
- **Riding**: refused on a place, because a player who sneaks gets off.
- **In creative mode** nothing is used up, so food counts as eaten at once, also when the animal did not react.
- **When the server undoes it**, vanilla does not always tell the client that the bucket is as before. Until the server next sends that slot, the wrong bucket is listed.

## Errors

- `INVALID_ARGUMENT`
  - An argument is missing, not a whole number, or not a text.
  - There is no target, a part of a position, or both a position and an animal.
  - The item is not for a place, or not for that kind of animal. The hint says what it takes.
  - There is no such item, or `use` does not work with it.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NO_ITEM`: the player does not carry it, or no longer does; the reason lists what they carry to use.
- `CANNOT_REACH`
  - The place or the next animal is too far away, or there is no such animal around.
  - A block, a mob or another source is in front of it; the reason names it.
  - To pour or to light something, no side of a block beside the place is in sight. To pour, something covers it.
- `NOT_ALLOWED`
  - What is there is no source.
  - One of the rules above for pouring, for fire, or for bone meal and ender eyes.
  - The item does nothing to any animal of the kind now; the reason counts them.
  - The player is in spectator mode, or, for a place, riding or in adventure mode.
- `NOT_USED`
  - There is no room for the full bucket.
  - 5 animals did not eat, and there is another one; the hint says where.
  - For 3 seconds something was in the way, the player had a screen open or the player was using an item.
  - The server undid it, used up no bone meal, did not confirm the milk, or did not answer within 5 seconds.
  - The player respawned or changed dimension before the server had confirmed it. When it was confirmed, the answer is `OK`, as for the last ender eye from inside the ring.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### UseGameTest

On a platform at y=250 with a hole in it for the water. Every reply is exactly as expected.

Taken:

- With the mouse in the game and with the mouse free, and while the mouse keeps moving, water with a block behind it. The place is empty on the server, the full bucket is there, and the keyboard input is back.
- Water in the air, with nothing behind it that the crosshair could meet.
- Lava.
- Water that is back before the next tick, as between other sources when the game lags.
- Water with a single bucket and a full inventory.

Poured:

- Water beside a chest, which stays closed and dry.
- Water beside lava, which becomes obsidian.
- Lava beside water, which becomes obsidian.

Refused:

- `NOT_ALLOWED`: water that flows, and stone. The error names the source beside it.
- `CANNOT_REACH`: water behind a stone, and water behind other water. The error names what is in front.
- `CANNOT_REACH`: water onto snow.
- `NOT_USED`: one of two buckets, with a full inventory.
- `NOT_ALLOWED`: lava without water, and lava where the player stands.
- `NOT_ALLOWED`: water that holds up gravel, which would fall on the player.
- `NOT_ALLOWED`: water onto a torch, into water, into lava, and in the nether.
- `NO_ITEM` and `INVALID_ARGUMENT`: a bucket that the player does not carry, a block and a helmet. The errors list what they carry to use.

Waiting and stopping:

- Lava waits while a villager is in the place. When the villager stays, the answer is `NOT_USED`; when they go away, there is obsidian.
- Pressing B while it waits stops it: nothing is poured, and the keyboard input is back.
- When the server undoes it, the reply says so, also when that happens before the next tick, as with a server that is near.

### UseOnBlockGameTest

On the same platform, without a hole.

Lit:

- Fire on stone, with planks just out of its range to a side and above.
- The same when the player is taken to another dimension right after the server has confirmed it, before the next tick of the client.
- A nether portal, with planks right beside it.
- A lit portal, as on the way back: the player breaks one block of the frame, puts it back, goes into the frame and lights it. They are in the nether soon after, and `goto` walks out of the portal there.

Not lit:

- `NOT_ALLOWED`: with planks or tnt beside the place, 2 blocks to a side, or 5 above, and with planks in a hole beside it.
- `NOT_ALLOWED`: where the player stands, on a torch, and with nothing below.
- `NOT_USED`: where a villager stands, also when the player is taken to another dimension meanwhile.
- `CANNOT_REACH`: below a campfire when the player sees nothing else to click on. The campfire does not burn afterwards.

Bone meal:

- On wheat, which grows, and on a `grass_block`, which stays as it is. One is used up each time.
- On an oak sapling, which grows or not. The reply fits what happened, and the torch in the off hand is not placed.
- `NOT_USED`: on a single dark oak sapling. None is used up.
- `NOT_ALLOWED`: on ripe wheat and on stone.

Ender eyes:

- Into a frame. One is used up.
- Into the last of twelve frames, which opens the portal. From inside the ring, the player is in the End soon after.
- `NOT_ALLOWED`: into a frame that has an eye, and into stone.

### UseOnAnimalsGameTest

On the same platform. The animals have no AI and stand still, unless it says otherwise.

Used:

- Shears on a sheep behind a lamb. The red wool lies on the ground.
- A bucket on a cow, a mooshroom and a goat, and one of two buckets.
- Wheat twice on two cows, with one call each. When they have AI again, there is a calf.
- Wheat on a cow behind a calf, and then on the calf.
- Wheat on a cow with AI that walks to the player.

Refused:

- `NOT_ALLOWED`: the same sheep again, a sheep on a lead, a cow whose lead the player holds, a calf for a bucket, an armadillo that is rolled up, and two cows that were fed.
- `NOT_ALLOWED`: a cow that had young, also when the player gets more wheat meanwhile.
- `NOT_USED`: one of two buckets with a full inventory, and five chickens that had young, with a sixth farther away.
- A server that does not allow it: `NOT_ALLOWED` for shears, and `NOT_USED` for the only bucket, which the client shows as full.
- `CANNOT_REACH`: no cow, a cow out of reach, one behind a villager and one behind a wall.
- `INVALID_ARGUMENT`: no target, two targets, a part of a position, and items on what they are not for. The hints list what each takes.
- `INVALID_ARGUMENT`: a wither rose and an open eyeblossom on a bee.
- `NOT_ALLOWED`: in spectator mode.

### Not checked in the game

- A server that does not answer. That is a rule of its own in `ClickProgressTest` and `AnimalProgressTest`.
- Riding, and what the player may do in each game mode. `use` and `place_block` share that, and `PlaceBlockGameTest` checks it.
