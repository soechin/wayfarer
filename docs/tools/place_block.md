# place_block

Places one block that the player carries where they can see and reach, and answers when the server has confirmed that it is there. When the place is too far away or behind something, they first [walk to where they reach it](README.md#getting-within-reach). In creative mode it [takes the block by itself](README.md#blocks-in-creative-mode). For many blocks, such as a wall or a house, there is [build](build.md).

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: where the block goes. The player's feet are at the `y` of `pos` in `get_status`, and the block they stand on is one below, or at that `y` if it is a partial one such as a slab |
| `block` | Id of a block the player carries, or in creative mode of any block, as an item: `dirt`, `torch`. The id under which the block stands in the world works as well, and means that one: `oak_wall_sign` is an `oak_sign` on a wall. `minecraft:` in front may be left out. If it matters [how the block stands](#how-the-block-stands), with that as in commands: `oak_stairs[facing=east,half=top]` |

## Reply

```
OK placed=dirt pos=12,64,-5 left=16
```

| Key | Meaning |
|---|---|
| `placed` | The block as it is in the world, which can have another id than the item: a `torch` on a wall is a `wall_torch`. With the properties that `block` named, and the values they have now |
| `other_half` | Where the other half is when the block is [half of a large chest](#chests-side-by-side); left out otherwise |
| `you` | The block in which the player's feet are now. It is only there when that has changed, as after building up or a bridge |
| `left` | How many the player still carries, or `unlimited` in creative mode |
| `falls` | `true` when the block does not stay there, as sand with nothing below; left out otherwise |

Without the block, the error lists those that can be placed instead:

```
ERR NO_ITEM | you carry no stone; the blocks you carry: dirt n=20, oak_log n=1 | hint=use one of the blocks you carry; when none of them fits, get some first
```

## How it places

### From where the player stands

It does not walk around for a better sight, and at most to an [edge of the block the player stands on](#over-an-edge). The place has to be:

- within reach: 4.5 blocks from the eyes in survival mode
- in sight, also with the lower eyes of a sneaking player or from over the edge; for an empty place it is enough to see a side to click on beside it, such as through a narrow gap

Otherwise the player [walks to where it is both](README.md#getting-within-reach). When there is no such place, the error names the block that is in front and where it is.

### Where to click

As for any player, a block comes to a place by a click on what is there already, such as grass, or on the side of a block next to it.

It tries these in turn, and takes the first where the block holds:

1. what is there already
2. the block below
3. the blocks to the north, south, west and east
4. the block above

Vanilla decides where a click puts the block and whether it holds there.

Of a side it takes the lower half when it can see it, so that a slab ends up at the bottom.

### How the block stands

Vanilla decides that by where the player looks and what they click on. Some examples:

| Block | Property | What it depends on |
|---|---|---|
| Stairs | `facing` | They go up away from the player |
| Furnace, chest | `facing` | The front is toward the player |
| Stairs, trapdoor | `half` | `top` when placed against the upper half of a side, or from below |
| Slab | `type` | The same |
| Log | `axis` | It lies along the direction into the side it is placed against |

- When `block` names no property, the first click with which the block holds is taken.
- Otherwise the first with which it also stands as wanted. Up to 9 points on each side in sight are tried, first from where the player stands and then from over each edge.
- When there is none, the player [walks to where there is one](README.md#getting-within-reach), such as to the west of the place for `oak_stairs[facing=east]`. When there is no such place either, the error lists what can be had from where they stand:

```
ERR CANNOT_REACH | from where you stand, oak_stairs can only get facing=south,half=bottom; no way was found to a safe place from which it works | hint=place a block beside, below or above the place to put this one against, then call it again
```

The player really looks where they click. The server is never told another direction.

### Chests side by side

A chest becomes one large chest with a single chest to its left or right when both are of the same kind and face the same way.

- When `block` names no `facing`, it faces as that one does.
- The player sneaks, and then vanilla makes one of the two only with a click on the side of the chest that is there. When they do not see that side, they [walk to where they do](README.md#getting-within-reach).
- `chest[type=single]` stays apart.
- When they see that side from nowhere near, nothing is placed, and the hint says how to place a single one:

```
ERR CANNOT_REACH | from where you stand, you do not see the side of the chest at 12,64,-5 against which this one becomes the other half of a large chest; no way was found to a safe place from which it works | hint=to place it as a single chest, call place_block with chest[type=single]
```

Copper chests that are weathered differently are not of the same kind here, because vanilla would change one of them.

### Taking it in hand

As [break_block](break_block.md#taking-it-in-hand) does with a tool. The block stays in hand afterwards. What is in the off hand is never placed.

### Sneaking

The player sneaks from the first tick to the last, because then a click on a chest or a door places the block and does not open anything.

- One tick after they look at the spot, they click, so the server knows both by then.
- The player stands still meanwhile, jumps on the spot or walks to an edge of the block they stand on. They do not fall over it.

### Building up

When the block goes where the player stands, they jump and place it below them, as a player who builds a tower does.

- The click comes in the first tick in which the feet are above the block.
- When it did not work, they jump again, for at most 3 seconds.
- The reply comes when they have landed. `you` is one block higher then.
- Again with `y` one higher, the tower grows by one more block.

What fits around the player, such as a torch, is placed without a jump.

### Over an edge

From the middle of a block the player does not see its sides. Where there is nothing beside that block, they lean out over its edge and place whatever they see from there: beside the block they stand on, below that, or beside the next one, such as the edge of a roof. When there is more than one edge, the one toward the place comes first, and then those over which they see into the place.

A place where their body would be while they lean out has to wait. Afterwards they are back on the block, or on the new one when it goes on from theirs.

### Building a bridge

When the block goes beside the one they stand on, over a gap, they lean out as a player who builds a bridge does:

- They walk backwards toward the gap, looking down, for about half a second.
- With the middle of the body 0.1 blocks past the edge they see the side of the block, stop and click.
- `you` is on the new block then. Again with the next place, the bridge grows by one more block, also around a corner.
- The new block can be lower by up to 0.6 blocks, such as a slab or mud. With the next place they first step down onto it.
- When they see enough before they get to the edge, such as a torch below the gap, they click from there. `you` is left out then, and to go on they first have to `goto` the new block.

Vanilla does not let a sneaking player walk off an edge. They also stop so early that they do not slide off it when a pause ends the sneaking.

When the new block is not there to stand on, because the server took it back, because it fell, or because it is a torch or the like, the player walks back until the whole body is on the old one. Then the reply comes.

### Planting

What the player plants is a block as well. `block` is the id of the item, and `placed` is the plant:

| `block` | The place is | `placed` |
|---|---|---|
| `wheat_seeds`, `carrot`, `potato`, `beetroot_seeds` | on top of `farmland`, which [use](use.md#changing-a-block) makes with a hoe | `wheat`, `carrots`, `potatoes`, `beetroots` |
| `melon_seeds`, `pumpkin_seeds` | the same; the melon or pumpkin grows beside it, where there is room | `melon_stem`, `pumpkin_stem` |
| `nether_wart` | on top of `soul_sand` | `nether_wart` |
| saplings, `sweet_berries` | on top of dirt, a `grass_block` or the like | the sapling, `sweet_berry_bush` |
| `cocoa_beans` | beside a jungle log | `cocoa` |

[get_surroundings](get_surroundings.md#ripe-crops) lists them when they are ripe. For a whole field there is [farm](farm.md).

### Clicking

One press of the use key; vanilla does the rest, so the server sees the same as from any player.

This works with the mouse free, too, and the player's own mouse movements do not disturb it.

### Something in the way

It waits, for at most 3 seconds, while:

- a mob is in the place or in front of it
- the player has a [screen with items](README.md#while-a-screen-is-open) open and the block is outside the hotbar
- the player has any screen open and the block is a sign, which opens one itself
- the player uses an item, such as a shield

### Checks on the way

Every tick until the click, all that is needed at the start must still hold. Otherwise it stops.

### Confirming

The client puts the block there by itself first, and the server can take it back. The tool answers only when the server has answered.

### Ending

When it ends for any reason, the keyboard input comes back.

## What it refuses

Any block may be placed, also ones that are hard to get. The rules keep the player safe, or name what vanilla does not do.

The first one that applies is the reason in the reply:

1. **The place is taken**: there is a block that vanilla does not replace.
2. **Outside the world**: above, below or beyond its border.
3. **Where the player stands**, when a jump does not help:
   - They are only partly in the place, as at the edge of a block beside it. They would come down on the edge of the new one. The hint then is to step out of it with [goto](goto.md).
   - They cannot jump, as in the air or in water, or not high enough. A jump gets the feet 1.25 blocks up, so a whole block cannot be placed above the slab they stand on; a second slab can.
   - There is something above that the jump or standing there afterwards would take them into: a block, lava, water or the like. The room has to be one block higher than the player, and more with Jump Boost.
   - They would come down on something goto does not stand on, such as magma, a fence or a chest.
4. **The block does not hold there**: a torch without a wall or a floor.
   - A bed, a door or a tall plant whose other half has no room: the reason says where that would come to and what is there. The other half of a bed comes to the side to which the player looks, so the hint is to stand on another side of the place. That of a door or plant comes above it.
5. **What hurts the player**: a wither rose, a sweet berry bush or powder snow where they stand, for which they need not jump. That also holds when only a part of the body is in the place.
6. **Over the edge**, when the player cannot lean out there:
   - The body would get into something such as lava. With a block at the height of the eyes they see no side from there, and [walk to where they see one](README.md#getting-within-reach).
   - The body would be in the way, as of a whole block beside the slab they stand on. A second slab can be placed there.
7. **What takes the floor away**: gravel, sand or the like below the player floats, and falls when a block beside it changes, as when a torch is put on it. When the new block holds the player instead, it is placed.
8. **What would come down on the player**: the block itself, such as sand above the head, or gravel, an anvil or the like that floats beside the place, as in a cave ceiling, and falls when a block beside it changes. Only what is within 6 blocks of the place is looked at.

## Limits

- **Bridges** go straight on at the same height, not diagonally and not up.
- **At the edge a push is a fall**: a mob that hits the player there, or an arrow, can throw them off. The same holds for a pause: the player then stays where they are, up to 0.2 blocks past the edge, or a bit more with Speed.
- **Scaffolding** below the player lets them sink into it by a block, because they sneak. [They get out again](README.md#on-a-ladder) with the next tool that walks. From its top neither a bridge nor a block below them works.
- **A sign** stays empty; [write_text](write_text.md) writes on it. The screen that the game opens to write on it is closed at once, also when it opens only after the call is over. The mouse stays free if it was.
- **Honey** below the player makes the jump too low. That is only noticed after 3 seconds, with `NOT_PLACED`.
- **How a block stands** is limited to what a player gets from where they are. For stairs that go up to the east the player has to be to the west of them.
- **Rails** lie as the server decides once they are there, by the rails beside them. Ask for them without `shape`: one that goes up or around a corner is refused, and a straight one can change.
- **What is used up at once** looks as if the server took it back: lit tnt beside redstone that is on, or the head of a golem. The reply is `NOT_PLACED` then.
- **Lily pads and frogspawn** are not placed, because vanilla puts them on the water the player looks at and not against a block.
- **Water, lava and fire** are not blocks to place. The error for them points to [use](use.md) with a bucket or flint and steel.
- **Riding**: refused, because a player who sneaks gets off.
- **Flying** in creative mode: a player who sneaks sinks, for the few ticks that it takes.
- **Paused right after the click**, before the server has answered: the block is still placed. The error then says that there was a click.
- **When the server takes a block back**:
  - Vanilla does not tell the client that the player still has it. Until the server next sends that inventory slot, one too few is counted, and the last one is not found.
  - If it was sand with nothing below, the reply is `OK` with `falls=true` all the same. Sand that was placed falls at once, so the place is empty either way, and the tool does not tell the two apart. When the server took it back, no sand has come down below, and the player still has it.

## Errors

- `INVALID_ARGUMENT`
  - An argument is missing, not a whole number, or not a text.
  - `block` is not written as above, or in creative mode no item of that name places a block.
  - The block has no such property; the reason lists those it has.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while placing.
- `NO_ITEM`: the player carries no such block, or no longer does. In creative mode only when there is no room for it in the inventory.
- `CANNOT_REACH`
  - The player does not [get within reach](README.md#getting-within-reach) of the place.
  - A block is in front of it from everywhere near.
  - From nowhere near a side of a block beside it is in sight.
  - The block can stand as wanted from nowhere near; the reason lists how it can from here.
  - From nowhere near the side of the chest is in sight that it is to [become one with](#chests-side-by-side).
  - One of these comes true while placing.
- `NOT_ALLOWED`
  - One of the rules above.
  - A lily pad or frogspawn.
  - The player is riding, or in adventure or spectator mode.
- `NOT_PLACED`
  - For 3 seconds something was in the way, no jump got the player out of the place, they did not get to the edge, the player had a [screen with items](README.md#while-a-screen-is-open) open and the block was outside the hotbar, or the player was using an item.
  - The server took the block back, or did not answer within 5 seconds.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while placing.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while placing.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### PlaceBlockGameTest

On a platform at y=250, with nearly every reply exactly as expected.

Placed:

- With the mouse in the game and with the mouse free, and while the mouse keeps moving, dirt from another slot is placed on the floor. It is there on the server, and the keyboard input is back.
- Dirt against a wall.
- With a full hotbar, dirt from the inventory changes places with what is in hand, on the server too.
- Dirt against a chest, which stays closed.
- Two signs one after the other, with the mouse in the game and with the mouse free. The screen to write on them closes, and the mouse stays as it was.
- A sign whose call is cancelled right after the click: the reply tells of the click. The screen, which opens only after that, closes too.
- B in the very tick in which the screen of a sign opens, while the call goes on and after it was cancelled. It pauses the AI, and the screen closes.
- Dirt replaces grass and water.
- Dirt between two blocks, where the player sees no more than the top of the one behind.
- A second slab goes onto the first.
- A sponge beside water, which is a `wet_sponge`.
- A bed, although it would not fit the way the player looked before.
- A bed with stone to the south, and a door and a sunflower with stone above: the exact error, with the place of the other half and the stone there.
- A torch on a wall, which is a `wall_torch`.
- An `oak_wall_sign`, for which the player carries an `oak_sign`: with only a floor it is refused, because it would become an `oak_sign` there, and with a wall it is placed. A `water_cauldron` is none that the item of the empty one places.
- Sand above nothing is said to fall, and on sand it stays.
- Three blocks of a bridge from the middle of the last block, the third around a corner. The replies say where the player is, and they stand on the bridge.
- A slab beside the slab the player stands on.
- Two slabs of a bridge from a whole block, dirt from the edge of a block with a carpet on it, and dirt over a torch.
- A torch and sand over the edge of blue ice: the player is back on the block.
- Between a floor and two walls: stairs with the lower half at the top and at the bottom, and a log along each axis, also on the server.
- A door with the hinge on either side.
- A chest with `type=single` beside another one, so that they do not become one large chest.
- A chest beside a single one: the two halves are on the server, and the reply says where the other one is. The same from in front of the one that is there, where the player has to walk to see its side, and from behind it, without `facing`.
- A chest beside a large one, in front of a single one, or back to back with one stays single, and so does a trapped chest beside a chest. The large one stays as it is.
- Stairs that face to the side, from the edge of a block, also on the server.
- Dirt from over the edge below the block beside the player's, and beside the next one: the player is back on the block.
- Dirt two below the edge of a corner, from a little beside the middle of the block: they lean out over the edge from which they see the place, and not over the other one.
- Dirt under the player's feet, and again on that with just enough room above. The replies say where the player is, and they stand on the block.
- A slab under the player's feet, and a second one on it.
- Dirt under the feet on gravel that floats: the gravel falls, and the dirt holds the player.

`NO_ITEM` and what is not placed:

- Without stone, the reply lists what the player carries.
- For water, it points to `use`.
- A lily pad is refused.

In creative mode:

- Stone and planks with an empty inventory: both are placed, and the player then carries one of each, on the server too.
- An id that does not exist and `water` are refused, with the next step.
- Dirt while the inventory is open: nothing is taken until it is closed.
- With a full inventory, stone takes the place of the dirt. The sticks and a block with a name stay, and without the dirt the reply says that there is no room.

`CANNOT_REACH`:

- A place in the air.
- A place out of reach that is in the air. The player does not walk there, because they could not place it from anywhere. On the floor below it they walk closer and place it.
- A place behind a wall without a way around.
- Stairs upside down with only a floor to place them on. For stairs that face to the side, the player walks to that side and places them.
- A place over the edge of the platform, with a block at the height of the eyes above it. The player walks to where they see a side, and places it.
- A torch that has to face to the north, with only a floor.
- A chest in a niche beside a single one, whose side shows from nowhere. With what the hint says, it is placed as a single one.
- A place with nothing beside it but a block beyond the border of the world.

`INVALID_ARGUMENT`:

- A log with `facing`, and brackets without a value.

`NOT_ALLOWED`:

- Where stone is.
- The player's own place:
  - with stone or lava right above the head
  - with a magma block
  - with a wither rose, sweet berries or powder snow; in front of the player a wither rose is placed
  - with dirt, when they stand on a slab
  - with lava one block higher, when they have Jump Boost
- A place that the player is only partly in. After the `goto` of the hint they are out of it.
- Over the edge, with lava above that place.
- Over the edge of a slab, with dirt, also at the end of a bridge of slabs.
- A torch on floating gravel that the player stands on.
- A torch below a ceiling.
- A place outside the world, above it and beyond its border.
- Sand above the head.
- Dirt beside floating gravel that reaches above the head.

Waiting and stopping:

- Where a villager stands it gives up after 3 seconds. When they go away before that, the block is placed.
- Pressing B stops it: nothing is placed, and the keyboard input is back. The same in the middle of a jump, and at the edge of blue ice, where the player does not slide off.
- When the dirt is gone from the inventory, or another block comes to the place, it stops with the error for that.
- While the inventory is open, dirt from the hotbar is placed. For dirt from outside it waits and moves nothing.
- While the inventory then stays open, or the player holds up a shield, it gives up after 3 seconds and says so.

The server and game modes:

- When the server takes the block back, the reply says so, also when that happens before the next tick, as with a server that is near. When that was the block under the feet, the player stands on the floor again. When it was to go on with a bridge, they are back on the last block, also on blue ice.
- On a pig and in adventure mode it refuses.
- In creative mode it places without using up the block.

### FarmingGameTest

On the same platform:

- A wooden hoe makes farmland of a `grass_block`, and `wheat_seeds` are planted on it. `get_surroundings` lists the wheat only when bone meal has made it ripe. `break_block` harvests it, and the farmland is still there.
- All of the [table above](#planting), with `oak_sapling` for the saplings, on the server, too.
- `NOT_ALLOWED`: `wheat_seeds` on dirt that is not tilled.

### Not checked in the game

- A server that does not answer. That is a rule of its own in `ClickProgressTest`.
- What happens while flying.
