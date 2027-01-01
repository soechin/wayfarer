# Other players (`core/others`)

## OthersNewsTest

What the AI hears about the other players, and what that means for its work.

| Test | What it checks |
|---|---|
| `withoutNewsNothingIsToldOrRefused` | Without news there is no event, and no call is refused |
| `aMatterIsToldOnce` | What the AI decides about comes once, with a hint |
| `callsFromBeforeTheAiKnewAreRefused` | After it was told, calls are refused until the AI has thought about it |
| `longWorkDoesNotBeginBeforeTheAiKnows` | Long work does not begin before the AI knows; the reason has the event, and the same call again begins |
| `anErrorOfWorkThatHasWoundUpSaysWhy` | An error has no events, so it names the event in its reason |
| `whatIsOverIsToldOnlyWhenWorkHasEndedForIt` | What is over is not told any more, unless work has ended for it, and whoever asks learns whether the AI hears of it |
| `workThatEndsForSomethingElseNeedsNoExplanation` | When something else ends the work first, what is over is not told any more, and what goes on still is |
| `howItGoesOnIsToldOnlyAsLongAsTheAiDoesNotKnow` | Until the AI knows, the event has what is so now; afterwards nothing more comes |
| `deathsAreOnlyTold` | That somebody has died refuses no call and ends no work |
| `onlyTheLastDeathOfEachIsTold` | Of each player only the last death is told |
| `anAiThatConnectsHearsOnlyOfWhatStillGoesOn` | Who has died, come or left before an AI connects is not told to it, and neither is what is over; what goes on is |
| `whoComesAndGoesIsOnlyToldUnlessItChangesBack` | The same for who comes and goes; who is back by then is not told |
| `inAnotherWorldNothingOfItCounts` | After leaving the world nothing of it is left |

## BedtimeTest

When somebody who goes to bed is told.

| Test | What it checks |
|---|---|
| `theFirstToGoToBedIsTold` | The first one, with the name, how many sleep and how many it takes |
| `whoseNameIsNotKnownIsToldWithoutOne` | Without a name when the player does not see them |
| `whoGetsUpAndLiesDownAgainInTheSameNightIsNotToldAgain` | Lying down again in the same night is not told, but more sleepers than ever in it are |
| `whoWaitsAgainIsToldWhenTheAiHasNotHeardOfThemBefore` | But it is told when the AI did not hear of it the first time, because nobody waited any more by then |
| `whoStillWaitsWhenThePlayerGetsUpIsToldThen` | Who goes to bed while nobody asks, because the player lies in bed, is told when they get up, unless nobody waits any more |
| `inTheMorningNobodyIsNews` | Who slept is not told in the morning |
| `theNextNightIsToldAgain` | Each night counts anew |
| `itIsOverWhenAllAreUpOrTheNightHasPassed` | It is over when nobody lies in bed any more, and in the morning |

## AssaultsTest

When an attack on somebody is told.

| Test | What it checks |
|---|---|
| `aFightIsToldOnceAndNotWithEachHit` | Once in a fight |
| `afterAWhileWithoutAHitTheNextOneIsAnotherFight` | After 15 seconds without a hit the next one begins another fight |
| `whoIsDeadOrGoneCanBeAttackedAnew` | After a death the next hit begins another fight |
| `aFightFarAwayIsNotTold` | Not when they are farther than 32 blocks away |
| `saysWhoIsAttackedByWhatAndWhere` | The name, the mob, the place, the health, and the tool to help with |
