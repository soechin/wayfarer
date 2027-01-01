# sleep

Sleeps in a bed until the morning, and makes it the spawn of the player.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Block position of the bed. Either half will do |

## Reply

```
OK slept=true spawn=set
OK slept=false spawn=set
OK slept=true spawn=unchanged bed=gone
```

| Key | Meaning |
|---|---|
| `slept` | `true` when the player slept and it is morning; `false` by day |
| `spawn` | `set` when the player comes back to life at this bed from now on, `unchanged` for a straw bed |
| `bed` | `gone` when the bed broke after sleeping; left out otherwise |

That it is day again comes as an [event](README.md#events).

## When it can be used

| | What it does |
|---|---|
| At `dusk`, `night` and `dawn` | The player sleeps, and the spawn is set |
| In a thunderstorm, also by day | The same; it also ends the storm |
| By day | Only the spawn is set. Worth it before going somewhere dangerous, such as the nether |

- The parts of the day are those of [get_surroundings](get_surroundings.md#time-of-day).
- A `straw_bed` does not set the spawn. It is gone as soon as the player gets up, so by day it is of no use and the tool refuses.

### What keeps the player from sleeping

The server decides, and the reply says why:

- **Monsters** less than 8 blocks to the side and 5 up or down from the head of the bed. The error lists them like [get_surroundings](get_surroundings.md#lines):

  ```
  ERR NOT_ALLOWED | you cannot sleep while monsters are near red_bed at 0,64,2: zombie pos=3,64,0 dir=e dist=3; the bed is your spawn now | hint=attack them, then call sleep again; when that fails too, sleep in a bed that is farther than 8 blocks away from them
  ```

- **A block above the bed** that leaves no room, such as stone. Glass does not matter.
- **Somebody else in the bed**, a player or a villager. The error names the nearest bed within 32 blocks in which nobody sleeps and that has room above it, or says that there is none:

  ```
  ERR NOT_ALLOWED | somebody sleeps in red_bed at 0,64,2 | hint=call sleep with the nearest free bed, blue_bed at 3,64,4
  ```

- **Too far away**: the player is more than 3 blocks to the side or 2 up or down from both halves of the bed, and does not [get closer](README.md#getting-within-reach).

In the **nether and the end** a bed explodes when somebody uses it, and a straw bed just breaks. The tool refuses there and does not touch the bed.

## How it sleeps

- The player looks at the bed, clicks on it and stands still. It does not matter what they have in hand.
- Alone, the night is over after about 5 seconds.
- With others in the game, enough of them have to sleep too. The player waits in bed for them, for 2 minutes at most. When the server has said how many sleep, the error names that number and how many it takes.
- When enough sleep, or the server says nothing about it, and the night does not pass within 10 seconds, the player gets up and the reply says so.
- When the player wakes up earlier, such as because something hurt them, it stops and says so.
- When the player pauses the AI, a mob attacks, or the AI cancels the call, the player leaves the bed at once.
- Whatever ends it once the player has lain down, the error says that the bed is the spawn now, or that a straw bed is gone.
- Vanilla opens the chat in bed. It closes when the player gets up, and the mouse is as it was before.

### Keys in bed

- **B** pauses the AI as long as nothing is written in the chat. After that it is a letter like any other.
- **Esc** and the button Leave Bed get the player up, as in vanilla. The AI is not paused.
- A message that the player has begun stays open when they get up.

## Limits

- **Zombified piglins** near the bed are always listed with the monsters, but they matter only when they are angry at the player. The game does not tell the client whether they are.
- **Dimensions of other mods**: beds are refused there. On a server the client does not know whether they explode, so the error says only that they may.
- **Paused right after the click**, before the server has answered: the player lies down for a moment and gets up again. Then the game takes the mouse. The error says that the bed may be the spawn now, or may be gone.
- **A chat message in bed that begins with B** pauses the AI, also when the player went to bed by themselves.

## Errors

- `INVALID_ARGUMENT`: `x`, `y` or `z` is missing or not a whole number.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `CANNOT_REACH`
  - The player does not [get within reach](README.md#getting-within-reach) of the bed, or something is in front of it from everywhere near.
  - There is no bed at that position. The error says what is there.
- `NOT_ALLOWED`
  - Monsters are near. The spawn is set all the same, and the error says so.
  - A block leaves no room above the bed, or somebody sleeps in it.
  - It is day and the bed is a straw bed.
  - The player is in the nether, in the end or in a dimension of another mod.
  - The world does not let anybody sleep through the night: the game rule `players_sleeping_percentage` is over 100, or time stands still with `advance_time` off.
  - The player is in spectator mode.
- `NOT_SLEPT`
  - Too few others went to bed within 2 minutes, or the night did not pass within 10 seconds although enough sleep.
  - The player woke up before the night was over.
  - The player had a screen open or something was in the way, such as a mob, for 3 seconds.
  - The server did not answer the click for 5 seconds.
  - The player changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### SleepGameTest

On a platform at y=250. Every reply is exactly as expected. Every time, the player is out of bed on the client and on the server afterwards, no screen is open, the mouse stays free, and the keyboard input is back.

Sleeping:

- By day at the head and at the foot of a bed: only the spawn is set.
- At night: the player lies in bed, then it is day and the spawn is set.
- In a straw bed: by day it is refused. At night the player sleeps, the bed is gone, and the spawn is the old one.

Refused:

- `CANNOT_REACH`: a position without a bed. To a bed that they reach, but that is too far away to lie down in, the player walks, and sleeps.
- `NOT_ALLOWED`: stone above the head of the bed.
- `NOT_ALLOWED`: a bed that is occupied, clicked on at each half. Of three others, the error names the free one, which is the farthest, and the player sleeps in it. Without others, the error says that none is free.
- `NOT_ALLOWED`: a zombie near the bed. The error says where it is, and the spawn is set.
- `NOT_ALLOWED`: a bed and a straw bed in the nether. Both stay.

Leaving the bed:

- Pressing B in bed pauses the AI. The letter does not stay in the chat. The error says that a bed is the spawn now, and that a straw bed is gone.
- Cancelling in bed.
- Cancelling while the player writes a message. B is a letter in it, and the message stays open.
- `NOT_SLEPT`: the night does not pass for 10 seconds, and something hurts the player.
- `NOT_ALLOWED`: a world in which nobody can sleep through the night, and one in which time stands still.

### SleepTogetherGameTest

With another player in the game, and a bed for each:

- The player lies in bed for 15 seconds while the other one is awake. Once that one lies down, the night passes.
- When the other one lies down first, the night passes as soon as the player does.
- When the other one stays awake, the player gets up before the call has taken too long, and the error says that 1 player slept and that it takes 2.

### Not checked in the game

- A thunderstorm.
- Pausing after the click but before the server has answered. In the test the answer comes within the same tick.
