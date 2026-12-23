# place_block

Places one block that the player carries where they can see and reach, and answers when the server has confirmed that it is there.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: where the block goes. The player's feet are at the `y` of `pos` in `status`, and the block they stand on is one below |
| `block` | Id of a block the player carries, as an item: `dirt`, `torch`. `minecraft:` in front may be left out |

## Reply

```
OK placed=dirt pos=12,64,-5 left=16
```

`placed` is the block as it is in the world, which can have another id than the item: a `torch` on a wall is a `wall_torch`. `left` is how many the player still carries. `falls=true` comes with it when the block does not stay there, as sand with nothing below.

The AI does not see the inventory, so without the block the error lists those that can be placed instead:

```
ERR NO_ITEM | you carry no stone; the blocks you carry: dirt n=20, oak_log n=1 | hint=use one of the blocks you carry, or get some first
```

## How it places

- **From where the player stands**: it does not walk. The place has to be within reach, 4.5 blocks from the eyes in survival mode, and in sight, also with the lower eyes of a sneaking player. When something is in front, the error names that block and where it is.
- **Where to click**: as for any player, a block comes to a place by a click on what is there already, such as grass, or on the side of a block next to it. It tries what is there first, then the blocks below, to the north, south, west and east, and above, and takes the first where the block holds. Vanilla decides where a click puts the block and whether it holds there. Of a side it takes the lower half when it can see it, so that a slab ends up at the bottom.
- **Taking it in hand**: as [break_block](break_block.md) does with a tool. The block stays in hand afterwards.
- **Sneaking**: the player sneaks from the first tick to the last, because then a click on a chest or a door places the block and does not open anything. One tick after they look at the spot, they click, so the server knows both by then. The player stands still meanwhile, and does not fall over an edge.
- **Clicking**: one press of the use key; vanilla does the rest, so the server sees the same as from any player. This works with the mouse free, too, and the player's own mouse movements do not disturb it.
- **Something in the way**: while a mob is in the place or in front of it, the player has a screen open or the player uses an item, such as a shield, it waits, for at most 3 seconds.
- **Checks on the way**: every tick until the click, all that is needed at the start must still hold. Otherwise it stops.
- **Confirming**: the client puts the block there by itself first, and the server can take it back. The tool answers only when the server has answered.
- **Ending**: when it ends for any reason, the keyboard input comes back.

## What it refuses

Any block may be placed, also ones that are hard to get. Only one rule is there to keep the player safe, the last; the others name what vanilla does not do. The first one that applies is the reason in the reply:

1. **The place is taken**: there is a block that vanilla does not replace.
2. **Outside the world**: above, below or beyond its border.
3. **Where the player stands**, unless the block fits around them, as a torch does.
4. **The block does not hold there**: a torch without a wall or a floor, or a bed without room for its other half.
5. **What would come down on the player**: the block itself, such as sand above the head, or gravel, an anvil or the like that floats beside the place, as in a cave ceiling, and falls when a block beside it changes.

## Limits

- **No bridges yet**: from the middle of a block the player cannot see its sides, so nothing can be placed next to it over a gap. It works from the edge of a block, but [goto](goto.md) does not stop there.
- **No towers yet**: it does not jump to put a block below the player.
- **Direction**: the AI cannot choose which way stairs, a furnace or a bed faces, or whether a slab goes to the top. Vanilla turns it by where the player looks and clicks.
- **Lily pads and frogspawn** are not placed, because vanilla puts them on the water the player looks at and not against a block.
- **Riding**: refused, because a player who sneaks gets off.
- **Flying** in creative mode: a player who sneaks sinks, for the few ticks that it takes.
- When the server takes a block back, vanilla does not tell the client that the player still has it. Until the server next sends that inventory slot, one too few is counted, and the last one is not found.
- When the server takes back sand with nothing below, the reply can still be `OK` with `falls=true`: the place is empty either way.

## Errors

| Code | When |
|---|---|
| `INVALID_ARGUMENT` | An argument is missing, not a whole number, or not a text |
| `NOT_IN_WORLD` | Outside a world, or the player left the world while placing |
| `NO_ITEM` | The player carries no such block, or no longer does |
| `CANNOT_REACH` | The place is too far away, a block is in front of it, or no side of a block beside it is in sight. The same if that changes while placing |
| `NOT_ALLOWED` | One of the rules above; a lily pad or frogspawn; or the player is riding, or in adventure or spectator mode |
| `NOT_PLACED` | For 3 seconds something was in the way, the player had a screen open or the player was using an item; the server took the block back or did not answer within 5 seconds; the player respawned or changed dimension; or the AI cancelled the call (it does not see this reply) |
| `DEAD` | The player is dead, or died while placing |
| `BUSY` | A goto, break_block or place_block is already running |
| `PAUSED` | The player paused the AI, before or while placing |
| `TIMEOUT` | It did not end in the time it can take, for example because a singleplayer game stayed paused; it is cancelled |

## Tests

- `PlaceBlockGameTest`: on a platform at y=250, with nearly every reply exactly as expected. With the mouse in the game and with the mouse free, and while the mouse keeps moving, dirt from another slot is placed on the floor, is there on the server, and the keyboard input is back; so is dirt against a wall. With a full hotbar, dirt from the inventory changes places with what is in hand, on the server too. A chest that dirt is placed against stays closed. Dirt replaces grass and water, and a second slab goes onto the first. A bed is placed although it would not fit the way the player looked before, and a torch on a wall is a `wall_torch`. Sand above nothing is said to fall, and on sand it stays. Without stone, the reply lists what the player carries, and a lily pad is refused. A place in the air, one out of reach and one behind a wall give `CANNOT_REACH`; so does one over the edge of the platform from the middle of a block, while from the edge of that block it works. Stone, the player's own place, a torch below a ceiling, sand above the head and dirt beside floating gravel that reaches above the head give `NOT_ALLOWED`. Where a villager stands it gives up after 3 seconds; when they go away before that, the block is placed. Pressing B stops it: nothing is placed, and the keyboard input is back. While the inventory is open it waits and moves nothing. When the server takes the block back, the reply says so, also when that happens before the next tick, as with a server that is near. On a pig and in adventure mode it refuses, and in creative mode it places without using up the block.
- Not checked in the game: a server that does not answer, which is a rule of its own in `PlaceProgressTest`; a place outside the world, which is one in `PlaceRulesTest`; and what happens while flying.
