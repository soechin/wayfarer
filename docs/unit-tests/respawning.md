# Respawning (`core/respawning`)

## RespawnProgressTest

What happens from tick to tick until a dead player can go on.

| Test | What it checks |
|---|---|
| `theServerIsAskedOnceAndTheWorldLoadsBeforeThePlayerGoesOn` | Ask the server once, wait until the player is alive, then until the world has loaded |
| `nobodyIsAskedWhenThePlayerIsAliveAlready` | A player who came back by themselves meanwhile is done at once |
| `aServerThatDoesNotAnswerEndsIt` | It ends after 5 seconds without an answer |
| `dyingAgainWhileTheWorldLoadsEndsIt` | It ends at once when the player dies again before the world has loaded |
| `aWorldThatDoesNotLoadEndsIt` | It ends when the world around the living player does not load within 31 seconds |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## DeathCauseTest

How the key of the message of the death screen becomes the word that the AI is told.

| Test | What it checks |
|---|---|
| `theKeyOfTheMessageIsShortened` | Only the damage is left of the key, such as `lava` |
| `itIsWrittenLikeAnId` | Capital letters become small ones after `_` |
| `itIsTheSameWhoeverWasInvolvedAndWithWhatever` | The endings for somebody involved, for an item with a name and for an exploding bed are left out |
| `everyFallIsAFall` | It is `fall` from any height, from whatever, and whoever helped |
| `anotherMessageDoesNotSayWhatItWas` | There is no word for no key, for a key that is not of a death, and for one with a space, which a reply cannot hold |
| `whatThePlayerCarriedLiesWhereTheyDied` | The next step after a death is to fetch what lies where the player died, also without a cause |
| `inLavaAndOutOfTheWorldItIsGone` | After lava and out of the world it says that the things are gone |
| `theKillerIsKept` | The killer is told as it was given |

## DeathNewsTest

When the AI is told of a death that `respawn` has not told of.

| Test | What it checks |
|---|---|
| `aDeathIsToldOnce` | There is one line with the cause, the killer and the place, and none the next time |
| `itIsAlsoToldWithoutACause` | A death without a cause is told with only the place |
| `onlyTheLastOfSeveralIsTold` | After two deaths there is only the line of the second |
| `nothingIsToldOnceItIsForgotten` | There is no line once `respawn` has told of it or the player has left the world |
