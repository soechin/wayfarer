# take_picture

Shows the AI a picture of the world, from the eyes of the player or from above them: what the house looks like that it has built, what the land is like, what a mob looks like. The other tools only tell which block is where.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | The block in the middle of the picture, near or far |
| `up` | How many blocks straight above the eyes the camera is, 0 to 64. 0 or left out: the picture is from the eyes |

- From the eyes, what is between the player and the block hides it, as for any player. For another side of a house the player has to go there with [goto](goto.md) first.
- From above, the player stays where they are, and roofs between them and the camera do not matter. Straight down from 64 blocks the picture shows about 90 blocks from top to bottom, and a block of the ground is 5 pixels wide.

## Reply

A line of text, and after it the picture:

```
OK pos=-416,71,-320 camera=-416,102,-320 dir=n dist=40 time=day weather=clear
```

| Part | Meaning |
|---|---|
| `pos` | Where the player stands |
| `camera` | Where the camera was. Left out when the picture is from the eyes |
| `dir` | In which direction the camera looked, such as `n` or `sw`. When it looks down, this is where the top of the picture is; straight down that is north |
| `dist` | How many blocks the block in the middle is away from the camera |
| `time`, `weather` | As in [get_surroundings](get_surroundings.md), so that the AI knows why it is dark. Left out outside the overworld |
| `not_loaded` | `true` when the game has not loaded the block in the middle, with a hint to go closer; left out otherwise |
| `incomplete` | `true` when [not all of the land was drawn in time](#how-it-is-taken), with a hint to call it again; left out otherwise |

## The picture

- Only what is in the world is in it: neither the hand of the player nor the HUD, the chat, the [marks](README.md#on-the-screen) of the mod or the outline of the block at which the player aims.
- The player is in it from above, but not from their own eyes, also when they have chosen the view from behind (F5).
- It is as dark as the world. At night and in a cave without light there is little to see.
- It shows what the player would see there with the settings of the game, such as the field of view and the render distance.
- It is a JPEG file in the shape of the game window, and has at most as many pixels as 854 × 480. A larger window is scaled down to that; a smaller one stays as it is.
- The mod keeps it in no file. Claude Code saves a copy of each one beside its record of the conversation, in `run/claude-home` under `tool-results`.

## How it is taken

Only the camera turns or goes up. The player keeps looking where they did, so neither the server nor an enderman notices anything.

The game draws land only when the camera looks there. So the camera waits until everything in the picture has been there for a quarter of a second. In a village that took 1 to 2 seconds in all where it had not looked before. After 5 seconds the picture is taken in any case.

Meanwhile, the screen of the player shows what the camera sees. Then it goes back to where they look, and at once when the AI cancels the call.

It is no [action](README.md#fighting-back): it also works while the player walks, works or fights, and they go on with that. When the AI asks for several pictures at the same time, they are taken one after the other.

## Errors

- `INVALID_ARGUMENT`
  - A coordinate is missing, or one of the numbers is not whole.
  - `up` is less than 0 or more than 64.
- `NOT_ALLOWED`: with `up`, the camera would be inside a block that one cannot look through, such as the rock above a cave. The reason names the block.
- `NOT_IN_WORLD`: not in a world.
- `PAUSED`: while paused.
- `TIMEOUT`: when the game does not draw anything, such as when it is busy.

## Tests

### TakePictureGameTest

High in the air, with a red wall behind the player and a yellow one before them, at noon:

- On the title screen the reply is exactly the `NOT_IN_WORLD` error.
- A picture of the wall behind the player is red in each pixel, although they hold a block in their hand, and the whole text is exactly as expected.
- One of the wall before them is yellow in each pixel, without the outline of the block at which they aim.
- During each of these pictures the player does not turn, neither in the game nor for the server, and in the next tick the camera looks where they do.
- A block that has just been placed is in the picture.
- Two calls at the same time each get their own picture.
- For a block 100,000 blocks away the reply has `not_loaded=true`.
- With the view from behind, the player is not in the picture, and afterwards the view is from behind again.
- From 20 blocks above, the floor to the north of the player is at the top of the picture, that to the south at the bottom, and the player is in the middle.
- With a block of stone in place of the camera it refuses and names the stone. From above that block the block is in the picture.
- While the player breaks a block, neither its frame nor its tint is in the picture, and the block is broken all the same.

### Not checked in the game

- A picture that is `incomplete`, and a call that is cancelled. When a picture counts as complete is checked by [unit tests](../unit-tests/picturing.md).
- Pictures at night and in caves, during a walk or a fight, and with the window minimized.
