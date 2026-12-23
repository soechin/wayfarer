# use

Uses an item that the player carries on a place they can see and reach, and answers when the server has confirmed what it did.

## Arguments

| Name | Meaning |
|---|---|
| `item` | Id of the item, from the table below. `minecraft:` in front may be left out |
| `x`, `y`, `z` | Whole numbers: the place to use it on. The player's feet are at the `y` of `pos` in `get_status`, and the block they stand on is one below |

| Item | The place is | What it does |
|---|---|---|
| `bucket` | the water or lava to take | Takes it, and is a `water_bucket` or `lava_bucket` afterwards |
| `water_bucket` | where the water is to be | Pours it, and is a `bucket` afterwards |
| `lava_bucket` | where the lava is to be | The same, but only [where it becomes obsidian](#where-lava-may-be-poured) |

## Reply

```
OK used=water_bucket pos=69,20,-13 now=water carry=bucket
```

| Key | Meaning |
|---|---|
| `used` | The item that was used |
| `now` | What was at `pos` when the server confirmed it: `air`, `water`, `obsidian`. Between other sources, water that was taken is back soon after |
| `carry` | What the item has become; left out when the player does not carry it, as in creative mode, where a full bucket stays full |

With an item that it does not work with, the error lists those that the player carries and it works with:

```
ERR INVALID_ARGUMENT | use does not work with dirt; of what you carry it works with: bucket | hint=call place_block for it
```

## Making obsidian

- Water that is poured beside or above a source of lava turns the lava into obsidian at once. The reply is about the water, so it has `now=water`.
- Lava that is poured beside or below water turns into obsidian itself. That is how obsidian gets into a certain place.
- [get_surroundings](get_surroundings.md) lists water, lava and obsidian nearby.

## How it uses a bucket

### Where it clicks

- **To take**, it looks at a point of the water or lava that is in sight, near its surface if possible.
- **To pour**, it looks at the side of a block beside the place, as [place_block](place_block.md) does.
- What the crosshair would meet otherwise does not matter: no chest opens, and no mob is touched.
- The player sneaks. So the water comes beside a chest or a slab, and not into it.

### What is in hand

A bucket from elsewhere in the inventory changes places with what is in hand.

### Something in the way

It waits for at most 3 seconds:

- While the player has a screen open, or uses an item such as a shield.
- While a mob is where lava is to become obsidian.

### On the way

Until the click, everything is checked again in each tick. When it is no longer possible, the tool stops and says why.

### Confirmation

The client changes the place by itself first, and the server may undo it. So the reply comes only when the server has answered.

## What it does not do

### Taking

- **What flows** fills no bucket. The error names up to 3 sources that the player sees within 7 blocks of it.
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

## Limits

- **Water spreads** from where it is poured, up to 7 blocks far and down any drop. It washes off torches, crops and the like, and pushes the player. Take it back with the bucket.
- **Riding**: refused, because a player who sneaks gets off.
- **When the server undoes it**, vanilla does not always tell the client that the bucket is as before. Until the server next sends that slot, the wrong bucket is listed.

## Errors

- `INVALID_ARGUMENT`
  - An argument is missing, not a whole number, or not a text.
  - There is no such item, or `use` does not work with it.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NO_ITEM`: the player does not carry it, or no longer does; the reason lists what they carry to use.
- `CANNOT_REACH`
  - The place is too far away.
  - A block or another source is in front of it; the reason names it.
  - To pour, no side of a block beside the place is in sight, or something covers it.
- `NOT_ALLOWED`
  - What is there is no source.
  - One of the rules for pouring above.
  - The player is riding, or in adventure or spectator mode.
- `NOT_USED`
  - There is no room for the full bucket.
  - For 3 seconds something was in the way, the player had a screen open or the player was using an item.
  - The server undid it, or did not answer within 5 seconds.
  - The player respawned or changed dimension.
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
- `NOT_ALLOWED`: water onto a torch, into water, into lava, and in the nether.
- `NO_ITEM` and `INVALID_ARGUMENT`: a bucket that the player does not carry, a block and a helmet. The errors list what they carry to use.

Waiting and stopping:

- Lava waits while a villager is in the place. Pressing B then stops it: nothing is poured, and the keyboard input is back.
- When the server undoes it, the reply says so, also when that happens before the next tick, as with a server that is near.

### Not checked in the game

- A server that does not answer. That is a rule of its own in `ClickProgressTest`.
- Riding, and what the player may do in each game mode. `use` and `place_block` share that, and `PlaceBlockGameTest` checks it.
