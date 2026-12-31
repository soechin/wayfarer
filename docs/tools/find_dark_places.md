# find_dark_places

Where in a box it is so dark that monsters appear, so that the AI knows where a torch is missing in and around its home.

## Arguments

| Name | Meaning |
|---|---|
| `x1`, `y1`, `z1` | One corner of the box |
| `x2`, `y2`, `z2` | The opposite corner |

- The corners are those of [inspect_area](inspect_area.md#arguments).
- The box has at most 32,768 blocks, such as 40 by 20 by 40: a large house with what is around it.

## Reply

```
OK from=-14,60,-30 to=25,79,9
- dark_always n=38 pos=6,61,-12 dir=n dist=10 others=6,61,-27;-9,61,-14
- dark_at_night n=412 pos=0,64,-3 dir=here dist=0 others=14,64,-3;0,64,-17;-13,64,-2;7,65,-24;20,63,-13
```

| Part | Meaning |
|---|---|
| `from`, `to` | The lowest and the highest corner of the box |
| `dark_always` | Places where monsters appear by day as well, such as in a cave or a closed room |
| `dark_at_night` | Places that the sky lights by day, so that monsters appear only at night and in a thunderstorm |
| `n` | How many such places there are; left out when it is one |
| `pos`, `dir`, `dist` | The nearest of them, as in [get_surroundings](get_surroundings.md#lines) |
| `others` | Up to 5 more, nearest first |
| `none` | `true` when there is no such place |
| `partly_loaded` | `true` when the game does not know [the light in a part of the box](#what-the-game-knows), with a `hint` to go closer; left out otherwise |

A place is the block above the floor.

### Which places it names

A dark cave has hundreds of places, and one torch lights many of them. So the reply names only places that are at least 14 blocks apart, counted along the three axes: a torch gives 14 light, and it gets 1 weaker with every block. Each place that is named needs a light of its own. The others are only counted.

Walls are not taken into account. Of two dark rooms side by side only one can be named, and the other one comes with the next call, when there is light in the first.

## What counts as dark

It asks what vanilla asks before it lets a monster appear (`NaturalSpawner`, `Monster.isDarkEnoughToSpawn`), with the numbers of the dimension:

| Dimension | Light from blocks | Light from anything |
|---|---|---|
| Overworld | 0 | at most 7 |
| Nether | any | at most 7 |
| End | 0 | any |

- By night 4 of the 15 light from the sky are left (`timeline/day.json`), and 5 in a thunderstorm. So the open is dark enough then.
- The floor has to hold a monster and there has to be room for a zombie, which is two blocks high. So glass, slabs in the lower half, leaves, rails and water do not count.
- The nearer the light is to these limits, the more seldom a monster appears. The reply does not tell how seldom.

### What the reply does not show

- Monsters that do not go by light: slimes, phantoms, patrols, and in the Nether piglins, hoglins, ghasts and magma cubes.
- Drowned, which appear in dark water.
- Biomes where no monsters appear at all, such as mushroom fields. The server does not tell the client which these are.
- That monsters appear only 24 to 128 blocks away from the player.

## What the game knows

The game works out the light of a chunk a few frames after it has got it. Until then, and for chunks that are not loaded, the reply says `partly_loaded=true` and leaves out the places there.

It takes 1 to 12 ms, and up to 46 ms at the first call after a start of the game (measured on an Apple M6, with the largest box, the longest times with a floor in every third layer).

## Errors

- `INVALID_ARGUMENT`
  - A coordinate is missing or not a whole number.
  - The box has more than 32,768 blocks; the reason says how long its sides are, and the limit.
- `NOT_IN_WORLD`: outside a world.
- `PAUSED`: while paused.
- `TIMEOUT`: the game is busy.

## Tests

### FindDarkPlacesGameTest

- On the title screen the reply is exactly the `NOT_IN_WORLD` error.
- With a closed room of stone beside a small floor at y=250, the whole reply is exactly as expected: the floor of the room is always dark, and the floor outside and the roof at night.
- The server lets a zombie appear at just as many places: by day only in the room, and at midnight at all of them. For that the test asks vanilla itself 500 times at each place, without any monster.
- A slab, glass, a rail or leaves on the floor of the room, or a block above it, make it one place less.
- With a torch in the room, the reply about it is `none=true`.
- A box of 33 by 32 by 32 is refused.
- When the game does not know the light of the chunk to the west, or has not loaded it, the reply has `partly_loaded=true` and only the place beside it.

### Not checked in the game

- The Nether and the End, and which places of a large cave are named. Unit tests check them.
