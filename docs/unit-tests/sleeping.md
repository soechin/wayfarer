# Sleeping (`core/sleeping`)

## SleepRulesTest

What a click on a bed brings, and what the replies say about it.

| Test | What it checks |
|---|---|
| `tellsThatThePlayerHasSleptAndWhatTheBedIsNow` | After the night a bed is the spawn; a straw bed is not, and is gone |
| `byDayItOnlySetsTheSpawn` | By day it says that the player did not sleep, but that the spawn is set |
| `byDayABedThatSetsNoSpawnIsOfNoUse` | By day a straw bed is refused, and the hint says when to sleep |
| `wakingUpAtNightIsNoSleep` | Waking up before the morning is an error, which also tells what the bed is now |
| `whatEndsItSaysWhatTheBedIsNow` | An attack or the like after the player lay down also tells what the bed is now, and right after the click what it may be |
| `saysThatOthersKeepTheNight` | The reason when the night does not pass, with how many slept and how many it takes when the server has said so |
| `saysThatTheNightNeverPassesInThisWorld` | The reason in a world in which nobody can sleep through the night |
| `wakingUpAtTheSameTimeMeansThatTheNightNeverPasses` | The same reason when the player wakes up and it is no later than before |
| `namesTheMonsters` | The monsters that are near are listed, and that the spawn is set |
| `monstersThatAreGoneAreNoReasonAnyMore` | When they are gone by then, the hint says to sleep again |
| `namesWhatIsAboveTheBed` | The block that leaves no room above the bed is named, as long as it is there |
| `aBedForSomebodyElseIsRefused` | A bed in which somebody sleeps is refused, and the hint names the nearest free one |
| `saysWhenNoOtherBedIsFree` | The reason when there is no free one near, and the hint what to do then |
| `aBedTooFarAwayIsRefused` | A bed that is too far away to lie down in is refused |
| `thePlayerLiesDownWithinThreeBlocksToASideAndTwoUpOrDown` | From where the player can lie down in a bed, and from where not, in each direction |
| `aBedThatExplodesIsRefused` | A bed is refused where beds explode |
| `aStrawBedBreaksWhereOthersExplode` | A straw bed is refused there, too, because it breaks |
| `whereNobodyKnowsWhatABedDoesItIsRefusedAsWell` | In a dimension of another mod the reason says only that it may explode or break |

## SleepProgressTest

What to do in each tick from the click on the bed until the player is awake.

| Test | What it checks |
|---|---|
| `thePlayerClicksOnTheBedAndSleepsUntilTheyAreAwake` | Click, wait for the server, wait in bed, and end when the player is awake |
| `theReplyWaitsUntilTheNewTimeOfDayIsKnown` | It ends one tick after the player wakes up, so that the events tell of the morning |
| `remembersThatThePlayerHasLainInBed` | It is known that the player has lain in bed, also when they are up again |
| `aRefusalEndsIt` | It ends when the server does not let the player sleep |
| `aNightThatDoesNotPassEndsIt` | It ends after 10 seconds in bed, when nobody has said that more have to sleep |
| `whereTheNightAlwaysStaysThePlayerGetsUpAsSoonAsTheyLie` | When the server says that the night never passes, it ends once the player lies in bed |
| `aPlayerWhoCannotClickEndsIt` | It ends when the player cannot click for too long |
| `aServerThatDoesNotAnswerEndsIt` | It ends when the server does not answer the click |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |
| `waitsForOthersUntilTheCallIsNearlyOver` | While too few sleep, the player waits in bed, and gets up in time for the reply |
| `onceEnoughLieInBedTheNightHasItsTimeToPass` | Once enough sleep, the night gets its 10 seconds, however long the player has waited |
