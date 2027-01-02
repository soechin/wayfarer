# Chat (`core/chatting`)

## ChatNewsTest

What the AI hears of what the other players say.

| Test | What it checks |
|---|---|
| `whatOthersSayIsToldOnceInOrder` | Each message with the name, once and in order |
| `whatIsForThePlayerAloneIsMarked` | One to the player alone has `private=true` |
| `nothingInATextLooksLikeAnotherEvent` | Quotes and line breaks in a text cannot end it |
| `ofManyOnlyTheLastAreToldAndHowManyThereWereBefore` | Of more than 20 only the last 20, and how many there were before |
| `anAiThatConnectsDoesNotHearWhatWasSaidBefore` | What was said before an AI connects is not told to it |
| `inAnotherWorldNothingOfItIsTold` | After leaving the world nothing of it is told |

## SayingTest

What the AI can say.

| Test | What it checks |
|---|---|
| `aTextIsOneLine` | Line breaks, tabs and several spaces become one space |
| `theMarkStandsBeforeItOnce` | `[AI]` stands before the text, once also when the AI has written it itself |
| `whatFitsCanBeSaid` | 251 characters, which are 256 with the mark, and Chinese with a `/` in the middle |
| `whatIsTooLongIsRefused` | 252 characters are refused |
| `aCommandIsRefused` | A text that begins with `/` is refused, also after a space |
| `aCharacterThatTheGameDoesNotTakeIsRefused` | `§` is refused |
| `nothingCanBeSaidOutsideAWorldOrWithTheChatTurnedOff` | Outside a world, and with the chat turned off |
| `twoMessagesAreASecondApart` | How long a message waits for the one before |
| `theReplyHasWhatWasSaid` | The reply once the server has shown it, and when it has not |
