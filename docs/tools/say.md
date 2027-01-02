# say

Says something in the chat of the game. What the other players say there comes to the AI as [an event](#what-other-players-say).

## Arguments

| Name | Meaning |
|---|---|
| `text` | What to say, at most 251 characters. A line break becomes a space |

## Reply

```
OK said="[AI] I am at 12 64 -5"
```

| Key | Meaning |
|---|---|
| `said` | What the players read, with `[AI]` before the text. In the reply `"` becomes `'` |

It comes when the server has shown the message in the chat.

- The message stands under the name of the player, as those of the user do. `[AI]` tells the others that it is from the AI. It stands there once, also when the AI gives it as a part of the text.
- All players read it. There is no message to one player alone.
- It needs no keys and no screen: the AI talks while it walks, mines or fights, and what the user is typing in the chat stays as it is.
- There is at least a second between two messages, because servers throw out who sends too many too fast. A message that comes sooner waits that long.

## What other players say

It comes at the end of the next success, whatever tool it is from, as all [events](README.md#events) do:

```
OK pos=12,64,-5
events
- player_said name=Alex text="where is the mine?"
- player_said name=Alex private=true text="only for you"
```

| Key | Meaning |
|---|---|
| `name` | Which player has said it. The user talks to the AI outside of the game, and the description says so |
| `private` | `true` when they have said it to the player alone, as with `/msg`; left out otherwise |
| `text` | What they have said, in one line. Nothing in it can look like another part of the reply, as in [read_text](read_text.md) |

- Of more than 20 messages it tells only the last 20, and before them `chat_left_out` with `n`, how many there were before.
- It ends no work. During a long one, such as `mine`, the AI hears of it when that is done.
- It does not wake an AI that has stopped and waits for the user. That one hears of it with its next call.
- What was said before the AI connected is not told.
- What the user types in the chat of the game is not told. They talk to the AI outside of it.
- What no player says is not told, such as `/say` from the console of a server. A `/msg` of somebody who plays without being logged in to an account counts as such, because the server does not tell then which player it was. So it is on a server where a plugin shows what players say as its own messages.

## Errors

- `INVALID_ARGUMENT`: `text` is missing, has more than 251 characters, or has one that the game does not take, such as `§`. Or it begins with `/`, which would be a command; this tool gives none.
- `NOT_IN_WORLD`: outside a world.
- `NOT_ALLOWED`: the chat is turned off in the options of the game, or for the account of the user.
- `NOT_SAID`: the server has not shown the message within 5 seconds, for example because it does not let the player talk or stands still. It may have shown it in another way.
- `PAUSED`: the user has [paused](README.md#pause) the AI.
- `TIMEOUT`: the game is busy.

## Tests

### SayGameTest

Somebody else is in the world. Every reply is exactly as expected.

- On the title screen it is the `NOT_IN_WORLD` error.
- Three messages in a row, with a line break, in Chinese with quotes, and with 251 characters: the server shows them under the name of the player with `[AI]` before them, and they take at least two seconds. Neither they nor what the user types are told as events.
- What the other player says, to all and to the player alone, is told once.
- While the player walks, the AI hears the other one and answers, and the walk goes on to its end.
- While the user types in the chat, the screen stays open.
- A command, 252 characters, `§` and no text are refused, and nothing is in the chat.
- With the chat turned off in the options it is refused.
- When the server does not show the message, the reply is `NOT_SAID`, and the next one is said.

### Not checked in the game

- An account that may not chat. The game tells that and the option in the same way.
- A server on another computer, and messages that are signed, as those of players who are logged in are.
